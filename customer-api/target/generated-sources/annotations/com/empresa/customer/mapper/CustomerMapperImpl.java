package com.empresa.customer.mapper;

import com.empresa.customer.dto.CustomerDto;
import com.empresa.customer.entity.Customer;
import jakarta.inject.Named;
import jakarta.inject.Singleton;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.processing.Generated;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-05-27T11:19:19-0400",
    comments = "version: 1.5.5.Final, compiler: javac, environment: Java 21.0.11 (Eclipse Adoptium)"
)
@Singleton
@Named
public class CustomerMapperImpl implements CustomerMapper {

    @Override
    public Customer toEntity(CustomerDto.CreateRequest request) {
        if ( request == null ) {
            return null;
        }

        Customer customer = new Customer();

        customer.firstName = request.firstName;
        customer.middleName = request.middleName;
        customer.lastName = request.lastName;
        customer.secondLastName = request.secondLastName;
        customer.email = request.email;
        customer.address = request.address;
        customer.phone = request.phone;

        customer.countryCode = request.countryCode != null ? request.countryCode.toUpperCase() : null;

        return customer;
    }

    @Override
    public CustomerDto.Response toResponse(Customer customer) {
        if ( customer == null ) {
            return null;
        }

        CustomerDto.Response response = new CustomerDto.Response();

        response.id = customer.id;
        response.firstName = customer.firstName;
        response.middleName = customer.middleName;
        response.lastName = customer.lastName;
        response.secondLastName = customer.secondLastName;
        response.email = customer.email;
        response.address = customer.address;
        response.phone = customer.phone;
        response.countryCode = customer.countryCode;
        response.demonym = customer.demonym;
        response.createdAt = customer.createdAt;
        response.updatedAt = customer.updatedAt;

        return response;
    }

    @Override
    public List<CustomerDto.Response> toResponseList(List<Customer> customers) {
        if ( customers == null ) {
            return null;
        }

        List<CustomerDto.Response> list = new ArrayList<CustomerDto.Response>( customers.size() );
        for ( Customer customer : customers ) {
            list.add( toResponse( customer ) );
        }

        return list;
    }

    @Override
    public void updateEntity(CustomerDto.UpdateRequest request, Customer customer) {
        if ( request == null ) {
            return;
        }

        if ( request.email != null ) {
            customer.email = request.email;
        }
        if ( request.address != null ) {
            customer.address = request.address;
        }
        if ( request.phone != null ) {
            customer.phone = request.phone;
        }

        customer.countryCode = request.countryCode != null ? request.countryCode.toUpperCase() : customer.countryCode;
    }
}
