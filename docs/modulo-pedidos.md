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
| `test/.../service/PedidoServiceTest.java` | 18 pruebas unitarias de lógica de negocio |
| `test/.../controller/PedidoControllerTest.java` | 6 pruebas unitarias del controlador del cliente |
| `test/.../controller/OrdenVendedorControllerTest.java` | 4 pruebas unitarias del controlador del vendedor |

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
@Transactional de Spring Boot para ejecutar las operaciones
de creación del pedido dentro de una misma transacción.

Las operaciones incluidas son:

1. Guardar el pedido.
2. Guardar los detalles del pedido.
3. Descontar el stock de los productos.
4. Eliminar los productos del carrito.
5. Actualizar la fecha de modificación del carrito.

Si ocurre una excepción no comprobada durante estas operaciones,
Spring debe revertir los cambios realizados dentro de la
transacción mediante rollback.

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

Esta implementación no requiere modificar los repositorios
existentes de otros integrantes.

### Transacciones de consulta

Los métodos de consulta de pedidos utilizan la anotación
@Transactional(readOnly = true), debido a que solamente
recuperan información y no necesitan modificar registros.

### Alcance de la verificación

Las pruebas unitarias comprueban las llamadas al mecanismo
de bloqueo, las validaciones de stock y las operaciones
realizadas por el servicio.

Sin embargo, las pruebas con Mockito no permiten comprobar
el comportamiento real de los bloqueos ni del rollback
en PostgreSQL.

Estas comprobaciones quedan pendientes de pruebas de
integración en una base de datos aislada.

También se debe verificar la compatibilidad del mecanismo
de bloqueo con las operaciones de otros módulos que
modifiquen el carrito o el stock.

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
| PedidoServiceTest | 18 | 0 | 0 | 0 |
| PedidoControllerTest | 6 | 0 | 0 | 0 |
| OrdenVendedorControllerTest | 4 | 0 | 0 | 0 |
| Total | 28 | 0 | 0 | 0 |

Resultado de Maven:

```text
Tests run: 28, Failures: 0, Errors: 0, Skipped: 0

BUILD SUCCESS

Total time: 8.470 s
```

El 100 % de las pruebas unitarias planificadas fue aprobado.

Las pruebas utilizan dependencias simuladas, por lo que no
generan pedidos reales ni modifican registros en Neon.

Durante la ejecución se presentaron advertencias relacionadas
con la carga dinámica del agente de Mockito. Estas advertencias
no afectaron los resultados de las pruebas.

No se modificó el pom.xml ni las dependencias existentes.

Los resultados no representan una medición de cobertura total
del código ni sustituyen las pruebas de integración.

## Pruebas de integración

Las pruebas de integración deberán realizarse en un entorno
controlado, utilizando una base de datos de pruebas aislada.

| Caso de prueba | Resultado esperado | Estado |
|---|---|---|
| Creación real de un pedido | Pedido y detalles almacenados correctamente | Pendiente |
| Descuento de stock | Stock actualizado según las cantidades compradas | Pendiente |
| Vaciado del carrito | Carrito vacío después de generar el pedido | Pendiente |
| Rollback ante un error | Ningún cambio parcial en la base de datos | Pendiente |
| Compras simultáneas | Evitar ventas superiores al stock disponible | Pendiente |
| Consulta de pedidos propios | Acceso permitido al propietario | Pendiente |
| Consulta de pedidos ajenos | Acceso rechazado | Pendiente |
| Acceso sin autenticación | Solicitud rechazada | Pendiente |
| Acceso del cliente a rutas del vendedor | Solicitud rechazada | Pendiente |
| Acceso del vendedor a sus endpoints | Consulta permitida | Pendiente |
| Retiro en tienda sin dirección | Pedido generado correctamente | Pendiente |

No se realizaron pruebas de escritura sobre la base de datos
compartida de Neon, para evitar afectar los registros utilizados
por otros integrantes del proyecto.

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

7. **Pruebas de integración:** coordinar un entorno aislado para
   comprobar la persistencia, el rollback, las compras simultáneas
   y los permisos reales de acceso.

8. **Integración de módulos:** verificar la compatibilidad de los
   bloqueos utilizados con las operaciones de otros módulos
   que modifican el carrito o el stock.

## Estado de la implementación

- 15 archivos Java incorporados.
- 6 repositorios.
- 3 DTO.
- 1 servicio.
- 2 controladores.
- 5 endpoints implementados.
- 3 archivos de pruebas unitarias.
- 28 pruebas aprobadas, sin fallos ni errores.
- Documentación técnica del módulo.

No se modificaron archivos existentes ni configuraciones
compartidas del proyecto.

La implementación del módulo y sus pruebas unitarias están
completadas según el plan de desarrollo. La validación integral
del funcionamiento queda pendiente de la integración con los
demás componentes del sistema.