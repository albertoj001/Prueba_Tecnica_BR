package com.empresa.customer.exception;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.jboss.logging.Logger;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Manejador global de excepciones que convierte las excepciones de dominio
 * en respuestas HTTP JSON con un formato consistente.
 *
 * <p>La anotación {@code @Provider} registra este mapper automáticamente
 * en el contenedor JAX-RS de Quarkus.</p>
 *
 * <p>Estructura de error response:</p>
 * <pre>
 * {
 *   "timestamp": "2024-01-15T10:30:00",
 *   "status": 404,
 *   "error": "Not Found",
 *   "message": "Cliente no encontrado con ID: ...",
 *   "path": "/api/v1/customers/..."
 * }
 * </pre>
 */
@Provider
public class GlobalExceptionMapper {

    private static final Logger LOG = Logger.getLogger(GlobalExceptionMapper.class);

    // ------------------------------------------------------------------
    // Mapper para CustomerNotFoundException -> 404 Not Found
    // ------------------------------------------------------------------
    @Provider
    public static class NotFoundMapper
            implements ExceptionMapper<CustomerException.CustomerNotFoundException> {

        @Override
        public Response toResponse(CustomerException.CustomerNotFoundException ex) {
            LOG.debugf("Cliente no encontrado: %s", ex.getCustomerId());
            return buildError(Response.Status.NOT_FOUND, ex.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Mapper para DuplicateEmailException -> 409 Conflict
    // ------------------------------------------------------------------
    @Provider
    public static class DuplicateEmailMapper
            implements ExceptionMapper<CustomerException.DuplicateEmailException> {

        @Override
        public Response toResponse(CustomerException.DuplicateEmailException ex) {
            LOG.infof("Intento de duplicar email: %s", ex.getEmail());
            return buildError(Response.Status.CONFLICT, ex.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Mapper para InvalidCountryCodeException -> 422 Unprocessable Entity
    // ------------------------------------------------------------------
    @Provider
    public static class InvalidCountryMapper
            implements ExceptionMapper<CustomerException.InvalidCountryCodeException> {

        @Override
        public Response toResponse(CustomerException.InvalidCountryCodeException ex) {
            LOG.warnf("Código de país inválido: %s - %s", ex.getCountryCode(), ex.getMessage());
            return buildError(422, ex.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Mapper para EmptyUpdateException -> 400 Bad Request
    // ------------------------------------------------------------------
    @Provider
    public static class EmptyUpdateMapper
            implements ExceptionMapper<CustomerException.EmptyUpdateException> {

        @Override
        public Response toResponse(CustomerException.EmptyUpdateException ex) {
            return buildError(Response.Status.BAD_REQUEST, ex.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Mapper para ConstraintViolationException -> 400 Bad Request
    // Cubre las validaciones @NotBlank, @Email, @Size, @Pattern de Bean Validation
    // ------------------------------------------------------------------
    @Provider
    public static class ConstraintViolationMapper
            implements ExceptionMapper<ConstraintViolationException> {

        @Override
        public Response toResponse(ConstraintViolationException ex) {
            // Construir mapa campo -> mensaje de error
            Map<String, String> violations = ex.getConstraintViolations()
                .stream()
                .collect(Collectors.toMap(
                    v -> extractFieldName(v),
                    ConstraintViolation::getMessage,
                    (v1, v2) -> v1  // En caso de campos duplicados, tomar el primero
                ));

            Map<String, Object> body = baseError(Response.Status.BAD_REQUEST, "Errores de validación");
            body.put("violations", violations);

            return Response.status(Response.Status.BAD_REQUEST)
                .entity(body)
                .type(MediaType.APPLICATION_JSON)
                .build();
        }

        /** Extrae solo el nombre del campo desde el path completo de la violación. */
        private String extractFieldName(ConstraintViolation<?> violation) {
            String path = violation.getPropertyPath().toString();
            // path suele ser "methodName.paramName.fieldName"
            int lastDot = path.lastIndexOf('.');
            return lastDot >= 0 ? path.substring(lastDot + 1) : path;
        }
    }

    // ------------------------------------------------------------------
    // Utilidades compartidas
    // ------------------------------------------------------------------

    static Response buildError(Response.Status status, String message) {
        return Response.status(status)
            .entity(baseError(status, message))
            .type(MediaType.APPLICATION_JSON)
            .build();
    }

    static Response buildError(int statusCode, String message) {
        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", statusCode);
        body.put("message", message);
        return Response.status(statusCode)
            .entity(body)
            .type(MediaType.APPLICATION_JSON)
            .build();
    }

    static Map<String, Object> baseError(Response.Status status, String message) {
        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", status.getStatusCode());
        body.put("error", status.getReasonPhrase());
        body.put("message", message);
        return body;
    }
}
