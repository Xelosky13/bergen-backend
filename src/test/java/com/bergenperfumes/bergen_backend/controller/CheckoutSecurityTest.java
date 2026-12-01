package com.bergenperfumes.bergen_backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;

import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.FilterChainProxy;
import jakarta.servlet.http.Cookie;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.XorCsrfTokenRequestAttributeHandler;
import com.bergenperfumes.bergen_backend.dto.checkout.CrearDireccionDTO;
import com.bergenperfumes.bergen_backend.dto.checkout.DireccionDTO;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.http.MediaType;
import com.bergenperfumes.bergen_backend.config.SecurityConfig;
import com.bergenperfumes.bergen_backend.security.ServicioUsuarioAutenticado;
import com.bergenperfumes.bergen_backend.service.CheckoutService;

@SpringJUnitWebConfig(CheckoutSecurityTest.ConfiguracionTest.class)
class CheckoutSecurityTest {

    @Configuration
    @EnableWebMvc
    @EnableWebSecurity
    @Import({SecurityConfig.class, CheckoutController.class})
    static class ConfiguracionTest {

        @Bean
        CheckoutService checkoutService() {
            return mock(CheckoutService.class);
        }

        @Bean
        ServicioUsuarioAutenticado servicioUsuarioAutenticado() {
            return mock(ServicioUsuarioAutenticado.class);
        }
    }

    @Autowired
    private WebApplicationContext contexto;

    @Autowired
    private FilterChainProxy springSecurityFilterChain;

    @Autowired
    private CheckoutService checkoutService;

    private MockMvc mockMvc;

    // Configurar las pruebas con los filtros reales de seguridad
    @BeforeEach
    void configurar() {

        reset(checkoutService);

        mockMvc = MockMvcBuilders
                .webAppContextSetup(contexto)
                .addFilters(springSecurityFilterChain)
                .build();
    }
    // Crear una sesión simulada según el rol del usuario
    private MockHttpSession crearSesion(String rol) {

        SecurityContext contextoSeguridad =
                SecurityContextHolder.createEmptyContext();

        contextoSeguridad.setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "usuarioPrueba",
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + rol))
                )
        );

        MockHttpSession sesion = new MockHttpSession();

        sesion.setAttribute(
                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                contextoSeguridad);

        return sesion;
    }

    // GET - Permitir el acceso al cliente autenticado
    @Test
    void obtenerMetodosPagoComoCliente_debeRetornar200() throws Exception {

        when(checkoutService.obtenerMetodosPago())
                .thenReturn(List.of());

        mockMvc.perform(get("/api/v2/metodos-pago")
                        .session(crearSesion("CLIENTE")))
                .andExpect(status().isOk());

        verify(checkoutService).obtenerMetodosPago();
    }

    // GET - Rechazar solicitudes sin autenticación
    @Test
    void obtenerMetodosPagoSinSesion_debeRetornar401() throws Exception {

        mockMvc.perform(get("/api/v2/metodos-pago"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(checkoutService);
    }

    // GET - Rechazar el acceso del administrador
    @Test
    void obtenerMetodosPagoComoAdmin_debeRetornar403() throws Exception {

        mockMvc.perform(get("/api/v2/metodos-pago")
                        .session(crearSesion("ADMIN")))
                .andExpect(status().isForbidden());

        verifyNoInteractions(checkoutService);
    }

    // GET - Rechazar el acceso del vendedor
    @Test
    void obtenerMetodosPagoComoVendedor_debeRetornar403() throws Exception {

        mockMvc.perform(get("/api/v2/metodos-pago")
                        .session(crearSesion("VENDEDOR")))
                .andExpect(status().isForbidden());

        verifyNoInteractions(checkoutService);
    }

    // GET - Permitir las consultas del checkout al cliente
    @ParameterizedTest
    @ValueSource(strings = {
            "/api/v2/metodos-envio",
            "/api/v2/regiones",
            "/api/v2/regiones/1/comunas",
            "/api/v2/direcciones"
    })
    void consultarCheckoutComoCliente_debeRetornar200(String ruta) throws Exception {

        mockMvc.perform(get(ruta)
                        .session(crearSesion("CLIENTE")))
                .andExpect(status().isOk());
    }
    // GET - Rechazar las consultas sin autenticación
    @ParameterizedTest
    @ValueSource(strings = {
            "/api/v2/metodos-envio",
            "/api/v2/regiones",
            "/api/v2/regiones/1/comunas",
            "/api/v2/direcciones"
    })
    void consultarCheckoutSinSesion_debeRetornar401(String ruta) throws Exception {

        mockMvc.perform(get(ruta))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(checkoutService);
    }

    // GET - Rechazar las consultas de administradores y vendedores
    @ParameterizedTest
    @ValueSource(strings = {
            "/api/v2/metodos-envio",
            "/api/v2/regiones",
            "/api/v2/regiones/1/comunas",
            "/api/v2/direcciones"
    })
    void consultarCheckoutSinPermisos_debeRetornar403(String ruta) throws Exception {

        mockMvc.perform(get(ruta)
                        .session(crearSesion("ADMIN")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get(ruta)
                        .session(crearSesion("VENDEDOR")))
                .andExpect(status().isForbidden());

        verifyNoInteractions(checkoutService);
    }

    // POST - Rechazar el registro de dirección sin token CSRF
    @Test
    void crearDireccionSinCsrf_debeRetornar403() throws Exception {

        String json = """
                {
                    "idComuna": 1,
                    "calle": "Avenida Central",
                    "numero": "123"
                }
                """;

        mockMvc.perform(post("/api/v2/direcciones")
                        .session(crearSesion("CLIENTE"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isForbidden());

        verifyNoInteractions(checkoutService);
    }

    // POST - Rechazar el registro de dirección con token CSRF inválido
    @Test
    void crearDireccionConCsrfInvalido_debeRetornar403() throws Exception {

        String json = """
                {
                    "idComuna": 1,
                    "calle": "Avenida Central",
                    "numero": "123"
                }
                """;

        mockMvc.perform(post("/api/v2/direcciones")
                        .session(crearSesion("CLIENTE"))
                        .header("X-XSRF-TOKEN", "token-invalido")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isForbidden());

        verifyNoInteractions(checkoutService);
    }

    // Preparar una solicitud POST con un token CSRF válido
    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder
            solicitudCrearDireccion() {

        CookieCsrfTokenRepository repositorio =
                CookieCsrfTokenRepository.withHttpOnlyFalse();

        MockHttpServletRequest solicitud = new MockHttpServletRequest();

        CsrfToken token = repositorio.generateToken(solicitud);

        XorCsrfTokenRequestAttributeHandler manejador =
                new XorCsrfTokenRequestAttributeHandler();

        manejador.handle(
                solicitud,
                new org.springframework.mock.web.MockHttpServletResponse(),
                () -> token);

        CsrfToken tokenProtegido =
                (CsrfToken) solicitud.getAttribute(CsrfToken.class.getName());

        return post("/api/v2/direcciones")
                .cookie(new Cookie("XSRF-TOKEN", token.getToken()))
                .header(token.getHeaderName(), tokenProtegido.getToken())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "idComuna": 1,
                            "calle": "Avenida Central",
                            "numero": "123"
                        }
                        """);
    }

    // POST - Permitir el registro al cliente con CSRF válido
    @Test
    void crearDireccionComoCliente_debeRetornar201() throws Exception {

        DireccionDTO direccion = new DireccionDTO();
        direccion.setIdDireccion(1L);

        when(checkoutService.crearDireccion(
                anyLong(), any(CrearDireccionDTO.class)))
                .thenReturn(direccion);

        mockMvc.perform(solicitudCrearDireccion()
                        .session(crearSesion("CLIENTE")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idDireccion").value(1));

        verify(checkoutService).crearDireccion(
                anyLong(), any(CrearDireccionDTO.class));
    }

    // POST - Rechazar el registro de administradores y vendedores
    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "VENDEDOR"})
    void crearDireccionSinPermisos_debeRetornar403(String rol) throws Exception {

        mockMvc.perform(solicitudCrearDireccion()
                        .session(crearSesion(rol)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(checkoutService);
    }

    // POST - Rechazar el registro sin autenticación
    @Test
    void crearDireccionSinSesion_debeRetornar401() throws Exception {

        mockMvc.perform(solicitudCrearDireccion())
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(checkoutService);
    }
}