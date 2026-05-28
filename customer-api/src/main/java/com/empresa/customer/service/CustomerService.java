package com.empresa.customer.service;

import com.empresa.customer.client.RestCountriesClient;
import com.empresa.customer.dto.CustomerDto;
import com.empresa.customer.entity.Customer;
import com.empresa.customer.exception.CustomerException;
import com.empresa.customer.mapper.CustomerMapper;
import com.empresa.customer.repository.CustomerRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.logging.Logger;

import java.util.List;

/**
 * Servicio de negocio para la gestión de clientes.
 *
 * <p>Esta capa orquesta la lógica de negocio: validaciones, consultas al
 * repositorio y llamadas al servicio externo de países. Es la única capa
 * que conoce las reglas del dominio.</p>
 *
 * <p>Principios aplicados:</p>
 * <ul>
 *   <li>Single Responsibility: solo lógica de negocio, sin código HTTP.</li>
 *   <li>Dependency Inversion: depende de abstracciones (interfaces/repositorio).</li>
 *   <li>{@code @Transactional} garantiza atomicidad en operaciones de escritura.</li>
 * </ul>
 */
@ApplicationScoped
public class CustomerService {

    private static final Logger LOG = Logger.getLogger(CustomerService.class);

    @Inject
    CustomerRepository customerRepository;

    @Inject
    CustomerMapper customerMapper;

    @Inject
    @RestClient
    RestCountriesClient restCountriesClient;

    // ================================================================
    // CREATE
    // ================================================================

    /**
     * Crea un nuevo cliente.
     *
     * <p>Flujo:</p>
     * <ol>
     *   <li>Verifica que el email no esté registrado (unicidad).</li>
     *   <li>Consulta restcountries.com para obtener el gentilicio del país.</li>
     *   <li>Persiste la entidad; {@code @PrePersist} asigna UUID y timestamps.</li>
     * </ol>
     *
     * @param request datos del cliente a crear
     * @return DTO con los datos del cliente creado (incluye ID y gentilicio)
     * @throws CustomerException.DuplicateEmailException si el email ya existe
     * @throws CustomerException.InvalidCountryCodeException si el código de país es inválido
     */
    @Transactional
    public CustomerDto.Response create(CustomerDto.CreateRequest request) {
        LOG.debugf("Creando cliente con email: %s", request.email);

        // 1. Verificar unicidad del email
        customerRepository.findByEmail(request.email).ifPresent(existing -> {
            throw new CustomerException.DuplicateEmailException(request.email);
        });

        // 2. Obtener gentilicio desde restcountries.com
        String demonym = fetchDemonym(request.countryCode);

        // 3. Mapear DTO a entidad y asignar gentilicio
        Customer customer = customerMapper.toEntity(request);
        customer.demonym = demonym;

        // 4. Persistir (PrePersist asigna UUID y timestamps)
        customerRepository.persist(customer);

        LOG.infof("Cliente creado con ID: %s", customer.id);
        return customerMapper.toResponse(customer);
    }

    // ================================================================
    // READ - Todos los clientes
    // ================================================================

    /**
     * Obtiene todos los clientes existentes.
     *
     * @return lista de DTOs de todos los clientes; vacía si no hay ninguno
     */
    public List<CustomerDto.Response> findAll() {
        LOG.debug("Listando todos los clientes");
        List<Customer> customers = customerRepository.listAll();
        return customerMapper.toResponseList(customers);
    }

    // ================================================================
    // READ - Por país
    // ================================================================

    /**
     * Obtiene todos los clientes de un país específico.
     *
     * @param countryCode código ISO 3166-1 del país (case-insensitive)
     * @return lista de clientes del país; vacía si no hay ninguno
     */
    public List<CustomerDto.Response> findByCountry(String countryCode) {
        LOG.debugf("Listando clientes del país: %s", countryCode);
        List<Customer> customers = customerRepository.findByCountryCode(countryCode);
        return customerMapper.toResponseList(customers);
    }

    // ================================================================
    // READ - Por ID
    // ================================================================

    /**
     * Obtiene un cliente específico por su ID.
     *
     * @param id identificador UUID del cliente
     * @return DTO con los datos del cliente
     * @throws CustomerException.CustomerNotFoundException si no existe
     */
    public CustomerDto.Response findById(String id) {
        LOG.debugf("Buscando cliente con ID: %s", id);
        Customer customer = customerRepository.findByIdOptional(id)
            .orElseThrow(() -> new CustomerException.CustomerNotFoundException(id));
        return customerMapper.toResponse(customer);
    }

    // ================================================================
    // UPDATE (PATCH - solo campos permitidos)
    // ================================================================

    /**
     * Actualiza campos permitidos de un cliente existente.
     *
     * <p>Solo se pueden modificar: email, dirección, teléfono y país.
     * Los campos nulos en el request se ignoran (semántica PATCH).</p>
     *
     * <p>Si se cambia el país, se consulta el nuevo gentilicio a restcountries.com.</p>
     *
     * @param id      ID del cliente a actualizar
     * @param request campos a modificar (nulos = sin cambio)
     * @return DTO con los datos actualizados
     * @throws CustomerException.CustomerNotFoundException si el cliente no existe
     * @throws CustomerException.DuplicateEmailException   si el nuevo email ya pertenece a otro cliente
     * @throws CustomerException.EmptyUpdateException      si todos los campos del request son nulos
     * @throws CustomerException.InvalidCountryCodeException si el nuevo código de país es inválido
     */
    @Transactional
    public CustomerDto.Response update(String id, CustomerDto.UpdateRequest request) {
        LOG.debugf("Actualizando cliente con ID: %s", id);

        // 1. Verificar que hay al menos un campo para actualizar
        if (request.email == null && request.address == null
                && request.phone == null && request.countryCode == null) {
            throw new CustomerException.EmptyUpdateException();
        }

        // 2. Obtener cliente existente
        Customer customer = customerRepository.findByIdOptional(id)
            .orElseThrow(() -> new CustomerException.CustomerNotFoundException(id));

        // 3. Verificar unicidad del email (si se está cambiando)
        if (request.email != null && !request.email.equalsIgnoreCase(customer.email)) {
            if (customerRepository.existsByEmailAndIdNot(request.email, id)) {
                throw new CustomerException.DuplicateEmailException(request.email);
            }
        }

        // 4. Si se cambia el país, obtener el nuevo gentilicio
        if (request.countryCode != null
                && !request.countryCode.equalsIgnoreCase(customer.countryCode)) {
            String newDemonym = fetchDemonym(request.countryCode);
            customer.demonym = newDemonym;
        }

        // 5. Aplicar cambios con MapStruct (ignora nulos automáticamente)
        customerMapper.updateEntity(request, customer);

        // 6. Persist: Hibernate detecta los cambios (dirty checking) y hace UPDATE
        customerRepository.persist(customer);

        LOG.infof("Cliente actualizado con ID: %s", id);
        return customerMapper.toResponse(customer);
    }

    // ================================================================
    // DELETE
    // ================================================================

    /**
     * Elimina un cliente por su ID.
     *
     * @param id ID del cliente a eliminar
     * @throws CustomerException.CustomerNotFoundException si no existe
     */
    @Transactional
    public void delete(String id) {
        LOG.debugf("Eliminando cliente con ID: %s", id);

        Customer customer = customerRepository.findByIdOptional(id)
            .orElseThrow(() -> new CustomerException.CustomerNotFoundException(id));

        customerRepository.delete(customer);
        LOG.infof("Cliente eliminado con ID: %s", id);
    }

    // ================================================================
    // Métodos privados auxiliares
    // ================================================================

    /**
     * Consulta el gentilicio de un país usando restcountries.com.
     *
     * <p>Se solicita solo el campo "demonyms" para minimizar el payload.
     * En caso de que la API no devuelva el gentilicio (raro pero posible),
     * se devuelve el código de país como fallback.</p>
     *
     * @param countryCode código ISO 3166-1 alfa-2 o alfa-3
     * @return gentilicio en inglés, o el código de país si no está disponible
     * @throws CustomerException.InvalidCountryCodeException si el país no existe
     */
    private String fetchDemonym(String countryCode) {
        try {
            List<RestCountriesClient.CountryInfo> countries =
                restCountriesClient.getCountryByCode(countryCode.toUpperCase(), "demonyms,cca2");

            if (countries == null || countries.isEmpty()) {
                throw new CustomerException.InvalidCountryCodeException(countryCode);
            }

            RestCountriesClient.CountryInfo country = countries.get(0);

            // Intentar obtener la forma masculina del gentilicio en inglés
            if (country.demonyms != null && country.demonyms.eng != null) {
                String demonym = country.demonyms.eng.m;
                if (demonym != null && !demonym.isBlank()) {
                    return demonym;
                }
                // Fallback a forma femenina si masculina no está disponible
                demonym = country.demonyms.eng.f;
                if (demonym != null && !demonym.isBlank()) {
                    return demonym;
                }
            }

            // Fallback: retornar el código de país si no hay gentilicio
            LOG.warnf("No se encontró gentilicio para el país: %s", countryCode);
            return countryCode.toUpperCase();

        } catch (CustomerException.InvalidCountryCodeException e) {
            throw e;
        } catch (Exception e) {
            LOG.warnf("No se pudo obtener gentilicio para: %s", countryCode);
            return countryCode.toUpperCase(); // fallback en vez de lanzar excepción
        }
    }
}
