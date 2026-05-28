package com.empresa.customer.repository;

import com.empresa.customer.entity.Customer;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio de acceso a datos para la entidad {@link Customer}.
 *
 * <p>Extiende {@link PanacheRepositoryBase} usando {@code String} como tipo
 * de la clave primaria (UUID). Panache provee automáticamente los métodos
 * básicos: {@code findById}, {@code listAll}, {@code persist}, {@code delete}, etc.</p>
 *
 * <p>Este repositorio agrega las consultas específicas del dominio que no
 * están cubiertas por Panache de forma genérica.</p>
 */
@ApplicationScoped
public class CustomerRepository implements PanacheRepositoryBase<Customer, String> {

    /**
     * Busca clientes por código de país (ISO 3166).
     *
     * <p>Utiliza HQL (Hibernate Query Language) con named parameter para
     * evitar inyección SQL y permitir optimización de queries.</p>
     *
     * @param countryCode código ISO 3166-1 alfa-2 o alfa-3 (ej: "DO", "US")
     * @return lista de clientes del país indicado; vacía si ninguno coincide
     */
    public List<Customer> findByCountryCode(String countryCode) {
        return list("countryCode", countryCode.toUpperCase());
    }

    /**
     * Busca un cliente por su correo electrónico.
     *
     * <p>Se usa para validar unicidad del correo antes de crear o actualizar
     * un cliente.</p>
     *
     * @param email dirección de correo a buscar (case-insensitive via LOWER)
     * @return {@link Optional} con el cliente si existe, vacío en caso contrario
     */
    public Optional<Customer> findByEmail(String email) {
        return find("LOWER(email) = LOWER(?1)", email).firstResultOptional();
    }

    /**
     * Verifica si existe un cliente con el email dado, excluyendo un ID.
     *
     * <p>Se utiliza durante la actualización para detectar colisiones de email
     * sin marcarse a sí mismo como duplicado.</p>
     *
     * @param email correo a verificar
     * @param excludeId ID del cliente a excluir de la búsqueda
     * @return {@code true} si existe otro cliente con ese email
     */
    public boolean existsByEmailAndIdNot(String email, String excludeId) {
        return count("LOWER(email) = LOWER(?1) AND id != ?2", email, excludeId) > 0;
    }
}
