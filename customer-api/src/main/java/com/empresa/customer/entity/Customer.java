package com.empresa.customer.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entidad JPA que representa un Cliente en la base de datos.
 *
 * <p>Utiliza Panache (patrón Active Record vía PanacheEntityBase) para
 * simplificar las operaciones de persistencia.</p>
 *
 * <p>La clave primaria es un UUID generado automáticamente, lo que evita
 * colisiones en entornos distribuidos y no expone secuencias internas.</p>
 */
@SuppressWarnings("ALL")
@Entity
@Table(
    name = "customers",
    indexes = {
        @Index(name = "idx_customer_email", columnList = "email", unique = true),
        @Index(name = "idx_customer_country", columnList = "country_code")
    }
)
public class Customer extends PanacheEntityBase {

    /**
     * Identificador único del cliente (UUID v4).
     * Generado automáticamente al persistir por primera vez.
     */
    @Id
    @Column(name = "id", updatable = false, nullable = false, length = 36)
    public String id;

    /** Primer nombre del cliente. Requerido. */
    @NotBlank(message = "El primer nombre es requerido")
    @Size(min = 1, max = 100, message = "El primer nombre debe tener entre 1 y 100 caracteres")
    @Column(name = "first_name", nullable = false, length = 100)
    public String firstName;

    /** Segundo nombre del cliente. Opcional. */
    @Size(max = 100, message = "El segundo nombre no puede superar 100 caracteres")
    @Column(name = "middle_name", length = 100)
    public String middleName;

    /** Primer apellido del cliente. Requerido. */
    @NotBlank(message = "El primer apellido es requerido")
    @Size(min = 1, max = 100, message = "El primer apellido debe tener entre 1 y 100 caracteres")
    @Column(name = "last_name", nullable = false, length = 100)
    public String lastName;

    /** Segundo apellido del cliente. Opcional. */
    @Size(max = 100, message = "El segundo apellido no puede superar 100 caracteres")
    @Column(name = "second_last_name", length = 100)
    public String secondLastName;

    /**
     * Correo electrónico del cliente. Requerido y único en el sistema.
     * Se aplica restricción UNIQUE a nivel de base de datos.
     */
    @NotBlank(message = "El correo electrónico es requerido")
    @Email(message = "El correo electrónico no tiene un formato válido")
    @Column(name = "email", nullable = false, unique = true, length = 255)
    public String email;

    /** Dirección postal del cliente. Requerida. */
    @NotBlank(message = "La dirección es requerida")
    @Size(max = 500, message = "La dirección no puede superar 500 caracteres")
    @Column(name = "address", nullable = false, length = 500)
    public String address;

    /**
     * Número de teléfono del cliente. Requerido.
     * Se valida con regex para aceptar formatos internacionales (e.g. +1-555-0100).
     */
    @NotBlank(message = "El teléfono es requerido")
    @Pattern(
        regexp = "^\\+?[1-9]\\d{1,14}$",
        message = "El teléfono debe ser un número válido (formato E.164, ej: +18091234567)"
    )
    @Column(name = "phone", nullable = false, length = 20)
    public String phone;

    /**
     * Código ISO 3166-1 alfa-2 del país del cliente (ej: DO, US, CO).
     * Requerido. Se usa para consultar el gentilicio desde restcountries.com.
     */
    @NotBlank(message = "El código de país es requerido")
    @Size(min = 2, max = 3, message = "El código de país debe ser ISO 3166-1 alfa-2 (2 letras) o alfa-3 (3 letras)")
    @Column(name = "country_code", nullable = false, length = 3)
    public String countryCode;

    /**
     * Gentilicio del país del cliente (ej: "Dominican", "American").
     * Se obtiene consultando restcountries.com en el momento de la creación/actualización.
     * Se almacena en BD para evitar llamadas externas en cada consulta (cache).
     */
    @Column(name = "demonym", length = 100)
    public String demonym;

    /** Timestamp de creación, asignado automáticamente antes del primer INSERT. */
    @Column(name = "created_at", nullable = false, updatable = false)
    public LocalDateTime createdAt;

    /** Timestamp de última actualización, asignado automáticamente en cada UPDATE. */
    @Column(name = "updated_at", nullable = false)
    public LocalDateTime updatedAt;

    /**
     * Callback JPA ejecutado antes del primer INSERT.
     * Genera el UUID y establece los timestamps.
     */
    @PrePersist
    public void prePersist() {
        this.id = UUID.randomUUID().toString();
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Callback JPA ejecutado antes de cada UPDATE.
     * Actualiza el timestamp de modificación.
     */
    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
