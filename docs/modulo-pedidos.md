# Módulo de gestión de pedidos

**Rama:** `feat/backend-pedidos` · **Contrato:** v2.0

## Resumen

El módulo de pedidos permite al cliente autenticado generar una compra
a partir de los productos almacenados en su carrito, consultar su
historial y visualizar el detalle de sus pedidos.

El backend valida la disponibilidad de los productos, las cantidades,
el stock, la dirección y los métodos de pago y envío seleccionados.

Los precios y totales se calculan directamente en el servidor.
Una vez generado el pedido, se guardan sus detalles, se descuenta
el stock y se vacía el carrito.

El vendedor dispone de endpoints para consultar todos los pedidos
registrados y visualizar sus detalles.

## Flujo de creación de pedidos

```
React (Carrito / Checkout)
  │
  │ POST /api/v2/pedidos
  ▼
PedidoController
  │
  ├── Obtener ID del usuario autenticado
  ▼
PedidoService (@Transactional)
  │
  ├── Obtener carrito del usuario
  ├── Validar que el carrito no esté vacío
  ├── Validar método de pago
  ├── Validar método de envío
  ├── Validar dirección cuando corresponda
  ├── Obtener estado inicial PENDIENTE_PAGO
  ├── Validar productos, cantidades y stock
  ├── Calcular subtotal, costo de envío y total
  ├── Guardar pedido
  ├── Guardar detalles del pedido
  ├── Descontar stock
  └── Vaciar carrito
  │
  ▼
Repositorios JPA ──► PostgreSQL (Neon)
  │
  ▼
PedidoDTO ──► HTTP 201 Created ──► React
```

El pedido y sus detalles son independientes del carrito.
El precio unitario vigente al momento de la compra queda registrado
en cada detalle del pedido, permitiendo conservar el precio histórico
aunque posteriormente cambie el precio del producto.

## Archivos creados (no se modificó ningún archivo existente)

| Archivo | Función |
|---|---|
| `controller/PedidoController.java` | Endpoints de creación, historial y consulta de pedidos del cliente autenticado |
| `controller/OrdenVendedorController.java` | Endpoints de consulta general e individual de pedidos para vendedores |
| `service/PedidoService.java` | Lógica de negocio, validaciones, cálculo de totales y gestión transaccional |
| `repository/PedidoRepository.java` | Persistencia y consultas de pedidos |
| `repository/DetallePedidoRepository.java` | Persistencia y consulta de detalles de pedidos |
| `repository/DireccionRepository.java` | Validación de direcciones activas pertenecientes al cliente |
| `repository/EstadoRepository.java` | Consulta del estado inicial del pedido |
| `repository/MetodoPagoRepository.java` | Validación de métodos de pago activos |
| `repository/MetodoEnvioRepository.java` | Validación de métodos de envío activos |
| `dto/pedido/CrearPedidoDTO.java` | Datos requeridos para generar un pedido |
| `dto/pedido/PedidoDTO.java` | Respuesta con información general y detalles del pedido |
| `dto/pedido/DetallePedidoDTO.java` | Información individual de los productos del pedido |
| `test/.../service/PedidoServiceTest.java` | 19 pruebas unitarias de lógica de negocio |
| `test/.../controller/PedidoControllerTest.java` | 6 pruebas unitarias del controlador del cliente |
| `test/.../controller/OrdenVendedorControllerTest.java` | 4 pruebas unitarias del controlador del vendedor |
| `test/.../service/PedidoServiceIntegrationTest.java` | 3 pruebas de integración con PostgreSQL local |

## Arquitectura del módulo

El módulo utiliza una arquitectura por capas, separando las
responsabilidades de cada componente:

- **Controller:** recepción de solicitudes HTTP y entrega de respuestas.
- **Service:** lógica de negocio y gestión de transacciones.
- **Repository:** acceso a la base de datos mediante Spring Data JPA.
- **DTO:** transferencia de datos entre el frontend y el backend.
- **Test:** verificación del comportamiento del servicio y los controladores.

Se reutilizan las entidades, los servicios de autenticación y los
repositorios existentes necesarios para el funcionamiento del módulo,
sin modificar su implementación.

## Endpoints

### Resumen de rutas

| Método | Endpoint | Usuario | Respuesta exitosa |
|---|---|---|---|
| POST | `/api/v2/pedidos` | CLIENTE | 201 Created |
| GET | `/api/v2/pedidos` | CLIENTE | 200 OK |
| GET | `/api/v2/pedidos/{idPedido}` | CLIENTE | 200 OK |
| GET | `/api/v2/vendedor/pedidos` | VENDEDOR | 200 OK |
| GET | `/api/v2/vendedor/pedidos/{idPedido}` | VENDEDOR | 200 OK |

Los roles indicados corresponden a los permisos previstos para
la integración con SecurityConfig.

### POST /api/v2/pedidos

Genera un pedido a partir del carrito del usuario autenticado.

Solicitud para despacho a domicilio:

```json
{
    "idDireccion": 1,
    "idMetodoPago": 1,
    "idMetodoEnvio": 1
}
```

Solicitud para retiro en tienda:

```json
{
    "idDireccion": null,
    "idMetodoPago": 1,
    "idMetodoEnvio": 2
}
```

El campo idDireccion es obligatorio para despacho a domicilio
y opcional para retiro en tienda.

Los identificadores utilizados son ejemplos. El frontend debe
enviar los identificadores reales registrados en la base de datos.

El frontend no necesita enviar el ID del usuario, los productos,
los precios ni los totales. Estos datos se obtienen y calculan
directamente en el backend.

Respuesta de ejemplo (201 Created):

```json
{
    "idPedido": 100,
    "idUsuario": 1,
    "estado": "PENDIENTE_PAGO",
    "idDireccion": 1,
    "metodoPago": "Transferencia",
    "metodoEnvio": "Despacho a domicilio",
    "fechaCreacion": "2026-11-27T10:00:00",
    "fechaConfirmacion": null,
    "subtotal": 99980,
    "costoEnvio": 3990,
    "total": 103970,
    "observaciones": null,
    "detalles": [
        {
            "idDetalle": 1,
            "idProducto": 12,
            "nombreProducto": "Perfume de prueba",
            "cantidad": 2,
            "precioUnitario": 49990,
            "subtotal": 99980
        }
    ]
}
```

### GET /api/v2/pedidos

Retorna el historial de pedidos del usuario autenticado,
ordenado por fecha de creación descendente.

No requiere cuerpo en la solicitud.

Respuesta 200: lista de objetos PedidoDTO con sus detalles.

Si el usuario no tiene pedidos registrados, retorna:

```json
[]
```

### GET /api/v2/pedidos/{idPedido}

Retorna la información y los detalles de un pedido específico
perteneciente al usuario autenticado.

Ejemplo:

```
GET /api/v2/pedidos/100
```

Respuesta 200: objeto PedidoDTO.

Si el pedido no existe o pertenece a otro usuario,
retorna HTTP 404.

### GET /api/v2/vendedor/pedidos

Retorna todos los pedidos registrados, independientemente
del cliente que realizó la compra.

Los pedidos se ordenan por fecha de creación descendente.

Respuesta 200: lista de objetos PedidoDTO con sus detalles.

Si no existen pedidos registrados, retorna una lista vacía.

### GET /api/v2/vendedor/pedidos/{idPedido}

Permite consultar la información y los detalles de un pedido
específico desde el panel del vendedor.

Ejemplo:

```
GET /api/v2/vendedor/pedidos/100
```

Respuesta 200: objeto PedidoDTO.

Si el pedido no existe, retorna HTTP 404.

Los endpoints del vendedor son exclusivamente de consulta.
No permiten modificar ni eliminar pedidos.

## Validaciones y seguridad

### Validaciones de creación de pedidos

- El usuario debe estar autenticado.
- El usuario debe tener un carrito registrado.
- El carrito debe contener al menos un producto.
- Los productos deben estar activos.
- Las cantidades solicitadas deben ser mayores a cero.
- El stock disponible debe ser suficiente.
- El método de pago debe existir y estar activo.
- El método de envío debe existir y estar activo.
- La dirección debe existir, estar activa y pertenecer al usuario
  cuando se selecciona despacho a domicilio.
- El retiro en tienda no requiere una dirección.
- El estado inicial PENDIENTE_PAGO debe existir en la base de datos.

### Validación de precios

Los precios se obtienen directamente desde la base de datos.

Si el producto tiene un precio de oferta registrado, se utiliza
dicho precio. En caso contrario, se utiliza el precio normal.

Los cálculos se realizan mediante BigDecimal:

- Subtotal del detalle = precio unitario x cantidad.
- Subtotal del pedido = suma de los subtotales de los detalles.
- Total del pedido = subtotal del pedido + costo de envío.

El costo de envío se obtiene del método de envío seleccionado.

El frontend no determina los precios, descuentos ni totales
del pedido.

### Códigos de respuesta HTTP

| Estado | Causa |
|---|---|
| 200 | Consulta de pedidos exitosa |
| 201 | Pedido creado correctamente |
| 400 | Datos de solicitud inválidos |
| 400 | Carrito vacío |
| 400 | Producto inactivo |
| 400 | Cantidad inválida |
| 400 | Stock insuficiente |
| 400 | Dirección inválida o requerida |
| 400 | Método de pago inválido |
| 400 | Método de envío inválido |
| 404 | Carrito no encontrado |
| 404 | Pedido inexistente o perteneciente a otro usuario |
| 500 | Error interno del servidor o estado inicial no configurado |

Los errores se gestionan mediante el GlobalExceptionHandler
existente en el proyecto.

### Seguridad y control de acceso

El controlador del cliente obtiene el identificador del usuario
mediante ServicioUsuarioAutenticado.

El identificador del usuario no se recibe desde el cuerpo
de la solicitud.

Las consultas individuales del cliente utilizan conjuntamente
el ID del pedido y el ID del usuario autenticado, evitando
que un cliente consulte pedidos pertenecientes a otros usuarios.

El controlador del vendedor permite exclusivamente consultas
generales e individuales de pedidos.

La autorización de las rutas debe integrarse con SecurityConfig,
manteniendo el sistema existente de sesiones, cookies y protección
CSRF.

Los permisos previstos son:

- CLIENTE: creación y consulta de sus propios pedidos.
- VENDEDOR: consulta general e individual de pedidos.

Las respuestas HTTP 401 y 403 dependerán de la configuración
definitiva de Spring Security.

No se modificó SecurityConfig, ya que su administración
corresponde al líder técnico del proyecto.

La autorización efectiva de los endpoints queda pendiente
de las pruebas de integración.

## Gestión transaccional y concurrencia

### Gestión de transacciones

El método crearPedido de PedidoService utiliza la anotación
@Transactional de Spring Framework para ejecutar las operaciones
de creación del pedido dentro de una misma transacción.

Las operaciones incluidas son:

1. Guardar el pedido.
2. Guardar los detalles del pedido.
3. Descontar el stock de los productos.
4. Eliminar los productos del carrito.
5. Actualizar la fecha de modificación del carrito.


El objetivo es evitar pedidos incompletos, descuentos de stock
incorrectos o carritos vaciados cuando la compra no se completa.

### Control de compras simultáneas

Para reducir el riesgo de inconsistencias durante compras
simultáneas, se utiliza bloqueo pesimista mediante EntityManager
y LockModeType.PESSIMISTIC_WRITE.

El bloqueo se aplica sobre:

- El carrito del usuario.
- Los productos incluidos en el carrito.

Antes de validar la disponibilidad de cada producto, se actualiza
su información mediante EntityManager.refresh, solicitando
el bloqueo correspondiente.

Los productos se procesan en orden ascendente según su
identificador, con el objetivo de reducir el riesgo de
interbloqueos entre transacciones concurrentes.

El stock se valida antes de guardar el pedido y se descuenta
dentro de la misma transacción.


### Transacciones de consulta

Los métodos de consulta de pedidos utilizan la anotación
@Transactional(readOnly = true), debido a que solamente
recuperan información y no necesitan modificar registros.


### Alcance de la verificación

Las pruebas unitarias comprueban las llamadas al mecanismo
de bloqueo, las validaciones de stock y las operaciones
realizadas por el servicio.

Las pruebas de integración realizadas sobre PostgreSQL local
mediante Docker permitieron verificar:

- La persistencia del pedido y sus detalles.
- El descuento correcto del stock.
- El vaciado del carrito después de una compra exitosa.
- La reversión de la transacción ante un fallo intencional
  durante el vaciado del carrito.

La prueba de rollback confirmó que no quedaron pedidos ni
detalles registrados, que el stock conservó su valor original
y que los productos permanecieron en el carrito.

Queda pendiente verificar el comportamiento real de los bloqueos
ante compras simultáneas y su compatibilidad con las operaciones
de otros módulos que modifiquen el carrito o el stock.

## Pruebas automatizadas

Las pruebas unitarias del módulo fueron implementadas utilizando
JUnit 5, Mockito y MockMvc, siguiendo la metodología existente
en el proyecto.

### PedidoServiceTest

| Caso evaluado | Resultado |
|---|---|
| Creación con carrito vacío | Aprobado |
| Stock insuficiente | Aprobado |
| Producto inactivo | Aprobado |
| Cantidad inválida | Aprobado |
| Dirección inválida | Aprobado |
| Método de pago inválido | Aprobado |
| Método de envío inválido | Aprobado |
| Creación exitosa del pedido | Aprobado |
| Cálculo con precio de oferta | Aprobado |
| Despacho sin dirección | Aprobado |
| Retiro en tienda sin dirección | Aprobado |
| Fallo al guardar los detalles del pedido | Aprobado |
| Historial de pedidos del cliente | Aprobado |
| Historial vacío | Aprobado |
| Consulta de pedido propio | Aprobado |
| Rechazo de consulta de pedido ajeno | Aprobado |
| Consulta general del vendedor | Aprobado |
| Consulta individual del vendedor | Aprobado |
| Pedido inexistente del vendedor | Aprobado |

### PedidoControllerTest

| Caso evaluado | HTTP esperado | Resultado |
|---|---|---|
| Creación exitosa del pedido | 201 | Aprobado |
| Datos de solicitud inválidos | 400 | Aprobado |
| Stock insuficiente | 400 | Aprobado |
| Historial del cliente | 200 | Aprobado |
| Consulta de pedido propio | 200 | Aprobado |
| Pedido ajeno o inexistente | 404 | Aprobado |

### OrdenVendedorControllerTest

| Caso evaluado | HTTP esperado | Resultado |
|---|---|---|
| Consulta general de pedidos | 200 | Aprobado |
| Consulta sin pedidos registrados | 200 | Aprobado |
| Consulta individual de pedido | 200 | Aprobado |
| Consulta de pedido inexistente | 404 | Aprobado |

### Ejecución de pruebas

Requiere JDK 21.

Desde la carpeta raíz del backend, ejecutar en PowerShell:

```powershell
.\mvnw.cmd test "-Dtest=PedidoServiceTest,PedidoControllerTest,OrdenVendedorControllerTest"
```

### Resultados obtenidos

Fecha de ejecución: 27-11-2026.

| Archivo | Pruebas | Fallos | Errores | Omitidas |
|---|---:|---:|---:|---:|
| PedidoServiceTest | 19 | 0 | 0 | 0 |
| PedidoControllerTest | 6 | 0 | 0 | 0 |
| OrdenVendedorControllerTest | 4 | 0 | 0 | 0 |
| Total | 29 | 0 | 0 | 0 |

Resultado de Maven:

```text
Tests run: 29, Failures: 0, Errors: 0, Skipped: 0

BUILD SUCCESS
```

El 100 % de las pruebas unitarias planificadas fue aprobado.

Las pruebas utilizan dependencias simuladas, por lo que no
generan pedidos reales ni modifican registros en Neon.



## Pruebas de integración

Las pruebas de integración fueron implementadas en
PedidoServiceIntegrationTest.java utilizando SpringBootTest,
JUnit 5, JdbcTemplate y PostgreSQL 17 mediante Docker.

### Entorno de pruebas

Se utilizó una base de datos local y aislada para evitar
modificar los registros de la base de datos compartida de Neon.

| Configuración | Valor |
|---|---|
| Motor de base de datos | PostgreSQL 17 |
| Contenedor Docker | bergen-postgres-test |
| Servidor | 127.0.0.1 |
| Puerto | 5433 |
| Base de datos | bergen_pedidos_test |
| Usuario | bergen_test |

La contraseña se obtiene mediante la variable de entorno
BERGEN_TEST_DB_PASSWORD.

### Configuración del entorno

Requiere JDK 21 y Docker en ejecución.

Desde PowerShell, crear el contenedor de pruebas:

```powershell
docker run --name bergen-postgres-test -e POSTGRES_USER=bergen_test -e POSTGRES_PASSWORD=bergen_test_local -e POSTGRES_DB=bergen_pedidos_test -p 127.0.0.1:5433:5432 -d postgres:17
```

La contraseña del ejemplo corresponde exclusivamente al
entorno local desechable de pruebas.

Si el contenedor ya existe y se encuentra detenido:

```powershell
docker start bergen-postgres-test
```

Verificar la disponibilidad de PostgreSQL:

```powershell
docker exec bergen-postgres-test pg_isready -U bergen_test -d bergen_pedidos_test
```

### Ejecución de pruebas de integración

Configurar la variable de entorno:

```powershell
$env:BERGEN_TEST_DB_PASSWORD = "bergen_test_local"
```

Ejecutar las pruebas desde la carpeta raíz del backend:

```powershell
.\mvnw.cmd test "-Dtest=PedidoServiceIntegrationTest" "-Dpedidos.integration=true"
```

Las pruebas requieren activación explícita mediante la propiedad
pedidos.integration=true.

Se utiliza una configuración exclusiva para las pruebas,
sin modificar application.yaml ni pom.xml.

La configuración create-drop permite crear y eliminar el
esquema de pruebas automáticamente.

Por este motivo, estas pruebas deben ejecutarse exclusivamente
sobre una base de datos local y desechable.

### Casos de prueba implementados

| Caso evaluado | Resultado |
|---|---|
| Verificación de conexión a PostgreSQL local | Aprobado |
| Creación exitosa y persistencia del pedido | Aprobado |
| Rollback ante un fallo durante el vaciado del carrito | Aprobado |

### Verificación de una compra exitosa

Se utilizaron datos de prueba con un producto cuyo precio
unitario era de $49.990, stock inicial de 5 unidades y una
cantidad solicitada de 2 unidades.

| Elemento verificado | Resultado |
|---|---|
| Pedidos registrados | 1 |
| Detalles registrados | 1 |
| Stock inicial | 5 |
| Stock final | 3 |
| Total del pedido | $99.980 |
| Productos restantes en el carrito | 0 |
| Estado del pedido | PENDIENTE_PAGO |

### Verificación del rollback

Para comprobar la reversión de una transacción se creó un
trigger de prueba en PostgreSQL que provoca intencionalmente
una excepción al eliminar los productos del carrito.

Después del fallo se verificó directamente el estado de
los registros en la base de datos.

| Elemento verificado | Resultado |
|---|---|
| Pedidos registrados | 0 |
| Detalles registrados | 0 |
| Stock inicial | 5 |
| Stock después del fallo | 5 |
| Cantidad conservada en el carrito | 2 |

Los resultados confirman que la transacción fue revertida
correctamente y que no quedaron cambios parciales en la
base de datos.

El trigger y su función se eliminan después de cada prueba.

### Resultados obtenidos

Fecha de ejecución: 27-11-2026.

```text
Tests run: 3, Failures: 0, Errors: 0, Skipped: 0

BUILD SUCCESS

Total time: 14.669 s
```

El mensaje "Fallo intencional al vaciar el carrito" corresponde
al escenario controlado utilizado para comprobar el rollback
y no representa un fallo de las pruebas.


### Pruebas de integración pendientes

| Caso de prueba | Estado |
|---|---|
| Compras simultáneas sobre un mismo producto | Pendiente |
| Consulta de pedidos propios mediante HTTP real | Pendiente |
| Consulta de pedidos ajenos mediante HTTP real | Pendiente |
| Acceso sin autenticación | Pendiente |
| Acceso del cliente a rutas del vendedor | Pendiente |
| Acceso autorizado del vendedor a sus endpoints | Pendiente |
| Integración con React y pruebas mediante Postman | Pendiente |

No se realizaron pruebas de escritura sobre la base de datos
compartida de Neon.

### Resumen general de pruebas

| Tipo de prueba | Aprobadas | Fallos | Errores |
|---|---:|---:|---:|
| Pruebas unitarias | 29 | 0 | 0 |
| Pruebas de integración | 3 | 0 | 0 |
| Total | 32 | 0 | 0 |

Las 32 pruebas fueron aprobadas en ejecuciones separadas
de Maven.

## Pendientes para el líder técnico

1. **SecurityConfig:** habilitar las rutas del módulo de pedidos,
   asignando los permisos correspondientes a CLIENTE y VENDEDOR.

2. **Rol VENDEDOR:** incorporar el rol y configurar sus permisos.
   Durante la revisión de la base de datos se encontraron
   únicamente los roles ADMIN y CLIENTE.

3. **Estado inicial:** verificar la existencia del estado
   PENDIENTE_PAGO en la tabla estado.

4. **Métodos de pago y envío:** verificar los registros activos,
   sus identificadores y sus costos. El retiro en tienda se
   identifica mediante el nombre "Retiro en tienda".

5. **Ciclo de vida del pedido:** confirmar el momento definitivo
   del descuento de stock y la política de cancelación de pedidos
   pendientes de pago. Actualmente el stock se descuenta al
   generar el pedido con estado PENDIENTE_PAGO.

6. **Integración con React:** conectar el checkout, el historial
   del cliente y el panel del vendedor con los endpoints
   documentados, manteniendo las sesiones, cookies y protección CSRF.

7. **Pruebas de integración:** la persistencia, el descuento de
   stock, el vaciado del carrito y el rollback fueron verificados
   correctamente sobre PostgreSQL local mediante Docker.

   Queda pendiente comprobar las compras simultáneas, los
   permisos reales de acceso y el funcionamiento de los endpoints
   mediante Postman, una vez integrada la configuración de seguridad.

8. **Integración de módulos:** verificar la compatibilidad de los
   bloqueos utilizados con las operaciones de otros módulos
   que modifican el carrito o el stock.


## Estado de la implementación

- 16 archivos Java incorporados.
- 6 repositorios.
- 3 DTO.
- 1 servicio.
- 2 controladores.
- 5 endpoints implementados.
- 3 archivos de pruebas unitarias.
- 1 archivo de pruebas de integración.
- 29 pruebas unitarias aprobadas.
- 3 pruebas de integración aprobadas.
- 32 pruebas totales aprobadas, sin fallos ni errores.
- Persistencia verificada sobre PostgreSQL local.
- Rollback transaccional verificado.
- Documentación técnica del módulo.

No se modificaron archivos existentes de otros módulos
ni configuraciones compartidas del proyecto.

La implementación del módulo de pedidos, sus pruebas unitarias
y las pruebas de integración transaccional se encuentran
completadas.

Queda pendiente la validación de compras simultáneas,
la autorización efectiva de los endpoints y la integración
con los demás componentes del sistema.

## Ampliación del módulo de pedidos - Contrato N.º 03

Fecha de actualización: 30-11-2026.

Rama: fix/integracion-pedidos.

### Objetivo

Complementar el módulo de pedidos con los endpoints necesarios
para integrar el proceso de compra desde React.

La ampliación permite consultar métodos de pago, métodos de envío,
regiones, comunas y direcciones del cliente, además de registrar
nuevas direcciones de entrega.

Se mantienen la autenticación mediante sesiones HTTP, las cookies
y la protección CSRF implementadas en el proyecto.

### Componentes incorporados

- CheckoutController.
- CheckoutService.
- RegionRepository.
- ComunaRepository.
- MetodoPagoDTO.
- MetodoEnvioDTO.
- RegionDTO.
- ComunaDTO.
- DireccionDTO.
- CrearDireccionDTO.
- CheckoutServiceTest.
- CheckoutControllerTest.
- CheckoutSecurityTest.

También se ampliaron los repositorios MetodoPagoRepository,
MetodoEnvioRepository y DireccionRepository.

Se actualizaron las reglas de SecurityConfig con autorización
del equipo, exclusivamente para habilitar los nuevos endpoints
del checkout al rol CLIENTE.

No se modificó la estructura de la base de datos ni se
incorporaron nuevas dependencias al proyecto.

### Endpoints complementarios del checkout

| Método | Ruta | Rol | Respuesta exitosa |
|---|---|---|---|
| GET | /api/v2/metodos-pago | CLIENTE | 200 OK |
| GET | /api/v2/metodos-envio | CLIENTE | 200 OK |
| GET | /api/v2/regiones | CLIENTE | 200 OK |
| GET | /api/v2/regiones/{idRegion}/comunas | CLIENTE | 200 OK |
| GET | /api/v2/direcciones | CLIENTE | 200 OK |
| POST | /api/v2/direcciones | CLIENTE | 201 Created |

Todos los endpoints requieren una sesión autenticada con
el rol CLIENTE.

El registro de direcciones requiere además un token CSRF válido.

### Consultar métodos de pago

GET /api/v2/metodos-pago

Devuelve los métodos de pago activos, ordenados por su
identificador.

No requiere parámetros ni cuerpo de solicitud.

Respuesta HTTP 200 OK:

```json
[
    {
        "idMetodoPago": 1,
        "nombre": "Tarjeta de débito",
        "descripcion": "Pago con tarjeta de débito"
    },
    {
        "idMetodoPago": 2,
        "nombre": "Tarjeta de crédito",
        "descripcion": "Pago con tarjeta de crédito"
    },
    {
        "idMetodoPago": 3,
        "nombre": "Transferencia bancaria",
        "descripcion": "Pago mediante transferencia"
    }
]
```

El frontend debe utilizar el identificador del método
seleccionado al momento de crear el pedido.

No se realiza ningún cobro real ni se solicitan datos
bancarios al cliente.


### Consultar métodos de envío

GET /api/v2/metodos-envio

Devuelve los métodos de envío activos, ordenados por su
identificador, incluyendo el costo y el plazo estimado
de entrega.

No requiere parámetros ni cuerpo de solicitud.

Respuesta HTTP 200 OK:

```json
[
    {
        "idMetodoEnvio": 1,
        "nombre": "Despacho estándar",
        "descripcion": "Entrega a domicilio",
        "costo": 3990,
        "plazoEstimadoDias": 5
    },
    {
        "idMetodoEnvio": 2,
        "nombre": "Despacho express",
        "descripcion": "Entrega prioritaria a domicilio",
        "costo": 6990,
        "plazoEstimadoDias": 2
    },
    {
        "idMetodoEnvio": 3,
        "nombre": "Retiro en tienda",
        "descripcion": "Retiro presencial sin costo",
        "costo": 0,
        "plazoEstimadoDias": 1
    }
]
```

Cuando el cliente selecciona un despacho a domicilio,
debe proporcionar una dirección válida.

Para el retiro en tienda no se requiere una dirección.

El frontend debe consultar los métodos disponibles mediante
la API, sin utilizar identificadores ni costos fijos.

El backend es responsable de calcular el costo definitivo
del envío y el total del pedido.

Los ejemplos JSON son ilustrativos. Los valores definitivos
se obtienen de los registros activos de la base de datos.

### Consultar regiones

GET /api/v2/regiones

Devuelve las regiones disponibles en la base de datos,
ordenadas alfabéticamente por nombre.

No requiere parámetros ni cuerpo de solicitud.

Respuesta HTTP 200 OK:

```json
[
    {
        "idRegion": 1,
        "nombre": "Metropolitana"
    }
]
```

El frontend debe utilizar esta información para mostrar
las regiones disponibles en el formulario de dirección.


### Consultar comunas de una región

GET /api/v2/regiones/{idRegion}/comunas

Devuelve las comunas asociadas a la región seleccionada,
ordenadas alfabéticamente por nombre.

Parámetro de ruta:

- idRegion: identificador de la región seleccionada.

Ejemplo de solicitud:

GET /api/v2/regiones/1/comunas

Respuesta HTTP 200 OK:

```json
[
    {
        "idComuna": 1,
        "nombre": "Maipú",
        "idRegion": 1
    }
]
```

Si la región existe, pero no tiene comunas asociadas,
se devuelve una lista vacía.

Si la región no existe, se devuelve HTTP 404 Not Found:

```json
{
    "status": 404,
    "mensaje": "Región no encontrada"
}
```

El frontend debe actualizar las comunas disponibles
cada vez que el cliente seleccione una región diferente.

Los identificadores y nombres utilizados en estos
ejemplos son ilustrativos. Los datos definitivos
se obtienen mediante las consultas a la API.

Durante la revisión de Neon se verificó la existencia
de 16 regiones y 32 comunas registradas.

### Consultar direcciones del cliente

GET /api/v2/direcciones

Devuelve las direcciones activas del cliente autenticado,
ordenadas por su identificador.

El identificador del usuario se obtiene desde la sesión HTTP.
No se recibe como parámetro de la solicitud.

Respuesta HTTP 200 OK:

```json
[
    {
        "idDireccion": 1,
        "idRegion": 1,
        "nombreRegion": "Metropolitana",
        "idComuna": 1,
        "nombreComuna": "Maipú",
        "alias": "Casa",
        "calle": "Avenida Central",
        "numero": "123",
        "departamento": null,
        "referencia": null,
        "codigoPostal": null
    }
]
```

Si el cliente no tiene direcciones activas, se devuelve
una lista vacía:

```json
[]
```

El frontend debe permitir seleccionar una dirección existente
o registrar una nueva.


### Registrar una dirección

POST /api/v2/direcciones

Registra una nueva dirección asociada al cliente autenticado.

La solicitud requiere una sesión activa, un token CSRF válido
y un cuerpo JSON.

Content-Type: application/json

Ejemplo de solicitud:

```json
{
    "idComuna": 1,
    "alias": "Casa",
    "calle": "Avenida Central",
    "numero": "123",
    "departamento": null,
    "referencia": null,
    "codigoPostal": null
}
```

#### Validaciones de entrada

| Campo | Obligatorio | Validación |
|---|---|---|
| idComuna | Sí | Identificador mayor que cero |
| alias | No | Máximo 50 caracteres |
| calle | Sí | Máximo 150 caracteres |
| numero | Sí | Máximo 20 caracteres |
| departamento | No | Máximo 50 caracteres |
| referencia | No | Máximo 255 caracteres |
| codigoPostal | No | Máximo 15 caracteres |

La comuna debe existir en la base de datos.

La región se obtiene mediante la comuna seleccionada.
El usuario se obtiene desde la sesión autenticada.

La dirección se registra como activa.

Respuesta HTTP 201 Created:

```json
{
    "idDireccion": 1,
    "idRegion": 1,
    "nombreRegion": "Metropolitana",
    "idComuna": 1,
    "nombreComuna": "Maipú",
    "alias": "Casa",
    "calle": "Avenida Central",
    "numero": "123",
    "departamento": null,
    "referencia": null,
    "codigoPostal": null
}
```

El frontend debe utilizar el identificador de la dirección
devuelta por el backend para crear el pedido.

No se permite registrar direcciones en nombre de otros
usuarios mediante este endpoint.

Los datos utilizados en los ejemplos son ilustrativos.

### Seguridad y autorización

Los endpoints complementarios del checkout están restringidos
a usuarios autenticados con el rol CLIENTE.

La autorización se realiza mediante SecurityConfig,
manteniendo el sistema de sesiones HTTP existente.

| Operación | CLIENTE | ADMIN | VENDEDOR |
|---|---|---|---|
| Consultar métodos de pago | Permitido | Denegado | Denegado |
| Consultar métodos de envío | Permitido | Denegado | Denegado |
| Consultar regiones | Permitido | Denegado | Denegado |
| Consultar comunas | Permitido | Denegado | Denegado |
| Consultar direcciones | Permitido | Denegado | Denegado |
| Registrar direcciones | Permitido | Denegado | Denegado |

El frontend debe incluir credentials: "include" en las
solicitudes para mantener la sesión HTTP.

Las solicitudes POST deben incluir el encabezado X-XSRF-TOKEN
con un token CSRF válido, utilizando el mecanismo de
autenticación existente.

No se implementó JWT ni un sistema de autenticación adicional.


### Manejo de errores

| Código HTTP | Situación |
|---|---|
| 400 Bad Request | Datos de dirección inválidos |
| 401 Unauthorized | Usuario sin autenticación, con CSRF válido cuando corresponda |
| 403 Forbidden | Usuario sin permisos o token CSRF ausente o inválido |
| 404 Not Found | Región, comuna o usuario inexistente |
| 500 Internal Server Error | Error interno no controlado |

Ejemplo de respuesta ante una región inexistente:

```json
{
    "status": 404,
    "mensaje": "Región no encontrada"
}
```

Ejemplo de respuesta ante una comuna inexistente:

```json
{
    "status": 404,
    "mensaje": "Comuna no encontrada"
}
```

Los errores del servicio y las validaciones se gestionan
mediante GlobalExceptionHandler.

Las solicitudes rechazadas por los filtros de Spring Security
no necesariamente incluyen un cuerpo JSON.

El frontend debe mostrar mensajes adecuados según el código
HTTP recibido, sin depender exclusivamente del contenido
de la respuesta.

Las reglas de autorización y protección CSRF fueron verificadas
mediante pruebas automatizadas con los filtros reales de
Spring Security y sesiones simuladas.

Queda pendiente verificar el flujo completo de autenticación
y obtención del token CSRF desde React.

### Pruebas automatizadas del checkout

Fecha de ejecución: 30-11-2026.

Se incorporaron tres archivos de pruebas para verificar
el funcionamiento de los nuevos endpoints del checkout.

#### CheckoutServiceTest

Se realizaron 9 pruebas unitarias utilizando JUnit y Mockito.

Casos verificados:

- Consulta de métodos de pago.
- Consulta de métodos de envío.
- Consulta de regiones.
- Consulta de comunas.
- Consulta de comunas con región inexistente.
- Consulta de direcciones del cliente.
- Registro correcto de una dirección.
- Registro con comuna inexistente.
- Registro con usuario inexistente.

#### CheckoutControllerTest

Se realizaron 8 pruebas utilizando MockMvc y Mockito.

Se verificaron las respuestas HTTP, la estructura JSON,
las validaciones de entrada y la utilización del
identificador del cliente autenticado.

#### CheckoutSecurityTest

Se realizaron 22 pruebas utilizando MockMvc y los
filtros reales de Spring Security.

Se verificaron los siguientes escenarios:

- Acceso autorizado para el rol CLIENTE.
- Acceso denegado para el rol ADMIN.
- Acceso denegado para el rol VENDEDOR.
- Solicitudes sin autenticación.
- Registro de direcciones sin token CSRF.
- Registro de direcciones con token CSRF inválido.
- Registro de direcciones con token CSRF válido.

Las pruebas utilizaron sesiones y servicios simulados,
sin modificar la configuración original de seguridad
durante su ejecución.


### Comandos de ejecución

```powershell
.\mvnw.cmd "-Dtest=CheckoutServiceTest" test
.\mvnw.cmd "-Dtest=CheckoutControllerTest" test
.\mvnw.cmd "-Dtest=CheckoutSecurityTest" test
```

### Resultados obtenidos

| Archivo de pruebas | Aprobadas | Fallos | Errores |
|---|---:|---:|---:|
| CheckoutServiceTest | 9 | 0 | 0 |
| CheckoutControllerTest | 8 | 0 | 0 |
| CheckoutSecurityTest | 22 | 0 | 0 |
| Total | 39 | 0 | 0 |

Todas las pruebas finalizaron con BUILD SUCCESS.

No se realizaron operaciones de escritura sobre Neon
durante estas pruebas.

### Resumen acumulado del módulo

| Etapa | Pruebas aprobadas |
|---|---:|
| Módulo original de pedidos | 29 |
| Integración transaccional con PostgreSQL local | 3 |
| Ampliación del checkout | 39 |
| Total acumulado | 71 |

Los resultados corresponden a ejecuciones realizadas
en diferentes etapas del desarrollo.

Queda pendiente la verificación integral del proceso
de compra desde React, utilizando sesiones reales
y la base de datos compartida de Neon.

### Actualización de pendientes del módulo original

Durante el desarrollo del Contrato N.º 03 se revisaron
los pendientes registrados en la implementación original
del módulo de pedidos.

| Pendiente original | Estado actual |
|---|---|
| Autorización de endpoints de pedidos | Configurada |
| Incorporación del rol VENDEDOR | Completado |
| Existencia del estado PENDIENTE_PAGO | Verificado en Neon |
| Métodos de pago y envío activos | Verificado en Neon |
| Endpoints complementarios del checkout | Implementados |
| Seguridad de los endpoints del checkout | Verificada mediante pruebas automatizadas |
| Integración con React | En desarrollo |
| Compras simultáneas | Pendiente |
| Política de cancelación de pedidos | Pendiente de definición |
| Compatibilidad entre operaciones concurrentes de otros módulos | Pendiente de verificación |
| Pruebas HTTP reales y persistencia en Neon | Pendiente |

Los endpoints de consulta general de pedidos permiten
el acceso a los roles ADMIN y VENDEDOR.

Los endpoints de creación de pedidos, historial propio
y operaciones complementarias del checkout están
restringidos al rol CLIENTE.


### Estado de la ampliación del backend

- 13 archivos Java nuevos.
- 3 repositorios existentes ampliados.
- 2 repositorios nuevos.
- 6 DTO nuevos.
- 1 servicio nuevo.
- 1 controlador nuevo.
- 6 endpoints complementarios implementados.
- 3 archivos nuevos de pruebas automatizadas.
- 39 pruebas nuevas aprobadas.
- 71 pruebas aprobadas acumuladas entre ambas etapas.
- Autorización y protección CSRF verificadas para el checkout.
- Documentación técnica actualizada.

No se incorporaron nuevas dependencias ni se modificó
la estructura de la base de datos.

La ampliación del backend proporciona los endpoints
necesarios para continuar la integración del proceso
de compra desde React.

Queda pendiente verificar el funcionamiento integral
del sistema mediante solicitudes HTTP reales y comprobar
la persistencia de los pedidos y direcciones en Neon.

### Verificación HTTP real y conexión con Neon

Fecha de ejecución: 30-11-2026.

Se inició el backend localmente en el puerto 8081,
utilizando la base de datos bergen_db alojada en Neon.

Hibernate se ejecutó con ddl-auto: validate, sin modificar
la estructura de la base de datos.

#### Autenticación y autorización

| Prueba | Esperado | Obtenido |
|---|---:|---:|
| Métodos de pago sin autenticación | 401 | 401 |
| Inicio de sesión del vendedor | 200 | 200 |
| Métodos de pago como vendedor | 403 | 403 |
| Consulta de pedidos como vendedor | 200 | 200 |
| Inicio de sesión del cliente | 200 | 200 |

Se utilizaron sesiones HTTP independientes para ambos usuarios
y el mecanismo existente de protección CSRF.

#### Endpoints complementarios

| Endpoint | Código HTTP | Resultado |
|---|---:|---|
| GET /api/v2/metodos-pago | 200 | 3 métodos activos |
| GET /api/v2/metodos-envio | 200 | 3 métodos activos |
| GET /api/v2/regiones | 200 | 16 regiones |
| GET /api/v2/regiones/13/comunas | 200 | 2 comunas |
| GET /api/v2/direcciones | 200 | Lista inicialmente vacía |
| POST /api/v2/direcciones | 201 | Dirección registrada |

#### Verificación de persistencia

Con autorización del equipo se registró una dirección
ficticia mediante el endpoint POST /api/v2/direcciones.

Posteriormente se consultaron las direcciones del cliente
y se comprobó la existencia del registro directamente
en Neon mediante una consulta SELECT.

| Campo | Valor |
|---|---|
| id_direccion | 1 |
| id_usuario | 6 |
| id_comuna | 26 |
| alias | Prueba checkout |
| activa | true |

Se verificó también la correcta codificación UTF-8
de las respuestas JSON.

Los seis endpoints complementarios fueron comprobados
satisfactoriamente mediante solicitudes HTTP reales.

No se registraron pedidos ni se modificó el stock
durante esta etapa.

Queda pendiente la integración del checkout con React
y la verificación del proceso completo de compra.