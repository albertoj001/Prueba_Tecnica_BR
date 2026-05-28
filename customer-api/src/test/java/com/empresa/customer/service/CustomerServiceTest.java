package com.empresa.customer.service;

import com.empresa.customer.client.RestCountriesClient;
import com.empresa.customer.dto.CustomerDto;
import com.empresa.customer.entity.Customer;
import com.empresa.customer.exception.CustomerException;
import com.empresa.customer.mapper.CustomerMapper;
import com.empresa.customer.repository.CustomerRepository;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Pruebas unitarias del {@link CustomerService}.
 *
 * <p>Usan {@code @QuarkusTest} para levantar el contexto CDI de Quarkus,
 * y {@code @InjectMock} para reemplazar los beans reales por mocks de Mockito.
 * Esto permite probar la lógica del servicio de forma aislada, sin base de datos
 * ni llamadas HTTP reales.</p>
 *
 * <p>Las pruebas siguen el patrón AAA (Arrange - Act - Assert) y están
 * organizadas en clases anidadas por operación para mejor legibilidad.</p>
 */
@QuarkusTest
@DisplayName("CustomerService - Pruebas Unitarias")
class CustomerServiceTest {

    @Inject
    CustomerService customerService;

    @InjectMock
    CustomerRepository customerRepository;

    @InjectMock
    CustomerMapper customerMapper;

    @InjectMock
    @io.quarkus.test.junit.mockito.InjectSpy
    RestCountriesClient restCountriesClient;

    // ---------------------------------------------------------------
    // Fixtures reutilizables
    // ---------------------------------------------------------------

    private CustomerDto.CreateRequest buildCreateRequest() {
        CustomerDto.CreateRequest req = new CustomerDto.CreateRequest();
        req.firstName  = "Juan";
        req.lastName   = "Pérez";
        req.email      = "juan.perez@example.com";
        req.address    = "Calle Primera #10";
        req.phone      = "+18091234567";
        req.countryCode = "DO";
        return req;
    }

    private Customer buildCustomer(String id) {
        Customer c = new Customer();
        c.id           = id;
        c.firstName    = "Juan";
        c.lastName     = "Pérez";
        c.email        = "juan.perez@example.com";
        c.address      = "Calle Primera #10";
        c.phone        = "+18091234567";
        c.countryCode  = "DO";
        c.demonym      = "Dominican";
        c.createdAt    = LocalDateTime.now();
        c.updatedAt    = LocalDateTime.now();
        return c;
    }

    private CustomerDto.Response buildResponse(String id) {
        CustomerDto.Response r = new CustomerDto.Response();
        r.id           = id;
        r.firstName    = "Juan";
        r.lastName     = "Pérez";
        r.email        = "juan.perez@example.com";
        r.address      = "Calle Primera #10";
        r.phone        = "+18091234567";
        r.countryCode  = "DO";
        r.demonym      = "Dominican";
        r.createdAt    = LocalDateTime.now();
        r.updatedAt    = LocalDateTime.now();
        return r;
    }

    private RestCountriesClient.CountryInfo buildCountryInfo(String demonymValue) {
        RestCountriesClient.CountryInfo info    = new RestCountriesClient.CountryInfo();
        info.demonyms                           = new RestCountriesClient.CountryInfo.Demonyms();
        info.demonyms.eng                       = new RestCountriesClient.CountryInfo.Demonyms.DemonymGender();
        info.demonyms.eng.m                     = demonymValue;
        return info;
    }

    // ================================================================
    // CREATE
    // ================================================================

    @Nested
    @DisplayName("create()")
    class CreateTests {

        @Test
        @DisplayName("Debe crear cliente exitosamente cuando los datos son válidos")
        void shouldCreateCustomerSuccessfully() {
            // Arrange
            CustomerDto.CreateRequest req = buildCreateRequest();
            Customer entity    = buildCustomer("uuid-001");
            CustomerDto.Response expected = buildResponse("uuid-001");

            when(customerRepository.findByEmail(req.email)).thenReturn(Optional.empty());
            when(restCountriesClient.getCountryByCode(anyString(), anyString()))
                .thenReturn(List.of(buildCountryInfo("Dominican")));
            when(customerMapper.toEntity(req)).thenReturn(entity);
            when(customerMapper.toResponse(entity)).thenReturn(expected);
            doNothing().when(customerRepository).persist(any(Customer.class));

            // Act
            CustomerDto.Response result = customerService.create(req);

            // Assert
            assertNotNull(result);
            assertEquals("uuid-001", result.id);
            assertEquals("Dominican", result.demonym);
            verify(customerRepository).persist(any(Customer.class));
        }

        @Test
        @DisplayName("Debe lanzar DuplicateEmailException cuando el email ya existe")
        void shouldThrowWhenEmailAlreadyExists() {
            // Arrange
            CustomerDto.CreateRequest req = buildCreateRequest();
            Customer existing = buildCustomer("existing-id");

            when(customerRepository.findByEmail(req.email)).thenReturn(Optional.of(existing));

            // Act & Assert
            CustomerException.DuplicateEmailException ex = assertThrows(
                CustomerException.DuplicateEmailException.class,
                () -> customerService.create(req)
            );

            assertTrue(ex.getMessage().contains(req.email));
            verify(customerRepository, never()).persist(any());
        }

        @Test
        @DisplayName("Debe lanzar InvalidCountryCodeException cuando el país no existe")
        void shouldThrowWhenCountryCodeIsInvalid() {
            // Arrange
            CustomerDto.CreateRequest req = buildCreateRequest();
            req.countryCode = "ZZZ"; // código inexistente

            when(customerRepository.findByEmail(req.email)).thenReturn(Optional.empty());
            when(restCountriesClient.getCountryByCode(anyString(), anyString()))
                .thenReturn(Collections.emptyList());

            // Act & Assert
            assertThrows(
                CustomerException.InvalidCountryCodeException.class,
                () -> customerService.create(req)
            );

            verify(customerRepository, never()).persist(any());
        }
    }

    // ================================================================
    // READ - findAll
    // ================================================================

    @Nested
    @DisplayName("findAll()")
    class FindAllTests {

        @Test
        @DisplayName("Debe retornar lista de todos los clientes")
        void shouldReturnAllCustomers() {
            // Arrange
            Customer c1 = buildCustomer("id-1");
            Customer c2 = buildCustomer("id-2");
            List<Customer> entities = List.of(c1, c2);

            CustomerDto.Response r1 = buildResponse("id-1");
            CustomerDto.Response r2 = buildResponse("id-2");

            when(customerRepository.listAll()).thenReturn(entities);
            when(customerMapper.toResponseList(entities)).thenReturn(List.of(r1, r2));

            // Act
            List<CustomerDto.Response> result = customerService.findAll();

            // Assert
            assertEquals(2, result.size());
        }

        @Test
        @DisplayName("Debe retornar lista vacía cuando no hay clientes")
        void shouldReturnEmptyListWhenNoCustomers() {
            when(customerRepository.listAll()).thenReturn(Collections.emptyList());
            when(customerMapper.toResponseList(Collections.emptyList())).thenReturn(Collections.emptyList());

            List<CustomerDto.Response> result = customerService.findAll();

            assertTrue(result.isEmpty());
        }
    }

    // ================================================================
    // READ - findById
    // ================================================================

    @Nested
    @DisplayName("findById()")
    class FindByIdTests {

        @Test
        @DisplayName("Debe retornar el cliente cuando el ID existe")
        void shouldReturnCustomerWhenFound() {
            // Arrange
            String id = "uuid-001";
            Customer customer = buildCustomer(id);
            CustomerDto.Response expected = buildResponse(id);

            when(customerRepository.findByIdOptional(id)).thenReturn(Optional.of(customer));
            when(customerMapper.toResponse(customer)).thenReturn(expected);

            // Act
            CustomerDto.Response result = customerService.findById(id);

            // Assert
            assertNotNull(result);
            assertEquals(id, result.id);
        }

        @Test
        @DisplayName("Debe lanzar CustomerNotFoundException cuando el ID no existe")
        void shouldThrowWhenNotFound() {
            String id = "nonexistent-id";
            when(customerRepository.findByIdOptional(id)).thenReturn(Optional.empty());

            CustomerException.CustomerNotFoundException ex = assertThrows(
                CustomerException.CustomerNotFoundException.class,
                () -> customerService.findById(id)
            );

            assertEquals(id, ex.getCustomerId());
        }
    }

    // ================================================================
    // READ - findByCountry
    // ================================================================

    @Nested
    @DisplayName("findByCountry()")
    class FindByCountryTests {

        @Test
        @DisplayName("Debe retornar clientes filtrados por país")
        void shouldReturnCustomersByCountry() {
            // Arrange
            String countryCode = "DO";
            Customer c = buildCustomer("id-1");
            CustomerDto.Response r = buildResponse("id-1");

            when(customerRepository.findByCountryCode(countryCode)).thenReturn(List.of(c));
            when(customerMapper.toResponseList(List.of(c))).thenReturn(List.of(r));

            // Act
            List<CustomerDto.Response> result = customerService.findByCountry(countryCode);

            // Assert
            assertEquals(1, result.size());
            assertEquals("DO", result.get(0).countryCode);
        }
    }

    // ================================================================
    // UPDATE
    // ================================================================

    @Nested
    @DisplayName("update()")
    class UpdateTests {

        @Test
        @DisplayName("Debe actualizar solo los campos permitidos")
        void shouldUpdateAllowedFields() {
            // Arrange
            String id = "uuid-001";
            Customer existing = buildCustomer(id);
            CustomerDto.Response expected = buildResponse(id);
            expected.address = "Nueva Dirección 200";

            CustomerDto.UpdateRequest req = new CustomerDto.UpdateRequest();
            req.address = "Nueva Dirección 200";

            when(customerRepository.findByIdOptional(id)).thenReturn(Optional.of(existing));
            when(customerMapper.toResponse(existing)).thenReturn(expected);
            doNothing().when(customerMapper).updateEntity(req, existing);
            doNothing().when(customerRepository).persist(any(Customer.class));

            // Act
            CustomerDto.Response result = customerService.update(id, req);

            // Assert
            assertNotNull(result);
            verify(customerMapper).updateEntity(req, existing);
        }

        @Test
        @DisplayName("Debe lanzar EmptyUpdateException cuando no se envía ningún campo")
        void shouldThrowWhenRequestIsEmpty() {
            CustomerDto.UpdateRequest req = new CustomerDto.UpdateRequest();
            // todos los campos son null

            assertThrows(
                CustomerException.EmptyUpdateException.class,
                () -> customerService.update("any-id", req)
            );

            verify(customerRepository, never()).persist(any());
        }

        @Test
        @DisplayName("Debe lanzar DuplicateEmailException cuando el nuevo email ya existe en otro cliente")
        void shouldThrowWhenNewEmailBelongsToAnotherCustomer() {
            // Arrange
            String id = "uuid-001";
            Customer existing = buildCustomer(id);
            String newEmail = "otro@example.com";

            CustomerDto.UpdateRequest req = new CustomerDto.UpdateRequest();
            req.email = newEmail;

            when(customerRepository.findByIdOptional(id)).thenReturn(Optional.of(existing));
            when(customerRepository.existsByEmailAndIdNot(newEmail, id)).thenReturn(true);

            // Act & Assert
            assertThrows(
                CustomerException.DuplicateEmailException.class,
                () -> customerService.update(id, req)
            );
        }

        @Test
        @DisplayName("Debe actualizar gentilicio cuando se cambia el país")
        void shouldUpdateDemonymWhenCountryChanges() {
            // Arrange
            String id = "uuid-001";
            Customer existing = buildCustomer(id);
            existing.countryCode = "DO";

            CustomerDto.UpdateRequest req = new CustomerDto.UpdateRequest();
            req.countryCode = "US";

            CustomerDto.Response expected = buildResponse(id);
            expected.demonym = "American";

            when(customerRepository.findByIdOptional(id)).thenReturn(Optional.of(existing));
            when(restCountriesClient.getCountryByCode("US", "demonyms,cca2"))
                .thenReturn(List.of(buildCountryInfo("American")));
            doNothing().when(customerMapper).updateEntity(req, existing);
            when(customerMapper.toResponse(existing)).thenReturn(expected);
            doNothing().when(customerRepository).persist(any(Customer.class));

            // Act
            CustomerDto.Response result = customerService.update(id, req);

            // Assert
            assertEquals("American", result.demonym);
        }
    }

    // ================================================================
    // DELETE
    // ================================================================

    @Nested
    @DisplayName("delete()")
    class DeleteTests {

        @Test
        @DisplayName("Debe eliminar el cliente cuando el ID existe")
        void shouldDeleteCustomerSuccessfully() {
            // Arrange
            String id = "uuid-001";
            Customer existing = buildCustomer(id);

            when(customerRepository.findByIdOptional(id)).thenReturn(Optional.of(existing));
            doNothing().when(customerRepository).delete(existing);

            // Act
            assertDoesNotThrow(() -> customerService.delete(id));

            // Assert
            verify(customerRepository).delete(existing);
        }

        @Test
        @DisplayName("Debe lanzar CustomerNotFoundException cuando el ID no existe")
        void shouldThrowWhenCustomerNotFound() {
            String id = "nonexistent";
            when(customerRepository.findByIdOptional(id)).thenReturn(Optional.empty());

            assertThrows(
                CustomerException.CustomerNotFoundException.class,
                () -> customerService.delete(id)
            );

            verify(customerRepository, never()).delete(any());
        }
    }
}
