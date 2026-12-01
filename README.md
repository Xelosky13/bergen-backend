# Bergen Perfumes | Backend

API REST desarrollada para Bergen Perfumes, aplicación web de comercio electrónico especializada en la venta de perfumes.

El proyecto corresponde a la asignatura Desarrollo Fullstack II (DSY1104), Duoc UC, y tiene como objetivo integrar la lógica de negocio, persistencia de datos, autenticación y autorización con una aplicación frontend desarrollada en React.

## Enlaces del proyecto

| Recurso | Enlace |
|---|---|
| API REST | https://bergen-backend.onrender.com |
| Swagger UI | https://bergen-backend.onrender.com/swagger-ui/index.html |
| Frontend en Vercel | https://bergen-perfumes-react.vercel.app |
| Frontend en Render | https://bergen-perfumes.onrender.com |
| Repositorio frontend | https://github.com/francfernandeza-alt/bergen-perfumes-react |
| Repositorio backend | https://github.com/Xelosky13/bergen-backend |

## Tecnologías utilizadas

- Java 21
- Spring Boot 4
- Spring Web
- Spring Data JPA
- Spring Security
- Hibernate
- PostgreSQL
- Neon
- Maven
- Swagger y OpenAPI
- JUnit 5
- Mockito
- Docker
- Render
- ImgBB
- Git y GitHub

## Arquitectura del backend

La aplicación utiliza una arquitectura por capas, separando las responsabilidades de acceso a datos, lógica de negocio, seguridad y exposición de servicios REST.

```text
Frontend React
      ↓
Controladores REST
      ↓
Servicios
      ↓
Repositorios JPA
      ↓
PostgreSQL - Neon
```

### Responsabilidades

| Elemento | Responsabilidad |
|---|---|
| Controller | Recibir solicitudes HTTP y entregar respuestas |
| Service | Implementar la lógica de negocio |
| Repository | Gestionar el acceso a la base de datos |
| Entidades | Representar el modelo de datos relacional |
| DTO | Transferir información entre sistemas |
| Configuración | Configurar seguridad y servicios de la aplicación |
| Excepciones | Gestionar errores y respuestas de la API |

## Base de datos

El sistema utiliza PostgreSQL como motor de base de datos relacional, alojado en la plataforma Neon.

El modelo contempla información relacionada con:

- Usuarios y roles.
- Productos, categorías, marcas e imágenes.
- Carritos y sus productos.
- Pedidos y detalles de pedidos.
- Direcciones, regiones y comunas.
- Métodos de pago y envío.

La persistencia se realiza mediante Spring Data JPA e Hibernate, utilizando entidades y repositorios para interactuar con la base de datos.

## Lógica de negocio

### Usuarios

- Registro de clientes.
- Validación de credenciales.
- Almacenamiento seguro de contraseñas mediante BCrypt.
- Gestión de sesiones y roles.

### Productos

- Consulta del catálogo.
- Consulta individual de productos.
- Filtrado por categorías y marcas.
- Creación y actualización de productos.
- Desactivación lógica de productos.
- Administración de precios, stock e imágenes.

### Carrito

- Incorporación de productos.
- Modificación de cantidades.
- Eliminación de productos.
- Validación de disponibilidad y stock.
- Asociación del carrito con el usuario autenticado.

### Pedidos

- Validación de los productos del carrito.
- Validación de stock.
- Selección de dirección, método de pago y envío.
- Cálculo de los montos correspondientes.
- Registro del pedido y sus detalles.
- Descuento de stock.
- Limpieza del carrito tras confirmar el pedido.
- Consulta de pedidos según los permisos del usuario.

La creación de pedidos utiliza transacciones para mantener la consistencia de las operaciones sobre la base de datos.

## API REST

Los servicios se encuentran versionados bajo la ruta `/api/v2`.

### Principales endpoints

| Método | Endpoint | Funcionalidad |
|---|---|---|
| GET | /api/v2/productos | Listar productos |
| GET | /api/v2/productos/{id} | Consultar producto |
| POST | /api/v2/productos | Crear producto |
| PUT | /api/v2/productos/{id} | Actualizar producto |
| DELETE | /api/v2/productos/{id} | Desactivar producto |
| POST | /api/v2/autenticacion/registro | Registrar cliente |
| POST | /api/v2/autenticacion/login | Iniciar sesión |
| GET | /api/v2/autenticacion/sesion | Consultar sesión |
| POST | /api/v2/autenticacion/logout | Cerrar sesión |
| GET | /api/v2/autenticacion/csrf | Obtener token CSRF |
| GET | /api/v2/carrito | Consultar carrito |
| POST | /api/v2/pedidos | Crear pedido |
| GET | /api/v2/pedidos | Consultar pedidos del cliente |
| GET | /api/v2/pedidos/{idPedido} | Consultar detalle de pedido |
| GET | /api/v2/vendedor/pedidos | Consultar pedidos administrativos |
| GET | /api/v2/vendedor/pedidos/{idPedido} | Consultar detalle administrativo |
| GET | /api/v2/metodos-pago | Consultar métodos de pago |
| GET | /api/v2/metodos-envio | Consultar métodos de envío |
| GET | /api/v2/regiones | Consultar regiones |
| GET | /api/v2/regiones/{idRegion}/comunas | Consultar comunas |
| GET | /api/v2/direcciones | Consultar direcciones del cliente |
| POST | /api/v2/direcciones | Registrar dirección |

La documentación completa de los endpoints, parámetros y esquemas se encuentra disponible en Swagger.

- Producción: https://bergen-backend.onrender.com/swagger-ui/index.html
- Local: http://localhost:8081/swagger-ui/index.html

## Autenticación y autorización

La seguridad se implementa mediante Spring Security, utilizando sesiones HTTP, cookies y control de acceso basado en roles.

La aplicación utiliza sesiones administradas por el servidor en lugar de JWT, conforme a la alternativa autorizada por el docente.

Las contraseñas se almacenan mediante BCrypt y las operaciones que modifican datos se encuentran protegidas mediante CSRF.

### Roles y permisos

| Operación | Invitado | Cliente | Vendedor | Administrador |
|---|---|---|---|---|
| Consultar productos | Sí | Sí | Sí | Sí |
| Gestionar productos | No | No | No | Sí |
| Gestionar carrito persistente | No | Sí | No | No |
| Crear pedidos | No | Sí | No | No |
| Consultar pedidos propios | No | Sí | No | No |
| Consultar pedidos administrativos | No | No | Sí | Sí |
| Cargar imágenes | No | No | No | Sí |

El backend valida los permisos independientemente de las restricciones implementadas en el frontend.

Las consultas de información personal, como direcciones y pedidos del cliente, se realizan considerando la identidad del usuario autenticado.

## Integración de imágenes

La aplicación utiliza ImgBB como servicio externo de almacenamiento de imágenes.

El flujo de carga es:

1. El administrador selecciona una imagen desde el frontend.
2. El frontend envía el archivo al backend.
3. El backend valida el archivo.
4. El backend realiza la carga a ImgBB.
5. La URL de la imagen se almacena en PostgreSQL.
6. El frontend utiliza la URL para mostrar la imagen.

La clave de acceso a ImgBB se configura mediante la variable de entorno `IMGBB_API_KEY` y debe mantenerse exclusivamente en el backend.

## Instalación y ejecución

### Requisitos

- Java 21
- Git
- Acceso a PostgreSQL
- Maven Wrapper incluido en el proyecto

La conexión a la base de datos debe encontrarse correctamente configurada antes de iniciar la aplicación.

### Ejecutar en Windows

```cmd
mvnw.cmd spring-boot:run
```

### Ejecutar en Linux o macOS

```bash
./mvnw spring-boot:run
```

El servidor utiliza el puerto 8081 en el entorno local.

## Ejecución con Docker

Desde el directorio que contiene el archivo `compose.yaml` y ambos proyectos:

```bash
docker compose up -d --build
```

El backend y el frontend se ejecutan en contenedores independientes, conectados mediante una red Docker.

La base de datos permanece alojada en Neon.

## Pruebas automatizadas

El backend utiliza JUnit y Mockito para validar controladores, servicios, seguridad y lógica de negocio.

### Ejecutar las pruebas en Windows

```cmd
mvnw.cmd test
```

### Resultado de la validación final

| Indicador | Resultado |
|---|---:|
| Pruebas contabilizadas | 126 |
| Pruebas aprobadas | 123 |
| Fallos | 0 |
| Errores | 0 |
| Pruebas omitidas | 3 |
| Resultado de Maven | BUILD SUCCESS |

Las tres pruebas omitidas corresponden a PedidoServiceIntegrationTest.

## Despliegue e integración

El backend se encuentra desplegado en Render y conectado a PostgreSQL mediante Neon.

La misma API es consumida por los despliegues del frontend en Vercel y Render.

```text
Frontend Vercel ──┐
                  ├── Backend Render ── PostgreSQL Neon
Frontend Render ──┘          │
                             └── ImgBB
```

Se utiliza UptimeRobot para monitorear la disponibilidad de los servicios publicados.

## Documentación complementaria

- [Módulo de pedidos](docs/modulo-pedidos.md)
- [Módulo de imágenes e integración con ImgBB](docs/modulo-imagenes-imgbb.md)
- [Documentación de API mediante Swagger](https://bergen-backend.onrender.com/swagger-ui/index.html)

## Control de versiones

El desarrollo se realiza mediante Git y GitHub, utilizando ramas de trabajo, commits y pull requests para integrar las funcionalidades desarrolladas por los integrantes del equipo.

## Alcance académico

El sistema implementa la gestión de pedidos y selección de métodos de pago, sin realizar transacciones bancarias reales.

---

Duoc UC | Desarrollo Fullstack II | 2026