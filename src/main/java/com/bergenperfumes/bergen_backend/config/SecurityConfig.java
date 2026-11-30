
package com.bergenperfumes.bergen_backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http
    ) throws Exception {

        http
            // Utilizar la configuración CORS
            .cors(cors -> {})

            // Protección contra solicitudes CSRF
            .csrf(csrf -> csrf
                .csrfTokenRepository(
                    CookieCsrfTokenRepository.withHttpOnlyFalse()
                )
            )

            // Sesiones HTTP
            .sessionManagement(session -> session
                .sessionCreationPolicy(
                    SessionCreationPolicy.IF_REQUIRED
                )
            )

            // Respuesta para usuarios no autenticados
            .exceptionHandling(exception -> exception
                .authenticationEntryPoint(
                    new HttpStatusEntryPoint(
                        HttpStatus.UNAUTHORIZED
                    )
                )
            )

            // Reglas de autorización
            .authorizeHttpRequests(auth -> auth

                // Documentación Swagger y OpenAPI
                .requestMatchers(
                    HttpMethod.GET,
                    "/swagger-ui.html",
                    "/swagger-ui/**",
                    "/v3/api-docs",
                    "/v3/api-docs/**",
                    "/v3/api-docs.yaml"
                ).permitAll()

                // Catálogo público: solo consultas
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/v2/productos",
                    "/api/v2/productos/**"
                ).permitAll()

                // Registro e inicio de sesión públicos
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/v2/autenticacion/registro",
                    "/api/v2/autenticacion/login"
                ).permitAll()

                // Consulta de token CSRF
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/v2/autenticacion/csrf"
                ).permitAll()

                // Administración de productos e imágenes
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/v2/productos",
                    "/api/v2/productos/**"
                ).hasRole("ADMIN")

                .requestMatchers(
                    HttpMethod.PUT,
                    "/api/v2/productos/**"
                ).hasRole("ADMIN")

                .requestMatchers(
                    HttpMethod.DELETE,
                    "/api/v2/productos/**"
                ).hasRole("ADMIN")

                // Carrito persistente: solo clientes
                .requestMatchers(
                    "/api/v2/carrito",
                    "/api/v2/carrito/**"
                ).hasRole("CLIENTE")

                // Consultas complementarias del checkout: solo clientes
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/v2/metodos-pago",
                    "/api/v2/metodos-envio",
                    "/api/v2/regiones",
                    "/api/v2/regiones/*/comunas",
                    "/api/v2/direcciones"
                ).hasRole("CLIENTE")

                // Registro de direcciones: solo clientes
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/v2/direcciones"
                ).hasRole("CLIENTE")

                // Creación de pedidos: solo clientes
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/v2/pedidos"
                ).hasRole("CLIENTE")

                // Historial y detalle de pedidos propios
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/v2/pedidos",
                    "/api/v2/pedidos/*"
                ).hasRole("CLIENTE")

                // Consulta general de órdenes
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/v2/vendedor/pedidos",
                    "/api/v2/vendedor/pedidos/*"
                ).hasAnyRole("ADMIN", "VENDEDOR")

                // Consulta de sesión
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/v2/autenticacion/sesion"
                ).authenticated()

                // Cierre de sesión
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/v2/autenticacion/logout"
                ).authenticated()

                // Denegar endpoints no autorizados
                .anyRequest().denyAll()
            )

            // No utilizaremos el formulario de Spring
            .formLogin(form -> form.disable())

            // No utilizaremos autenticación HTTP Basic
            .httpBasic(basic -> basic.disable())

            // Utilizaremos nuestro propio endpoint de logout
            .logout(logout -> logout.disable());

        return http.build();
    }
}
