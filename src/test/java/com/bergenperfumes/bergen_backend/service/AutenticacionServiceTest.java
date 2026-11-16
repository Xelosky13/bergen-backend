
package com.bergenperfumes.bergen_backend.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.crypto.password.PasswordEncoder;

import com.bergenperfumes.bergen_backend.dto.RegistroUsuarioDTO;
import com.bergenperfumes.bergen_backend.dto.UsuarioDTO;
import com.bergenperfumes.bergen_backend.exception.RecursoDuplicadoException;
import com.bergenperfumes.bergen_backend.model.Rol;
import com.bergenperfumes.bergen_backend.model.Usuario;
import com.bergenperfumes.bergen_backend.repository.RolRepository;
import com.bergenperfumes.bergen_backend.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class AutenticacionServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private RolRepository rolRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AutenticacionService autenticacionService;

    private RegistroUsuarioDTO datosRegistro;
    private Rol rolCliente;

    @BeforeEach
    void configurar() {

        datosRegistro = new RegistroUsuarioDTO();
        datosRegistro.setRut("12345678-5");
        datosRegistro.setNombre("Juan");
        datosRegistro.setApellidos("Pérez");
        datosRegistro.setCorreo("juan@correo.cl");
        datosRegistro.setContrasena("ClaveSegura123");

        rolCliente = new Rol();
        rolCliente.setIdRol(2L);
        rolCliente.setNombre("CLIENTE");
    }

    @Test
    void registrarUsuarioCorrectamente() {

        when(rolRepository.findByNombre("CLIENTE"))
                .thenReturn(Optional.of(rolCliente));

        when(passwordEncoder.encode("ClaveSegura123"))
                .thenReturn("hash-de-prueba");

        when(usuarioRepository.saveAndFlush(any(Usuario.class)))
                .thenAnswer(invocacion -> {
                    Usuario usuario = invocacion.getArgument(0);
                    usuario.setIdUsuario(1L);
                    return usuario;
                });

        UsuarioDTO resultado =
                autenticacionService.registrarUsuario(datosRegistro);

        assertEquals(1L, resultado.getIdUsuario());
        assertEquals("Juan", resultado.getNombre());
        assertEquals("juan@correo.cl", resultado.getCorreo());
        assertEquals("CLIENTE", resultado.getRol());

        verify(usuarioRepository).saveAndFlush(any(Usuario.class));
    }

    @Test
    void correoDuplicadoLanzaExcepcion() {

        when(usuarioRepository.existsByCorreo("juan@correo.cl"))
                .thenReturn(true);

        assertThrows(
                RecursoDuplicadoException.class,
                () -> autenticacionService.registrarUsuario(datosRegistro)
        );

        verify(usuarioRepository, never())
                .saveAndFlush(any(Usuario.class));
    }

    @Test
    void rutDuplicadoLanzaExcepcion() {

        when(usuarioRepository.existsByRut("12345678-5"))
                .thenReturn(true);

        assertThrows(
                RecursoDuplicadoException.class,
                () -> autenticacionService.registrarUsuario(datosRegistro)
        );

        verify(usuarioRepository, never())
                .saveAndFlush(any(Usuario.class));
    }

    @Test
    void asignaSiempreRolCliente() {

        when(rolRepository.findByNombre("CLIENTE"))
                .thenReturn(Optional.of(rolCliente));

        when(passwordEncoder.encode(anyString()))
                .thenReturn("hash-de-prueba");

        when(usuarioRepository.saveAndFlush(any(Usuario.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));

        autenticacionService.registrarUsuario(datosRegistro);

        verify(usuarioRepository).saveAndFlush(argThat(usuario ->
                usuario.getRol() != null
                        && "CLIENTE".equals(usuario.getRol().getNombre())
        ));
    }

    @Test
    void contrasenaSeAlmacenaComoHash() {

        when(rolRepository.findByNombre("CLIENTE"))
                .thenReturn(Optional.of(rolCliente));

        when(passwordEncoder.encode("ClaveSegura123"))
                .thenReturn("hash-de-prueba");

        when(usuarioRepository.saveAndFlush(any(Usuario.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));

        autenticacionService.registrarUsuario(datosRegistro);

        verify(passwordEncoder).encode("ClaveSegura123");

        verify(usuarioRepository).saveAndFlush(argThat(usuario ->
                "hash-de-prueba".equals(usuario.getContrasenaHash())
                        && !"ClaveSegura123".equals(
                                usuario.getContrasenaHash()
                        )
        ));
    }

    @Test
    void correoSeNormalizaAntesDeGuardar() {

        datosRegistro.setCorreo("  JUAN@CORREO.CL  ");

        when(rolRepository.findByNombre("CLIENTE"))
                .thenReturn(Optional.of(rolCliente));

        when(passwordEncoder.encode(anyString()))
                .thenReturn("hash-de-prueba");

        when(usuarioRepository.saveAndFlush(any(Usuario.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));

        autenticacionService.registrarUsuario(datosRegistro);

        verify(usuarioRepository).saveAndFlush(argThat(usuario ->
                "juan@correo.cl".equals(usuario.getCorreo())
        ));
    }

    @Test
    void contrasenaDebilLanzaExcepcion() {

        datosRegistro.setContrasena("12345678");

        assertThrows(
                IllegalArgumentException.class,
                () -> autenticacionService.registrarUsuario(datosRegistro)
        );

        verify(usuarioRepository, never())
                .saveAndFlush(any(Usuario.class));
    }

    @Test
    void rolClienteInexistenteLanzaExcepcion() {

        when(rolRepository.findByNombre("CLIENTE"))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalStateException.class,
                () -> autenticacionService.registrarUsuario(datosRegistro)
        );

        verify(usuarioRepository, never())
                .saveAndFlush(any(Usuario.class));
    }
}
