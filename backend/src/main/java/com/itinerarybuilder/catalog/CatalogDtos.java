package com.itinerarybuilder.catalog;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public final class CatalogDtos {
    private CatalogDtos() {
    }

    public record CountryRequest(@NotBlank String name, String isoCode) {
    }

    public record CountryResponse(Long id, String name, String isoCode, boolean active) {
        static CountryResponse from(Country country) {
            return new CountryResponse(country.getId(), country.getName(), country.getIsoCode(), country.isActive());
        }
    }

    public record CityRequest(@NotNull Long countryId, @NotBlank String name) {
    }

    public record CityResponse(Long id, Long countryId, String countryName, String name, boolean active) {
        static CityResponse from(City city) {
            return new CityResponse(
                    city.getId(),
                    city.getCountry().getId(),
                    city.getCountry().getName(),
                    city.getName(),
                    city.isActive()
            );
        }
    }

    public record RoomPriceRequest(
            @NotBlank String currency,
            @NotNull @DecimalMin("0.00") BigDecimal pricePerNight,
            String priceType,
            String label,
            @DecimalMin("0.00") BigDecimal discountPercent,
            LocalDate validFrom,
            LocalDate validTo
    ) {
    }

    public record RoomRequest(
            @NotBlank String roomType,
            @Min(1) int maxPersons,
            @Min(0) int maxChildren,
            boolean extraBedAvailable,
            @Valid List<RoomPriceRequest> prices
    ) {
    }

    public record HotelRequest(
            @NotNull Long cityId,
            @NotBlank String name,
            String location,
            String address,
            @Min(1) @Max(5) int starRating,
            boolean breakfastIncluded,
            String childPolicy,
            String extraBedPolicy,
            String cancellationPolicy,
            @Valid List<RoomRequest> rooms
    ) {
    }

    public record RoomPriceResponse(
            Long id,
            String currency,
            BigDecimal pricePerNight,
            String priceType,
            String label,
            BigDecimal discountPercent,
            LocalDate validFrom,
            LocalDate validTo,
            boolean active
    ) {
        static RoomPriceResponse from(HotelRoomPrice price) {
            return new RoomPriceResponse(
                    price.getId(),
                    price.getCurrency(),
                    price.getPricePerNight(),
                    price.getPriceType(),
                    price.getLabel(),
                    price.getDiscountPercent(),
                    price.getValidFrom(),
                    price.getValidTo(),
                    price.isActive()
            );
        }
    }

    public record RoomResponse(
            Long id,
            String roomType,
            int maxPersons,
            int maxChildren,
            boolean extraBedAvailable,
            boolean active,
            List<RoomPriceResponse> prices
    ) {
        static RoomResponse from(HotelRoom room) {
            return new RoomResponse(
                    room.getId(),
                    room.getRoomType(),
                    room.getMaxPersons(),
                    room.getMaxChildren(),
                    room.isExtraBedAvailable(),
                    room.isActive(),
                    room.getPrices().stream().map(RoomPriceResponse::from).toList()
            );
        }
    }

    public record HotelResponse(
            Long id,
            Long cityId,
            String cityName,
            String name,
            String location,
            String address,
            int starRating,
            boolean breakfastIncluded,
            String childPolicy,
            String extraBedPolicy,
            String cancellationPolicy,
            boolean active,
            List<RoomResponse> rooms
    ) {
        static HotelResponse from(Hotel hotel) {
            return new HotelResponse(
                    hotel.getId(),
                    hotel.getCity().getId(),
                    hotel.getCity().getName(),
                    hotel.getName(),
                    hotel.getLocation(),
                    hotel.getAddress(),
                    hotel.getStarRating(),
                    hotel.isBreakfastIncluded(),
                    hotel.getChildPolicy(),
                    hotel.getExtraBedPolicy(),
                    hotel.getCancellationPolicy(),
                    hotel.isActive(),
                    hotel.getRooms().stream().map(RoomResponse::from).toList()
            );
        }
    }

    public record TourRequest(
            @NotNull Long cityId,
            @NotBlank String name,
            String description,
            @NotBlank String currency,
            @NotNull @DecimalMin("0.00") BigDecimal adultPrice,
            @NotNull @DecimalMin("0.00") BigDecimal childPrice,
            @DecimalMin("0.00") BigDecimal entryTicketPrice,
            @DecimalMin("0.00") BigDecimal sharedTransferPrice,
            @DecimalMin("0.00") BigDecimal privateCarPrice,
            LocalTime entryTime,
            LocalTime exitTime,
            String cancellationPolicy
    ) {
    }

    public record TourResponse(
            Long id,
            Long cityId,
            String cityName,
            String name,
            String description,
            String currency,
            BigDecimal adultPrice,
            BigDecimal childPrice,
            BigDecimal entryTicketPrice,
            BigDecimal sharedTransferPrice,
            BigDecimal privateCarPrice,
            LocalTime entryTime,
            LocalTime exitTime,
            String cancellationPolicy,
            boolean active
    ) {
        static TourResponse from(Tour tour) {
            return new TourResponse(
                    tour.getId(),
                    tour.getCity().getId(),
                    tour.getCity().getName(),
                    tour.getName(),
                    tour.getDescription(),
                    tour.getCurrency(),
                    tour.getAdultPrice(),
                    tour.getChildPrice(),
                    tour.getEntryTicketPrice(),
                    tour.getSharedTransferPrice(),
                    tour.getPrivateCarPrice(),
                    tour.getEntryTime(),
                    tour.getExitTime(),
                    tour.getCancellationPolicy(),
                    tour.isActive()
            );
        }
    }

    public record TransportRequest(
            @NotNull Long cityId,
            @NotBlank String routeName,
            @NotBlank String fromLocation,
            @NotBlank String toLocation,
            @NotBlank String vehicleType,
            @Min(1) int passengerCapacity,
            @Min(0) int luggageCapacity,
            String durationOption,
            @NotBlank String currency,
            @NotNull @DecimalMin("0.00") BigDecimal price,
            String cancellationPolicy
    ) {
    }

    public record TransportResponse(
            Long id,
            Long cityId,
            String cityName,
            String routeName,
            String fromLocation,
            String toLocation,
            String vehicleType,
            int passengerCapacity,
            int luggageCapacity,
            String durationOption,
            String currency,
            BigDecimal price,
            String cancellationPolicy,
            boolean active
    ) {
        static TransportResponse from(Transport transport) {
            return new TransportResponse(
                    transport.getId(),
                    transport.getCity().getId(),
                    transport.getCity().getName(),
                    transport.getRouteName(),
                    transport.getFromLocation(),
                    transport.getToLocation(),
                    transport.getVehicleType(),
                    transport.getPassengerCapacity(),
                    transport.getLuggageCapacity(),
                    transport.getDurationOption(),
                    transport.getCurrency(),
                    transport.getPrice(),
                    transport.getCancellationPolicy(),
                    transport.isActive()
            );
        }
    }
}
