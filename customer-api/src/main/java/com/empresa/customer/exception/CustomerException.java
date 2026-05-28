package com.empresa.customer.exception;

/**
 * Excepciones de dominio para el módulo de clientes.
 *
 * <p>Usar excepciones de dominio (en lugar de lanzar excepciones genéricas
 * o HTTP directamente desde el servicio) mejora la separación de capas:
 * el servicio no sabe nada de HTTP; el Resource Layer traduce las excepciones
 * a respuestas HTTP apropiadas.</p>
 */
public class CustomerException {

    /**
     * Excepción lanzada cuando se busca un cliente que no existe.
     * Mapeada a HTTP 404 Not Found.
     */
    public static class CustomerNotFoundException extends RuntimeException {
        private final String customerId;

        public CustomerNotFoundException(String customerId) {
            super(String.format("Cliente no encontrado con ID: %s", customerId));
            this.customerId = customerId;
        }

        public String getCustomerId() {
            return customerId;
        }
    }

    /**
     * Excepción lanzada cuando se intenta crear o actualizar un cliente
     * con un correo electrónico que ya existe en el sistema.
     * Mapeada a HTTP 409 Conflict.
     */
    public static class DuplicateEmailException extends RuntimeException {
        private final String email;

        public DuplicateEmailException(String email) {
            super(String.format("Ya existe un cliente con el correo: %s", email));
            this.email = email;
        }

        public String getEmail() {
            return email;
        }
    }

    /**
     * Excepción lanzada cuando el código de país no existe en restcountries.com
     * o la consulta al servicio externo falla.
     * Mapeada a HTTP 422 Unprocessable Entity.
     */
    public static class InvalidCountryCodeException extends RuntimeException {
        private final String countryCode;

        public InvalidCountryCodeException(String countryCode) {
            super(String.format("Código de país inválido o no encontrado: %s", countryCode));
            this.countryCode = countryCode;
        }

        public InvalidCountryCodeException(String countryCode, Throwable cause) {
            super(String.format("No se pudo obtener información del país: %s", countryCode), cause);
            this.countryCode = countryCode;
        }

        public String getCountryCode() {
            return countryCode;
        }
    }

    /**
     * Excepción lanzada cuando el body de un PATCH no contiene ningún campo actualizable.
     * Mapeada a HTTP 400 Bad Request.
     */
    public static class EmptyUpdateException extends RuntimeException {
        public EmptyUpdateException() {
            super("La solicitud de actualización debe contener al menos un campo modificable");
        }
    }
}
