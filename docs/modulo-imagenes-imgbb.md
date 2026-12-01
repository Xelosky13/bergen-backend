# Módulo de imágenes de productos (ImgBB)

**Rama:** `feat/admin-productos` · **Responsable:** Integrante 2 · **Contrato N.º 2**

## Resumen

La integración del panel en React está documentada en el repositorio del frontend: `docs/admin-productos.md` (rama `feat/admin-productos` de `bergen-perfumes-react`).

El administrador sube la imagen de un perfume desde React. Spring Boot la valida, la envía a ImgBB y guarda la URL devuelta en la tabla `imagen` existente como imagen principal del producto. La clave de ImgBB solo existe en el servidor.

```
React (FormularioProducto)
  │ 1. POST /api/v2/productos/imagenes/upload   (multipart, campo "imagen")
  ▼
ImagenUploadController ──► ImgBBService ──► POST https://api.imgbb.com/1/upload?key=*** 
  │ 2. { "url": "https://i.ibb.co/..." }        (clave leída de IMGBB_API_KEY)
  ▼
React muestra vista previa y guarda el producto (POST/PUT /api/v2/productos)
  │ 3. POST /api/v2/productos/{id}/imagen-principal  { "url": "https://i.ibb.co/..." }
  ▼
ImagenProductoService ──► tabla imagen (principal = true) ──► Neon
```

## Archivos creados (no se modificó ningún archivo existente)

| Archivo | Función |
|---|---|
| `controller/ImagenUploadController.java` | Endpoints de carga y asociación |
| `service/ImgBBService.java` | Validación del archivo y llamada a ImgBB |
| `service/ImagenProductoService.java` | Guarda la URL como imagen principal usando `ImagenRepository` |
| `dto/imagen/ImagenSubidaDTO.java` | Respuesta `{ url }` |
| `dto/imagen/ImagenProductoDTO.java` | Solicitud `{ url, textoAlternativo }` |
| `dto/imagen/ImgBBRespuesta.java` | Lectura de la respuesta de ImgBB |
| `exception/ServicioImagenException.java` | Error del servicio externo (HTTP 502) |
| `test/.../ImgBBServiceTest.java`, `ImagenProductoServiceTest.java`, `ImagenUploadControllerTest.java` | Pruebas |

## Endpoints

Los dos endpoints están bajo `/api/v2/productos/**`, por lo que la regla actual de `SecurityConfig` (`POST /api/v2/productos/** → hasRole("ADMIN")`) ya los protege. Requieren sesión de administrador y token CSRF (cabecera `X-XSRF-TOKEN`).

### `POST /api/v2/productos/imagenes/upload`

Solicitud `multipart/form-data` con el campo `imagen`.

```js
const datos = new FormData();
datos.append("imagen", archivo);

fetch(`${import.meta.env.VITE_API_URL}/productos/imagenes/upload`, {
  method: "POST",
  credentials: "include",
  headers: { "X-XSRF-TOKEN": tokenCsrf },   // no fijar Content-Type: lo pone el navegador
  body: datos
});
```

Respuesta `200`:

```json
{ "url": "https://i.ibb.co/abc123/polo-blue.png" }
```

| Estado | Causa | `mensaje` |
|---|---|---|
| 400 | Falta el archivo | `Debes seleccionar una imagen` |
| 400 | Formato distinto de JPG, PNG o WEBP | `Formato no permitido. Usa JPG, PNG o WEBP` |
| 400 | Más de 1 MB (validado por el servicio) | `La imagen no puede superar 1 MB` |
| 401 / 403 | Sin sesión, sin rol ADMIN o sin CSRF | (Spring Security) |
| 502 | ImgBB rechazó la imagen o no respondió | `ImgBB no pudo procesar la imagen` / `No fue posible conectar con el servicio de imágenes` |
| 502 | Falta `IMGBB_API_KEY` en el servidor | `El servicio de imágenes no está configurado` |

### `POST /api/v2/productos/{id}/imagen-principal`

```json
{ "url": "https://i.ibb.co/abc123/polo-blue.png", "textoAlternativo": "Frasco de Polo Blue" }
```

`textoAlternativo` es opcional; si se omite se usa el nombre del producto. Respuesta `200`: el `ProductoDTO` actualizado (el mismo de `GET /api/v2/productos/{id}`), con `imagenPrincipal` ya apuntando a la nueva URL.

| Estado | Causa |
|---|---|
| 400 | URL vacía, sin `https` o de un dominio distinto de `i.ibb.co` |
| 404 | El producto no existe |

La imagen principal anterior **no se borra**: queda como imagen secundaria (`principal = false`), así el cambio es reversible y no se pierde historial.

## Validaciones y seguridad

- **Formato real:** se revisan los primeros bytes del archivo (firma JPG, PNG o WEBP). El `Content-Type` enviado por el navegador no se considera, porque puede falsificarse.
- **Tamaño:** máximo 1 MB, igual al límite por defecto de Spring Boot para multipart.
- **Clave privada:** se lee de la variable de entorno `IMGBB_API_KEY` en el servidor. No aparece en React, en variables `VITE_`, en respuestas ni en los mensajes de error. Los registros de error no incluyen la URL de la llamada a ImgBB (que contiene la clave).
- **Origen de la URL:** solo se aceptan URLs `https` de `i.ibb.co` (o `i.ibb.co.com`), para que nadie asocie imágenes de sitios arbitrarios.
- **Tiempo de espera:** conexión de 5 s y lectura de 30 s hacia ImgBB.
- **Sin archivos en disco:** el archivo se procesa en memoria y se envía a ImgBB; no se guarda nada en el contenedor de Render.

## Variables de entorno

| Variable | Dónde | Descripción |
|---|---|---|
| `IMGBB_API_KEY` | Backend (local y Render, como variable **privada**) | Clave de la API de ImgBB. Se obtiene en https://api.imgbb.com/ |
| `VITE_API_URL` | Frontend (ya existente) | URL base de la API, por ejemplo `http://localhost:8081/api` |

Ejecución local en PowerShell:

```powershell
$env:IMGBB_API_KEY = "tu-clave"; ./mvnw spring-boot:run
```

## Pruebas automatizadas

| Prueba | Caso |
|---|---|
| `ImgBBServiceTest` | Subida válida devuelve URL; acepta JPG, PNG y WEBP; rechaza texto disfrazado de PNG, GIF, archivo vacío y archivo de más de 1 MB; error si falta la clave; errores 4xx y de conexión de ImgBB sin exponer la clave; respuesta sin URL |
| `ImagenProductoServiceTest` | Reemplaza la imagen principal anterior; orden correcto; rechaza URLs externas, `http` y dominios parecidos; producto inexistente |
| `ImagenUploadControllerTest` | 200 con URL; 400 por archivo inválido o ausente; 502 por error de ImgBB; asociación correcta; 400 por URL vacía; 404 |

Ejecutar (requiere JDK 21):

```powershell
./mvnw test -Dtest="ImgBBServiceTest,ImagenProductoServiceTest,ImagenUploadControllerTest"
```

## Documentación Swagger (OpenAPI)

La API se documenta con springdoc-openapi 3.0.3 (la línea compatible con Spring Boot 4.0).

| Recurso | URL local |
|---|---|
| Swagger UI | `http://localhost:8081/swagger-ui.html` |
| Especificación JSON | `http://localhost:8081/v3/api-docs` |

- `config/OpenApiConfig.java` define el título, la versión y las instrucciones de autenticación.
- `ProductoController` (grupo **Productos**) e `ImagenUploadController` (grupo **Imágenes de productos**) tienen `@Operation`, `@ApiResponse` y `@Parameter`: qué hace cada endpoint, quién puede usarlo y qué errores devuelve. Solo se agregaron anotaciones; la lógica no cambió.
- `application.yaml` activa `springdoc.swagger-ui.csrf.enabled`, para que Swagger UI envíe la cabecera `X-XSRF-TOKEN` en `POST`, `PUT` y `DELETE`.
- Para probar operaciones de ADMIN desde Swagger UI: `GET /api/v2/autenticacion/csrf` (crea la cookie `XSRF-TOKEN`), luego `POST /api/v2/autenticacion/login`, y después la operación.
- Las rutas `/swagger-ui/**` y `/v3/api-docs/**` ya estaban permitidas en `SecurityConfig` (no se modificó).
- En producción se puede desactivar con `springdoc.api-docs.enabled=false` y `springdoc.swagger-ui.enabled=false`.

## Prueba manual contra ImgBB real

`docs/pruebas/probar-flujo-imagenes.ps1` recorre el flujo completo contra el backend local: rechazo sin sesión, login de ADMIN (credenciales pedidas por teclado, no se guardan), validaciones de archivo, subida real a ImgBB, verificación de que la URL es pública y de que la clave no aparece en la respuesta, rechazo de URLs externas y cierre de sesión.

```powershell
powershell -ExecutionPolicy Bypass -File .\docs\pruebas\probar-flujo-imagenes.ps1
```

Con `-IdProducto <id>` también asocia la imagen al producto (pide confirmación, porque modifica la base compartida) y comprueba con `GET /api/v2/productos/{id}` que quedó guardada.

Resultado obtenido el 24-11-2026: todas las comprobaciones pasaron. La imagen se subió a `https://i.ibb.co/...` en alrededor de 1 segundo, y el archivo de 1,2 MB se rechazó con HTTP 500 (ver pendiente 2). La asociación real a un producto no se ejecutó, para no modificar productos del catálogo.

Prueba en navegador del 26-11-2026, antes del cambio de rutas a `/api/v2` (panel React + backend local + Neon): se creó el producto de prueba `Perfume Prueba ImgBB` (id 13) con imagen. Las llamadas fueron `upload` (200), `POST /api/productos` (201) e `imagen-principal` (200), y `GET /api/productos/13` devolvió `imagenPrincipal` con la URL de ImgBB. También se probó la edición (solo `PUT`, sin volver a subir la imagen) y la desactivación. El producto 13 quedó con `activo = false`. En el listado se detectó que la ruta de imagen de "Good Girl - Carolina Herrera" en Neon (`Good Girl de Carolina Herrera..png`) no coincide con el archivo real (`.webp`). Se corrige editando el producto desde el panel y subiendo una imagen nueva.

## Pendientes para el líder técnico

1. **Configurar `IMGBB_API_KEY`** como variable privada en Render (y en el `.env` local de quien levante el backend).
2. **Límite de subida:** si se desea permitir imágenes de más de 1 MB, agregar `spring.servlet.multipart.max-file-size` en `application.yaml` y ajustar `ImgBBService.TAMANO_MAXIMO_BYTES`. Hoy, un archivo mayor a 1 MB que llegue al backend sin pasar por la validación de React responde 500 (lo intercepta `GlobalExceptionHandler`); se puede agregar un manejador de `MaxUploadSizeExceededException` que responda 400.
3. **Endpoints de marcas y categorías** (`GET`), necesarios para las listas del formulario de productos. Hoy no existen y `anyRequest().denyAll()` bloquearía cualquier ruta nueva fuera de `/api/v2/productos`.
4. **Listado administrativo con productos inactivos:** `GET /api/v2/productos` solo devuelve activos, por lo que un producto desactivado no se puede volver a ver ni reactivar desde el panel.
5. **Rol VENDEDOR:** cuando exista, mantener `POST/PUT/DELETE /api/v2/productos/**` solo para ADMIN (ya es así) y permitirle el ingreso a las rutas de consulta del panel.
6. **Límite de nginx en el frontend:** el frontend se despliega con nginx como proxy de `/api/` (así navegador, cookie de sesión y CSRF trabajan en un solo dominio). `nginx.conf` no define `client_max_body_size`, cuyo valor por defecto es 1 MB, por lo que una imagen cercana a 1 MB sería rechazada con 413 antes de llegar a Spring. Agregar `client_max_body_size 2m;` en `location /api/`.
7. **Credenciales de Neon versionadas:** `src/main/resources/application.yaml` contiene el usuario y la contraseña de la base de datos y está en GitHub. Se recomienda cambiar la contraseña en Neon y leerla desde variables de entorno (`${DB_URL}`, `${DB_USER}`, `${DB_PASSWORD}`) antes del despliegue en Render.
