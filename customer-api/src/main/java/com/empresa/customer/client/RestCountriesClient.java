package com.empresa.customer.client;

import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

import java.util.List;

/**
 * Cliente REST reactivo para la API pública de restcountries.com.
 *
 * <p>Utiliza MicroProfile Rest Client (implementado por Quarkus con RESTEasy Reactive)
 * para generar un proxy en tiempo de compilación. La URL base se configura en
 * {@code application.properties}.</p>
 *
 * <p>Documentación de la API: https://restcountries.com/v3.1</p>
 */
@RegisterRestClient(configKey = "com.empresa.customer.client.RestCountriesClient")
@Path("/v3.1")
@Produces(MediaType.APPLICATION_JSON)
public interface RestCountriesClient {

    /**
     * Obtiene información de un país a partir de su código ISO 3166-1.
     *
     * <p>El endpoint {@code /alpha/{code}} acepta tanto alfa-2 (DO) como alfa-3 (DOM).
     * Usamos el campo {@code fields} para pedir solo lo que necesitamos y reducir
     * el tamaño de la respuesta (el API devuelve muchos campos por defecto).</p>
     *
     * @param code   código ISO 3166-1 alfa-2 o alfa-3 del país
     * @param fields campos a retornar (comma-separated), para optimizar el payload
     * @return lista de {@link CountryInfo} (siempre 1 elemento para /alpha/{code})
     */
    @GET
    @Path("/alpha/{code}")
    List<CountryInfo> getCountryByCode(
        @PathParam("code") String code,
        @QueryParam("fields") @DefaultValue("name,demonyms,cca2") String fields
    );

    // -------------------------------------------------------
    // Modelo de respuesta de restcountries.com (desserialización)
    // Solo los campos que usamos; Jackson ignora el resto.
    // -------------------------------------------------------

    /** Información relevante de un país desde restcountries.com. */
    class CountryInfo {
        public CountryName name;
        public Demonyms demonyms;
        public String cca2;

        /** Nombre del país (oficial y común). */
        public static class CountryName {
            public String common;
            public String official;
        }

        /**
         * Gentilicios del país en distintos idiomas.
         * La propiedad {@code eng} contiene el inglés (el que usamos).
         */
        public static class Demonyms {
            public DemonymGender eng;
            public DemonymGender spa;

            /** Forma masculina/femenina del gentilicio en un idioma. */
            public static class DemonymGender {
                /** Forma femenina del gentilicio (ej: "Dominican"). */
                public String f;
                /** Forma masculina del gentilicio (ej: "Dominican"). */
                public String m;
            }
        }
    }
}
