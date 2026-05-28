package com.empresa.customer.mapper;

import com.empresa.customer.dto.CustomerDto;
import com.empresa.customer.entity.Customer;
import org.mapstruct.*;

import java.util.List;

/**
 * Mapper generado por MapStruct para convertir entre la entidad {@link Customer}
 * y los DTOs de la capa de transporte.
 *
 * <p>MapStruct genera el código de implementación en tiempo de compilación
 * (no usa reflexión en runtime), lo que lo hace eficiente y type-safe.</p>
 *
 * <p>{@code componentModel = "jakarta"} indica que la implementación generada
 * será un bean CDI gestionado por Quarkus Arc, inyectable con {@code @Inject}.</p>
 */
@Mapper(
    componentModel = "jakarta",
    nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE
)
public interface CustomerMapper {

    /**
     * Convierte un {@link CustomerDto.CreateRequest} en una entidad {@link Customer}.
     *
     * <p>Los campos {@code id}, {@code demonym}, {@code createdAt} y {@code updatedAt}
     * no vienen del request; se asignan en {@code @PrePersist} y en el servicio.</p>
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "demonym", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "countryCode", expression = "java(request.countryCode != null ? request.countryCode.toUpperCase() : null)")
    Customer toEntity(CustomerDto.CreateRequest request);

    /**
     * Convierte una entidad {@link Customer} en un {@link CustomerDto.Response}
     * para enviar al cliente de la API.
     */
    CustomerDto.Response toResponse(Customer customer);

    /**
     * Convierte una lista de entidades en una lista de DTOs de respuesta.
     */
    List<CustomerDto.Response> toResponseList(List<Customer> customers);

    /**
     * Actualiza una entidad existente con los campos no nulos del {@link CustomerDto.UpdateRequest}.
     *
     * <p>La estrategia {@code IGNORE} en {@code nullValuePropertyMappingStrategy}
     * hace que MapStruct omita los campos nulos del request, implementando
     * un PATCH semántico (solo se modifican los campos enviados).</p>
     *
     * @param request campos a actualizar (nulos = sin cambio)
     * @param customer entidad existente a modificar (modificada in-place)
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "firstName", ignore = true)
    @Mapping(target = "middleName", ignore = true)
    @Mapping(target = "lastName", ignore = true)
    @Mapping(target = "secondLastName", ignore = true)
    @Mapping(target = "demonym", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "countryCode", expression = "java(request.countryCode != null ? request.countryCode.toUpperCase() : customer.countryCode)")
    void updateEntity(CustomerDto.UpdateRequest request, @MappingTarget Customer customer);
}
