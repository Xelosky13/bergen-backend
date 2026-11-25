
package com.bergenperfumes.bergen_backend.controller;

import com.bergenperfumes.bergen_backend.dto.LoginDTO;
import com.bergenperfumes.bergen_backend.dto.RegistroUsuarioDTO;
import com.bergenperfumes.bergen_backend.dto.UsuarioDTO;
import com.bergenperfumes.bergen_backend.security.UsuarioAutenticado;
import com.bergenperfumes.bergen_backend.service.AutenticacionService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v2/autenticacion")
@RequiredArgsConstructor
public class AutenticacionController {

    private final AutenticacionService autenticacionService;

    // Registrar un nuevo cliente
    @PostMapping("/registro")
    public ResponseEntity<UsuarioDTO> registrar(
            @Valid @RequestBody RegistroUsuarioDTO dto
    ) {

        UsuarioDTO usuario = autenticacionService.registrarUsuario(dto);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(usuario);
    }

    // Iniciar sesión
    @PostMapping("/login")
    public ResponseEntity<UsuarioDTO> login(
            @Valid @RequestBody LoginDTO dto,
            HttpServletRequest request,
            HttpServletResponse response
    ) {

        UsuarioDTO usuario = autenticacionService.iniciarSesion(dto);

        UsuarioAutenticado principal = new UsuarioAutenticado(
                usuario.getIdUsuario(),
                usuario.getCorreo(),
                usuario.getRol()
        );

        Authentication autenticacion =
                new UsernamePasswordAuthenticationToken(
                        principal,
                        null,
                        List.of(
                                new SimpleGrantedAuthority(
                                        "ROLE_" + usuario.getRol()
                                )
                        )
                );

        // Evitar reutilizar una sesión anterior
        HttpSession sesionAnterior = request.getSession(false);

        if (sesionAnterior != null) {
            sesionAnterior.invalidate();
        }

        SecurityContext contexto =
                SecurityContextHolder.createEmptyContext();

        contexto.setAuthentication(autenticacion);

        SecurityContextHolder.setContext(contexto);

        // Guardar explícitamente la autenticación
        new HttpSessionSecurityContextRepository()
                .saveContext(contexto, request, response);

        return ResponseEntity.ok(usuario);
    }

    // Consultar usuario autenticado
    @GetMapping("/sesion")
    public ResponseEntity<UsuarioAutenticado> obtenerSesion(
            Authentication autenticacion
    ) {

        if (autenticacion == null
                || !(autenticacion.getPrincipal()
                        instanceof UsuarioAutenticado usuario)) {

            return ResponseEntity.status(
                    HttpStatus.UNAUTHORIZED
            ).build();
        }

        return ResponseEntity.ok(usuario);
    }

    // Obtener token CSRF
    @GetMapping("/csrf")
    public CsrfToken obtenerCsrf(CsrfToken token) {
        return token;
    }

    // Cerrar sesión
    @PostMapping("/logout")
    public ResponseEntity<Void> cerrarSesion(
            HttpServletRequest request
    ) {

        HttpSession sesion = request.getSession(false);

        if (sesion != null) {
            sesion.invalidate();
        }

        SecurityContextHolder.clearContext();

        return ResponseEntity.noContent().build();
    }
}
