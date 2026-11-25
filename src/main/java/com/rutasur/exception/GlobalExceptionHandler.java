package com.rutasur.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiError> handleNotFound(ResourceNotFoundException ex) {
        return build(HttpStatus.NOT_FOUND, "Recurso no encontrado", ex.getMessage(), null);
    }

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ApiError> handleUnauthorized(UnauthorizedException ex) {
        return build(HttpStatus.UNAUTHORIZED, "No autenticado", ex.getMessage(), null);
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<ApiError> handleForbidden(ForbiddenException ex) {
        return build(HttpStatus.FORBIDDEN, "Acceso denegado", ex.getMessage(), null);
    }

    @ExceptionHandler({BusinessValidationException.class, IllegalArgumentException.class})
    public ResponseEntity<ApiError> handleBusinessValidation(RuntimeException ex) {
        return build(HttpStatus.BAD_REQUEST, "Solicitud inválida", ex.getMessage(), null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> details = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            details.put(error.getField(), error.getDefaultMessage());
        }
        return build(HttpStatus.BAD_REQUEST, "Error de validación", "Revisa los campos enviados", details);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiError> handleMissingParam(MissingServletRequestParameterException ex) {
        return build(HttpStatus.BAD_REQUEST, "Parámetro requerido faltante",
                "Falta el parámetro obligatorio: " + ex.getParameterName(), null);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return build(HttpStatus.BAD_REQUEST, "Tipo de parámetro inválido",
                "El valor para '" + ex.getName() + "' no tiene el formato esperado", null);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleDataIntegrity(DataIntegrityViolationException ex) {
        String raw = ex.getMostSpecificCause() != null ? ex.getMostSpecificCause().getMessage() : ex.getMessage();
        String message = "Violación de integridad en la base de datos";
        if (raw != null) {
            if (raw.contains("clientes_sensible_dni_key")) {
                message = "Ya existe un cliente registrado con ese DNI";
            } else if (raw.contains("clientes_sensible_email_key")) {
                message = "Ya existe un cliente registrado con ese email";
            } else if (raw.contains("fk_encomiendas_remitente")) {
                if (raw.contains("still referenced") || raw.contains("delete")) {
                    message = "No se puede eliminar el cliente porque tiene encomiendas asociadas";
                } else {
                    message = "El remitente seleccionado no existe";
                }
            }
        }
        return build(HttpStatus.CONFLICT, "Conflicto de integridad", message, null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleGeneric(Exception ex) {
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno del servidor",
                "Ocurrió un error inesperado procesando la solicitud", null);
    }

    private ResponseEntity<ApiError> build(HttpStatus status, String error, String message, Map<String, String> details) {
        ApiError body = new ApiError(LocalDateTime.now(), status.value(), error, message, details);
        return ResponseEntity.status(status).body(body);
    }
}
