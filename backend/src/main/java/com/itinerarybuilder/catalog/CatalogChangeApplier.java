package com.itinerarybuilder.catalog;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.itinerarybuilder.change.ChangeAction;
import com.itinerarybuilder.change.ChangeRequest;
import com.itinerarybuilder.change.ChangeRequestApplier;
import com.itinerarybuilder.common.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class CatalogChangeApplier implements ChangeRequestApplier {
    private final CatalogService catalogService;
    private final ObjectMapper objectMapper;

    public CatalogChangeApplier(CatalogService catalogService, ObjectMapper objectMapper) {
        this.catalogService = catalogService;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean supports(String entityType) {
        return entityType != null && switch (entityType) {
            case "COUNTRY", "CITY", "HOTEL", "TOUR", "TRANSPORT" -> true;
            default -> false;
        };
    }

    @Override
    public void apply(ChangeRequest request) {
        if (request.getAction() == ChangeAction.DELETE) {
            delete(request.getEntityType(), request.getEntityId());
            return;
        }
        if (request.getAction() != ChangeAction.UPDATE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unsupported catalog change action.");
        }
        update(request);
    }

    private void update(ChangeRequest request) {
        String payload = request.getProposedPayload();
        if (payload == null || payload.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Update requests require a proposed payload.");
        }
        try {
            switch (request.getEntityType()) {
                case "COUNTRY" -> catalogService.updateCountry(
                        request.getEntityId(),
                        objectMapper.readValue(payload, CatalogDtos.CountryRequest.class)
                );
                case "CITY" -> catalogService.updateCity(
                        request.getEntityId(),
                        objectMapper.readValue(payload, CatalogDtos.CityRequest.class)
                );
                case "HOTEL" -> catalogService.updateHotel(
                        request.getEntityId(),
                        objectMapper.readValue(payload, CatalogDtos.HotelRequest.class)
                );
                case "TOUR" -> catalogService.updateTour(
                        request.getEntityId(),
                        objectMapper.readValue(payload, CatalogDtos.TourRequest.class)
                );
                case "TRANSPORT" -> catalogService.updateTransport(
                        request.getEntityId(),
                        objectMapper.readValue(payload, CatalogDtos.TransportRequest.class)
                );
                default -> throw new ApiException(HttpStatus.BAD_REQUEST, "Unsupported catalog entity type.");
            }
        } catch (JsonProcessingException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Proposed payload could not be read.");
        }
    }

    private void delete(String entityType, Long entityId) {
        switch (entityType) {
            case "COUNTRY" -> catalogService.deleteCountry(entityId);
            case "CITY" -> catalogService.deleteCity(entityId);
            case "HOTEL" -> catalogService.deleteHotel(entityId);
            case "TOUR" -> catalogService.deleteTour(entityId);
            case "TRANSPORT" -> catalogService.deleteTransport(entityId);
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "Unsupported catalog entity type.");
        }
    }
}
