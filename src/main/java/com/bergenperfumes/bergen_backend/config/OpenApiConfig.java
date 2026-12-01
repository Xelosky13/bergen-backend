
package com.bergenperfumes.bergen_backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;

// Información general de la documentación OpenAPI.
// Swagger UI queda disponible en /swagger-ui.html y el JSON en /v3/api-docs.
@Configuration
public class OpenApiConfig {

    private static final String DESCRIPCION = """
            API REST de Bergen Perfumes.

            **Autenticación:** la API usa sesión con cookie y token CSRF.
            1. Ejecuta `GET /api/v2/autenticacion/csrf` para obtener la cookie `XSRF-TOKEN`.
            2. Inicia sesión con `POST /api/v2/autenticacion/login`.
            3. Desde ese momento, Swagger UI envía automáticamente el token CSRF
               (cabecera `X-XSRF-TOKEN`) en las operaciones `POST`, `PUT` y `DELETE`.

            **Roles:** la consulta de productos es pública. Crear, editar,
            desactivar productos y subir imágenes requiere el rol `ADMIN`.
            """;

    @Bean
    public OpenAPI bergenOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Bergen Perfumes API")
                        .version("v2")
                        .description(DESCRIPCION));
    }
}
