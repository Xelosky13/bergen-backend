
package com.bergenperfumes.bergen_backend.service;

import java.util.Locale;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bergenperfumes.bergen_backend.dto.RegistroUsuarioDTO;
import com.bergenperfumes.bergen_backend.dto.UsuarioDTO;
import com.bergenperfumes.bergen_backend.model.Rol;
import com.bergenperfumes.bergen_backend.model.Usuario;
import com.bergenperfumes.bergen_backend.repository.RolRepository;
import com.bergenperfumes.bergen_backend.repository.UsuarioRepository;
import com.bergenperfumes.bergen_backend.dto.LoginDTO;
import com.bergenperfumes.bergen_backend.exception.CredencialInvalidaException;
import com.bergenperfumes.bergen_backend.exception.RecursoDuplicadoException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class AutenticacionService {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;

    // Registrar un nuevo cliente
    @Transactional
    public UsuarioDTO registrarUsuario(RegistroUsuarioDTO dto) {

        if (dto == null) {
            throw new IllegalArgumentException(
                    "Los datos del usuario son obligatorios"
            );
        }

        String rut = dto.getRut() == null
                ? ""
                : dto.getRut().trim().toUpperCase(Locale.ROOT);

        String nombre = dto.getNombre() == null
                ? ""
                : dto.getNombre().trim();

        String apellidos = dto.getApellidos() == null
                ? ""
                : dto.getApellidos().trim();

        String correo = dto.getCorreo() == null
                ? ""
                : dto.getCorreo().trim().toLowerCase(Locale.ROOT);

        String contrasena = dto.getContrasena();

        validarDatos(rut, nombre, apellidos, correo, contrasena);

        if (usuarioRepository.existsByRut(rut)) {
            throw new RecursoDuplicadoException(
            "El RUT ya está registrado"
    );
}

        if (usuarioRepository.existsByCorreo(correo)) {
            throw new RecursoDuplicadoException(
                    "El correo ya está registrado"
            );
        }

        Rol rolCliente = rolRepository
                .findByNombre("CLIENTE")
                .orElseThrow(() ->
                        new IllegalStateException(
                                "El rol CLIENTE no está configurado"
                        )
                );

        Usuario usuario = new Usuario();

        usuario.setRut(rut);
        usuario.setNombre(nombre);
        usuario.setApellidos(apellidos);
        usuario.setCorreo(correo);
        usuario.setContrasenaHash(
                passwordEncoder.encode(contrasena)
        );
        usuario.setRol(rolCliente);
        usuario.setActivo(true);

        try {
            Usuario guardado = usuarioRepository.saveAndFlush(usuario);

            log.info("Usuario registrado con ID: {}",
                    guardado.getIdUsuario());

            return convertirADTO(guardado);

        } catch (DataIntegrityViolationException ex) {
            throw new RecursoDuplicadoException(
                    "El RUT o correo ya está registrado", ex
            );
        }
    }

    // Validaciones de negocio
    private void validarDatos(
            String rut,
            String nombre,
            String apellidos,
            String correo,
            String contrasena
    ) {

        if (rut.isBlank() || rut.length() > 12) {
            throw new IllegalArgumentException(
                    "El RUT no es válido"
            );
        }

        if (nombre.length() < 2 || nombre.length() > 100) {
            throw new IllegalArgumentException(
                    "El nombre debe tener entre 2 y 100 caracteres"
            );
        }

        if (apellidos.length() < 2 || apellidos.length() > 150) {
            throw new IllegalArgumentException(
                    "Los apellidos deben tener entre 2 y 150 caracteres"
            );
        }

        if (correo.isBlank()
                || correo.length() > 150
                || !correo.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new IllegalArgumentException(
                    "El correo no es válido"
            );
        }

        if (contrasena == null
                || contrasena.length() < 8
                || !contrasena.matches("(?s).*[A-Z].*")
                || !contrasena.matches("(?s).*[a-z].*")) {
            throw new IllegalArgumentException(
                    "La contraseña debe tener al menos 8 caracteres, "
                            + "una mayúscula y una minúscula"
            );
        }
    }

    // Convertir usuario a DTO
    private UsuarioDTO convertirADTO(Usuario usuario) {

        return new UsuarioDTO(
                usuario.getIdUsuario(),
                usuario.getRut(),
                usuario.getNombre(),
                usuario.getApellidos(),
                usuario.getCorreo(),
                usuario.getRol().getNombre()
        );
    }


    // Verificar credenciales de inicio de sesión
    @Transactional(readOnly = true)
    public UsuarioDTO iniciarSesion(LoginDTO dto) {

        if (dto == null
                || dto.getCorreo() == null
                || dto.getContrasena() == null) {

            throw new IllegalArgumentException(
                    "Correo y contraseña son obligatorios"
            );
        }

        String correo = dto.getCorreo()
                .trim()
                .toLowerCase(Locale.ROOT);

        Usuario usuario = usuarioRepository
                .findByCorreo(correo)
                .orElseThrow(() ->
                        new CredencialInvalidaException(
                                "Correo o contraseña incorrectos"
                        )
                );

        if (!Boolean.TRUE.equals(usuario.getActivo())
                || !passwordEncoder.matches(
                        dto.getContrasena(),
                        usuario.getContrasenaHash()
                )) {

            throw new CredencialInvalidaException(
                    "Correo o contraseña incorrectos"
            );
        }

        log.info("Credenciales verificadas para el usuario: {}",
                usuario.getIdUsuario());

        return convertirADTO(usuario);
    }

}
