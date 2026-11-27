<#
    Prueba manual del flujo de imágenes de productos:
        cliente HTTP -> Spring Boot -> ImgBB -> PostgreSQL (Neon)

    Requisitos:
        - Backend corriendo en http://localhost:8081 con IMGBB_API_KEY configurada.
        - Un usuario con rol ADMIN.

    Uso (desde la carpeta bergen-backend, en una terminal distinta a la del backend):
        powershell -ExecutionPolicy Bypass -File .\docs\pruebas\probar-flujo-imagenes.ps1
        powershell -ExecutionPolicy Bypass -File .\docs\pruebas\probar-flujo-imagenes.ps1 -Imagen "C:\ruta\perfume.webp"
        powershell -ExecutionPolicy Bypass -File .\docs\pruebas\probar-flujo-imagenes.ps1 -IdProducto 25

    -IdProducto asocia la imagen subida como imagen principal de ese producto
    (modifica la base compartida: usar solo con un producto de prueba).
    -SinLogin ejecuta solo las comprobaciones que no requieren sesión.

    El script no guarda credenciales: el correo y la contraseña se piden por teclado
    y el archivo temporal del login se elimina apenas se usa.
#>
param(
    [string]$Imagen = "",
    [long]$IdProducto = 0,
    [string]$Api = "http://localhost:8081/api/v2",
    [switch]$SinLogin
)

$ErrorActionPreference = "Stop"
$script:fallas = 0
$script:terminado = $false

$temporal = Join-Path $env:TEMP ("bergen-prueba-" + [guid]::NewGuid().ToString("N"))
New-Item -ItemType Directory -Path $temporal | Out-Null
$cookies = Join-Path $temporal "cookies.txt"
$utf8 = New-Object System.Text.UTF8Encoding($false)

function Write-Paso([string]$texto) {
    Write-Host ""
    Write-Host "== $texto" -ForegroundColor Cyan
}

function Write-Ok([string]$texto) {
    Write-Host "   OK     $texto" -ForegroundColor Green
}

function Write-Aviso([string]$texto) {
    Write-Host "   AVISO  $texto" -ForegroundColor Yellow
}

function Write-Falla([string]$texto) {
    Write-Host "   FALLA  $texto" -ForegroundColor Red
    $script:fallas++
}

# Ejecuta una solicitud con curl.exe compartiendo las cookies de sesión
function Invoke-Api {
    param(
        [string]$Metodo,
        [string]$Ruta,
        [string[]]$Extra = @()
    )

    $salida = Join-Path $temporal "respuesta.txt"
    if (Test-Path $salida) { Remove-Item $salida }

    $argumentos = @("-s", "-o", $salida, "-w", "%{http_code}",
                    "-b", $cookies, "-c", $cookies, "-X", $Metodo) + $Extra + @("$Api$Ruta")

    $codigo = & curl.exe @argumentos

    $cuerpo = ""
    if (Test-Path $salida) {
        $cuerpo = [System.IO.File]::ReadAllText($salida, $utf8)
    }

    return [pscustomobject]@{ Codigo = [int]$codigo; Cuerpo = $cuerpo }
}

function Get-TokenCsrf {
    $r = Invoke-Api -Metodo "GET" -Ruta "/autenticacion/csrf"
    if ($r.Codigo -ne 200) {
        throw "No se pudo obtener el token CSRF (HTTP $($r.Codigo))"
    }
    return ($r.Cuerpo | ConvertFrom-Json).token
}

function Get-Mensaje([string]$cuerpo) {
    try {
        $json = $cuerpo | ConvertFrom-Json
        if ($json.mensaje) { return $json.mensaje }
    } catch { }
    return $cuerpo
}

function New-ImagenPrueba([string]$ruta) {
    Add-Type -AssemblyName System.Drawing
    $bmp = New-Object System.Drawing.Bitmap 400, 400
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.Clear([System.Drawing.Color]::FromArgb(30, 30, 46))
    $titulo = New-Object System.Drawing.Font("Segoe UI", 30, [System.Drawing.FontStyle]::Bold)
    $detalle = New-Object System.Drawing.Font("Segoe UI", 14)
    $g.DrawString("BERGEN", $titulo, [System.Drawing.Brushes]::Gold, 95, 140)
    $g.DrawString((Get-Date -Format "yyyy-MM-dd HH:mm:ss"), $detalle, [System.Drawing.Brushes]::White, 110, 215)
    $g.Dispose()
    $bmp.Save($ruta, [System.Drawing.Imaging.ImageFormat]::Png)
    $bmp.Dispose()
}

try {

    if (-not (Get-Command curl.exe -ErrorAction SilentlyContinue)) {
        throw "No se encontró curl.exe (incluido en Windows 10 y 11)."
    }

    # ---------------------------------------------------------------
    Write-Paso "1. El backend responde"

    $r = Invoke-Api -Metodo "GET" -Ruta "/productos"
    if ($r.Codigo -eq 200) {
        # En PowerShell 5.1 un arreglo JSON pasado por tubería se cuenta como 1 elemento
        $productos = ConvertFrom-Json $r.Cuerpo
        Write-Ok "GET /productos -> 200 ($($productos.Count) productos activos)"
    } else {
        throw "El backend no responde en $Api (HTTP $($r.Codigo)). ¿Está corriendo?"
    }

    # ---------------------------------------------------------------
    Write-Paso "2. Sin sesión no se puede subir imágenes"

    if ($Imagen -eq "") {
        $Imagen = Join-Path $temporal "bergen-prueba.png"
        New-ImagenPrueba $Imagen
        Write-Ok "Imagen de prueba generada (PNG 400x400)"
    } elseif (-not (Test-Path $Imagen)) {
        throw "No existe el archivo: $Imagen"
    }

    $token = Get-TokenCsrf
    $r = Invoke-Api -Metodo "POST" -Ruta "/productos/imagenes/upload" `
        -Extra @("-H", "X-XSRF-TOKEN: $token", "-F", "imagen=@$Imagen")

    if ($r.Codigo -eq 401 -or $r.Codigo -eq 403) {
        Write-Ok "Upload sin sesión rechazado (HTTP $($r.Codigo))"
    } else {
        Write-Falla "Upload sin sesión respondió HTTP $($r.Codigo); se esperaba 401 o 403"
    }

    if ($SinLogin) {
        Write-Aviso "Modo -SinLogin: se omiten las pruebas con sesión de ADMIN"
        $script:terminado = $true
        return
    }

    # ---------------------------------------------------------------
    Write-Paso "3. Inicio de sesión como ADMIN"

    $correo = Read-Host "   Correo del ADMIN"
    $seguro = Read-Host "   Contraseña" -AsSecureString

    $puntero = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($seguro)
    try {
        $contrasena = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($puntero)
    } finally {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($puntero)
    }

    $archivoLogin = Join-Path $temporal "login.json"
    $jsonLogin = @{ correo = $correo; contrasena = $contrasena } | ConvertTo-Json -Compress
    [System.IO.File]::WriteAllText($archivoLogin, $jsonLogin, $utf8)
    $contrasena = $null
    $jsonLogin = $null

    $token = Get-TokenCsrf
    try {
        $r = Invoke-Api -Metodo "POST" -Ruta "/autenticacion/login" -Extra @(
            "-H", "Content-Type: application/json",
            "-H", "X-XSRF-TOKEN: $token",
            "--data-binary", "@$archivoLogin")
    } finally {
        Remove-Item $archivoLogin -ErrorAction SilentlyContinue
    }

    if ($r.Codigo -ne 200) {
        throw "Login falló (HTTP $($r.Codigo)): $(Get-Mensaje $r.Cuerpo)"
    }

    $usuario = $r.Cuerpo | ConvertFrom-Json
    if ($usuario.rol -ne "ADMIN") {
        throw "El usuario tiene rol '$($usuario.rol)'. Las pruebas requieren rol ADMIN."
    }
    Write-Ok "Sesión iniciada como $($usuario.correo) (rol ADMIN)"

    # El login renueva la sesión: se pide un token CSRF nuevo
    $token = Get-TokenCsrf

    # ---------------------------------------------------------------
    Write-Paso "4. Validaciones del archivo"

    $falso = Join-Path $temporal "no-es-imagen.png"
    [System.IO.File]::WriteAllText($falso, "esto es texto, no una imagen", $utf8)
    $r = Invoke-Api -Metodo "POST" -Ruta "/productos/imagenes/upload" `
        -Extra @("-H", "X-XSRF-TOKEN: $token", "-F", "imagen=@$falso")
    if ($r.Codigo -eq 400) {
        Write-Ok "Texto renombrado a .png rechazado: $(Get-Mensaje $r.Cuerpo)"
    } else {
        Write-Falla "Archivo falso respondió HTTP $($r.Codigo); se esperaba 400"
    }

    $r = Invoke-Api -Metodo "POST" -Ruta "/productos/imagenes/upload" `
        -Extra @("-H", "X-XSRF-TOKEN: $token", "-F", "otro=1")
    if ($r.Codigo -eq 400) {
        Write-Ok "Solicitud sin archivo rechazada: $(Get-Mensaje $r.Cuerpo)"
    } else {
        Write-Falla "Solicitud sin archivo respondió HTTP $($r.Codigo); se esperaba 400"
    }

    $grande = Join-Path $temporal "grande.png"
    $bytes = New-Object byte[] (1200 * 1024)
    [byte[]]$firmaPng = 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    [Array]::Copy($firmaPng, $bytes, $firmaPng.Length)
    [System.IO.File]::WriteAllBytes($grande, $bytes)
    $r = Invoke-Api -Metodo "POST" -Ruta "/productos/imagenes/upload" `
        -Extra @("-H", "X-XSRF-TOKEN: $token", "-F", "imagen=@$grande")
    if ($r.Codigo -eq 400) {
        Write-Ok "Archivo de 1,2 MB rechazado: $(Get-Mensaje $r.Cuerpo)"
    } elseif ($r.Codigo -ge 400) {
        Write-Aviso "Archivo de 1,2 MB rechazado con HTTP $($r.Codigo) (pendiente conocido: Spring lo corta antes del controlador)"
    } else {
        Write-Falla "Archivo de 1,2 MB respondió HTTP $($r.Codigo); debía rechazarse"
    }

    # ---------------------------------------------------------------
    Write-Paso "5. Subida real a ImgBB"

    $r = Invoke-Api -Metodo "POST" -Ruta "/productos/imagenes/upload" `
        -Extra @("-H", "X-XSRF-TOKEN: $token", "-F", "imagen=@$Imagen")

    $urlImagen = $null

    if ($r.Codigo -eq 200) {
        $urlImagen = ($r.Cuerpo | ConvertFrom-Json).url

        if ($urlImagen -like "https://i.ibb.co/*" -or $urlImagen -like "https://i.ibb.co.com/*") {
            Write-Ok "Imagen subida: $urlImagen"
        } else {
            Write-Falla "La URL no es de ImgBB: $urlImagen"
        }

        if ($env:IMGBB_API_KEY -and $r.Cuerpo.Contains($env:IMGBB_API_KEY)) {
            Write-Falla "La respuesta contiene la clave de ImgBB"
        } else {
            Write-Ok "La respuesta no contiene la clave de ImgBB (solo trae: $(($r.Cuerpo | ConvertFrom-Json).PSObject.Properties.Name -join ', '))"
        }

        $estado = & curl.exe -s -o NUL -w "%{http_code} %{content_type}" $urlImagen
        if ($estado -like "200 image/*") {
            Write-Ok "La imagen es pública en ImgBB ($estado)"
            Start-Process $urlImagen
        } else {
            Write-Falla "La URL de ImgBB no devolvió una imagen ($estado)"
        }
    } else {
        Write-Falla "Upload respondió HTTP $($r.Codigo): $(Get-Mensaje $r.Cuerpo)"
        if ($r.Codigo -eq 502) {
            Write-Aviso "Revisa IMGBB_API_KEY y el log del backend: ahí aparece el motivo que devolvió ImgBB"
        }
    }

    # ---------------------------------------------------------------
    Write-Paso "6. Asociación de la imagen al producto"

    $archivoUrl = Join-Path $temporal "imagen.json"

    # Una URL externa se rechaza antes de consultar la base (no modifica datos)
    [System.IO.File]::WriteAllText($archivoUrl, '{"url":"https://otro-sitio.com/a.png"}', $utf8)
    $r = Invoke-Api -Metodo "POST" -Ruta "/productos/0/imagen-principal" -Extra @(
        "-H", "Content-Type: application/json",
        "-H", "X-XSRF-TOKEN: $token",
        "--data-binary", "@$archivoUrl")
    if ($r.Codigo -eq 400) {
        Write-Ok "URL fuera de ImgBB rechazada: $(Get-Mensaje $r.Cuerpo)"
    } else {
        Write-Falla "URL externa respondió HTTP $($r.Codigo); se esperaba 400"
    }

    if ($IdProducto -gt 0 -and $urlImagen) {

        $r = Invoke-Api -Metodo "GET" -Ruta "/productos/$IdProducto"
        if ($r.Codigo -ne 200) {
            throw "El producto $IdProducto no existe (HTTP $($r.Codigo))"
        }
        $producto = $r.Cuerpo | ConvertFrom-Json
        Write-Host "   Producto $IdProducto : $($producto.nombre)"
        Write-Host "   Imagen actual   : $($producto.imagenPrincipal)"

        $respuesta = Read-Host "   ¿Reemplazar su imagen principal por la subida? (s/n)"
        if ($respuesta -eq "s") {
            $jsonUrl = @{ url = $urlImagen } | ConvertTo-Json -Compress
            [System.IO.File]::WriteAllText($archivoUrl, $jsonUrl, $utf8)

            $r = Invoke-Api -Metodo "POST" -Ruta "/productos/$IdProducto/imagen-principal" -Extra @(
                "-H", "Content-Type: application/json",
                "-H", "X-XSRF-TOKEN: $token",
                "--data-binary", "@$archivoUrl")

            if ($r.Codigo -eq 200 -and ($r.Cuerpo | ConvertFrom-Json).imagenPrincipal -eq $urlImagen) {
                Write-Ok "Imagen asociada al producto $IdProducto"
            } else {
                Write-Falla "Asociación respondió HTTP $($r.Codigo): $(Get-Mensaje $r.Cuerpo)"
            }

            # Confirmar que quedó guardada en PostgreSQL con una consulta pública
            $r = Invoke-Api -Metodo "GET" -Ruta "/productos/$IdProducto"
            if (($r.Cuerpo | ConvertFrom-Json).imagenPrincipal -eq $urlImagen) {
                Write-Ok "GET /productos/$IdProducto devuelve la nueva imagen (guardada en Neon)"
            } else {
                Write-Falla "GET /productos/$IdProducto no devuelve la nueva imagen"
            }
        } else {
            Write-Aviso "Asociación omitida por el usuario"
        }
    } elseif ($IdProducto -le 0) {
        Write-Aviso "Asociación real omitida (usa -IdProducto <id> con un producto de prueba)"
    }

    # ---------------------------------------------------------------
    Write-Paso "7. Cierre de sesión"

    $token = Get-TokenCsrf
    $r = Invoke-Api -Metodo "POST" -Ruta "/autenticacion/logout" -Extra @("-H", "X-XSRF-TOKEN: $token")
    if ($r.Codigo -eq 204) {
        Write-Ok "Sesión cerrada"
    } else {
        Write-Aviso "Logout respondió HTTP $($r.Codigo)"
    }

    $script:terminado = $true

} catch {
    Write-Falla $_.Exception.Message
} finally {
    Remove-Item $temporal -Recurse -Force -ErrorAction SilentlyContinue

    Write-Host ""
    if ($script:fallas -eq 0 -and -not $script:terminado) {
        Write-Host "RESULTADO: prueba interrumpida antes de terminar" -ForegroundColor Yellow
    } elseif ($script:fallas -eq 0) {
        Write-Host "RESULTADO: todas las comprobaciones pasaron" -ForegroundColor Green
    } else {
        Write-Host "RESULTADO: $($script:fallas) comprobación(es) fallaron" -ForegroundColor Red
    }
}
