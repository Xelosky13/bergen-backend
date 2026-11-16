
package com.bergenperfumes.bergen_backend.exception;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

import jakarta.servlet.http.HttpServletRequest;

import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // Error 400: datos incorrectos
        @ExceptionHandler(IllegalArgumentException.class)
                public ResponseEntity<ErrorResponse> manejarArgumentoInvalido(
                IllegalArgumentException ex,
                HttpServletRequest request) {

        log.warn("Solicitud inválida: {}", ex.getMessage());

        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                ex.getMessage(),
                request.getRequestURI()
        );
    }

    // Error 400: validaciones de Jakarta Validation
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> manejarValidaciones(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {

        String mensaje = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> error.getDefaultMessage())
                .filter(m -> m != null && !m.isBlank())
                .distinct()
                .sorted()
                .collect(Collectors.joining("; "));

        if (mensaje.isBlank()) {
            mensaje = "Los datos enviados no son válidos";
        }

        log.warn("Error de validación: {}", mensaje);

        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                mensaje,
                request.getRequestURI()
        );
    }

    // Error 401: credenciales incorrectas
    @ExceptionHandler(CredencialInvalidaException.class)
    public ResponseEntity<ErrorResponse> manejarCredencialesInvalidas(
            CredencialInvalidaException ex,
            HttpServletRequest request) {

        log.warn("Intento de inicio de sesión fallido");

        return construirRespuesta(
                HttpStatus.UNAUTHORIZED,
                "Correo o contraseña incorrectos",
                request.getRequestURI()
        );
    }

    // Error 404: recurso no encontrado
    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ErrorResponse> manejarRecursoNoEncontrado(
            NotFoundException ex,
            HttpServletRequest request) {

        log.warn("Recurso no encontrado: {}", ex.getMessage());

        return construirRespuesta(
                HttpStatus.NOT_FOUND,
                ex.getMessage(),
                request.getRequestURI()
        );
    }

    // Error 409: recurso duplicado
    @ExceptionHandler(RecursoDuplicadoException.class)
    public ResponseEntity<ErrorResponse> manejarRecursoDuplicado(
            RecursoDuplicadoException ex,
            HttpServletRequest request) {

        log.warn("Recurso duplicado: {}", ex.getMessage());

        return construirRespuesta(
                HttpStatus.CONFLICT,
                ex.getMessage(),
                request.getRequestURI()
        );
    }

    // Error 500: error inesperado
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> manejarErrorGeneral(
            Exception ex,
            HttpServletRequest request) {

        log.error(
                "Error inesperado en {}",
                request.getRequestURI(),
                ex
        );

        return construirRespuesta(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocurrió un error interno en el servidor",
                request.getRequestURI()
        );
    }

    // Construcción centralizada de respuestas de error
    private ResponseEntity<ErrorResponse> construirRespuesta(
            HttpStatus status,
            String mensaje,
            String ruta) {

        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                status.value(),
                status.getReasonPhrase(),
                mensaje,
                ruta
        );

        return ResponseEntity
                .status(status)
                .body(error);
    }
}
