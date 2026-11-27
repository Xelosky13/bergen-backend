
package com.bergenperfumes.bergen_backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.http.HttpMethod;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.security.web.SecurityFilterChain;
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

            // Reglas de autorización
            .authorizeHttpRequests(auth -> auth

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

                // Administración de productos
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

                // Carrito: requiere autenticación
                .requestMatchers(
                    "/api/v2/carrito",
                    "/api/v2/carrito/**"
                ).authenticated()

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

                // Otros endpoints todavía no habilitados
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
