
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
                    "/api/productos",
                    "/api/productos/**"
                ).permitAll()

                // Registro público
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/autenticacion/registro",
                    "/api/autenticacion/login"
                ).permitAll()

                // Consulta de token CSRF
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/autenticacion/csrf"
                ).permitAll()

                // Administración de productos
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/productos",
                    "/api/productos/**"
                ).hasRole("ADMIN")

                .requestMatchers(
                    HttpMethod.PUT,
                    "/api/productos/**"
                ).hasRole("ADMIN")

                .requestMatchers(
                    HttpMethod.DELETE,
                    "/api/productos/**"
                ).hasRole("ADMIN")

                // Carrito: requiere autenticación
                .requestMatchers(
                    "/api/carrito",
                    "/api/carrito/**"
                ).authenticated()

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/autenticacion/sesion"
                ).authenticated()

                .requestMatchers(
                    HttpMethod.POST,
                    "/api/autenticacion/logout"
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
