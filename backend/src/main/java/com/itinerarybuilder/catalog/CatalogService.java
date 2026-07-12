package com.itinerarybuilder.catalog;

import com.itinerarybuilder.common.ApiException;
import jakarta.transaction.Transactional;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class CatalogService {
    private static final String THB = "THB";

    private final CountryRepository countries;
    private final CityRepository cities;
    private final HotelRepository hotels;
    private final TourRepository tours;
    private final TransportRepository transports;

    public CatalogService(
            CountryRepository countries,
            CityRepository cities,
            HotelRepository hotels,
            TourRepository tours,
            TransportRepository transports
    ) {
        this.countries = countries;
        this.cities = cities;
        this.hotels = hotels;
        this.tours = tours;
        this.transports = transports;
    }

    @Transactional
    public List<CatalogDtos.CountryResponse> countries() {
        return countries.findByActiveTrueOrderByNameAsc().stream().map(CatalogDtos.CountryResponse::from).toList();
    }

    @Transactional
    public List<CatalogDtos.CityResponse> cities(Long countryId) {
        List<City> result = countryId == null
                ? cities.findByActiveTrueOrderByNameAsc()
                : cities.findByCountryIdAndActiveTrueOrderByNameAsc(countryId);
        return result.stream().map(CatalogDtos.CityResponse::from).toList();
    }

    @Transactional
    public List<CatalogDtos.HotelResponse> hotels(Long cityId, Integer starRating) {
        List<Hotel> result = hotels.findActiveWithRooms(cityId, starRating);
        return result.stream().map(CatalogDtos.HotelResponse::from).toList();
    }

    @Transactional
    public List<CatalogDtos.TourResponse> tours(Long cityId) {
        List<Tour> result = cityId == null ? tours.findByActiveTrueOrderByNameAsc() : tours.findByCityIdAndActiveTrueOrderByNameAsc(cityId);
        return result.stream().map(CatalogDtos.TourResponse::from).toList();
    }

    @Transactional
    public List<CatalogDtos.TransportResponse> transports(Long cityId) {
        List<Transport> result = cityId == null
                ? transports.findByActiveTrueOrderByRouteNameAsc()
                : transports.findByCityIdAndActiveTrueOrderByRouteNameAsc(cityId);
        return result.stream().map(CatalogDtos.TransportResponse::from).toList();
    }

    @Transactional
    public CatalogDtos.CountryResponse createCountry(CatalogDtos.CountryRequest request) {
        Country country = new Country();
        apply(country, request);
        return CatalogDtos.CountryResponse.from(countries.save(country));
    }

    @Transactional
    public CatalogDtos.CountryResponse updateCountry(Long id, CatalogDtos.CountryRequest request) {
        Country country = requireCountry(id);
        apply(country, request);
        return CatalogDtos.CountryResponse.from(country);
    }

    @Transactional
    public CatalogDtos.CountryResponse deleteCountry(Long id) {
        Country country = requireCountry(id);
        country.setActive(false);
        return CatalogDtos.CountryResponse.from(country);
    }

    @Transactional
    public CatalogDtos.CityResponse createCity(CatalogDtos.CityRequest request) {
        City city = new City();
        apply(city, request);
        return CatalogDtos.CityResponse.from(cities.save(city));
    }

    @Transactional
    public CatalogDtos.CityResponse updateCity(Long id, CatalogDtos.CityRequest request) {
        City city = requireCity(id);
        apply(city, request);
        return CatalogDtos.CityResponse.from(city);
    }

    @Transactional
    public CatalogDtos.CityResponse deleteCity(Long id) {
        City city = requireCity(id);
        city.setActive(false);
        return CatalogDtos.CityResponse.from(city);
    }

    @Transactional
    public CatalogDtos.HotelResponse createHotel(CatalogDtos.HotelRequest request) {
        Hotel hotel = new Hotel();
        apply(hotel, request);
        return CatalogDtos.HotelResponse.from(hotels.save(hotel));
    }

    @Transactional
    public CatalogDtos.HotelResponse updateHotel(Long id, CatalogDtos.HotelRequest request) {
        Hotel hotel = requireHotel(id);
        hotel.getRooms().clear();
        apply(hotel, request);
        return CatalogDtos.HotelResponse.from(hotel);
    }

    @Transactional
    public CatalogDtos.HotelResponse deleteHotel(Long id) {
        Hotel hotel = requireHotel(id);
        hotel.setActive(false);
        return CatalogDtos.HotelResponse.from(hotel);
    }

    @Transactional
    public CatalogDtos.TourResponse createTour(CatalogDtos.TourRequest request) {
        Tour tour = new Tour();
        apply(tour, request);
        return CatalogDtos.TourResponse.from(tours.save(tour));
    }

    @Transactional
    public CatalogDtos.TourResponse updateTour(Long id, CatalogDtos.TourRequest request) {
        Tour tour = requireTour(id);
        apply(tour, request);
        return CatalogDtos.TourResponse.from(tour);
    }

    @Transactional
    public CatalogDtos.TourResponse deleteTour(Long id) {
        Tour tour = requireTour(id);
        tour.setActive(false);
        return CatalogDtos.TourResponse.from(tour);
    }

    @Transactional
    public CatalogDtos.TransportResponse createTransport(CatalogDtos.TransportRequest request) {
        Transport transport = new Transport();
        apply(transport, request);
        return CatalogDtos.TransportResponse.from(transports.save(transport));
    }

    @Transactional
    public CatalogDtos.TransportResponse updateTransport(Long id, CatalogDtos.TransportRequest request) {
        Transport transport = requireTransport(id);
        apply(transport, request);
        return CatalogDtos.TransportResponse.from(transport);
    }

    @Transactional
    public CatalogDtos.TransportResponse deleteTransport(Long id) {
        Transport transport = requireTransport(id);
        transport.setActive(false);
        return CatalogDtos.TransportResponse.from(transport);
    }

    private void apply(Country country, CatalogDtos.CountryRequest request) {
        country.setName(request.name());
        country.setIsoCode(normalizeCurrencyOrCode(request.isoCode()));
        country.setActive(true);
    }

    private void apply(City city, CatalogDtos.CityRequest request) {
        city.setCountry(requireCountry(request.countryId()));
        city.setName(request.name());
        city.setActive(true);
    }

    private void apply(Hotel hotel, CatalogDtos.HotelRequest request) {
        hotel.setCity(requireCity(request.cityId()));
        hotel.setName(request.name());
        hotel.setLocation(request.location());
        hotel.setAddress(request.address());
        hotel.setStarRating(request.starRating() == 0 ? 3 : request.starRating());
        hotel.setBreakfastIncluded(request.breakfastIncluded());
        hotel.setChildPolicy(request.childPolicy());
        hotel.setExtraBedPolicy(request.extraBedPolicy());
        hotel.setCancellationPolicy(request.cancellationPolicy());
        hotel.setActive(true);
        if (request.rooms() != null) {
            for (CatalogDtos.RoomRequest roomRequest : request.rooms()) {
                HotelRoom room = new HotelRoom();
                room.setHotel(hotel);
                room.setRoomType(roomRequest.roomType());
                room.setMaxPersons(roomRequest.maxPersons());
                room.setMaxChildren(roomRequest.maxChildren());
                room.setExtraBedAvailable(roomRequest.extraBedAvailable());
                room.setActive(true);
                if (roomRequest.prices() != null) {
                    for (CatalogDtos.RoomPriceRequest priceRequest : roomRequest.prices()) {
                        HotelRoomPrice price = new HotelRoomPrice();
                        price.setRoom(room);
                        price.setCurrency(THB);
                        price.setPricePerNight(priceRequest.pricePerNight());
                        price.setPriceType(priceRequest.priceType() == null || priceRequest.priceType().isBlank() ? "SEASONAL" : priceRequest.priceType().trim().toUpperCase());
                        price.setLabel(priceRequest.label());
                        price.setDiscountPercent(priceRequest.discountPercent());
                        price.setValidFrom(priceRequest.validFrom());
                        price.setValidTo(priceRequest.validTo());
                        price.setActive(true);
                        room.getPrices().add(price);
                    }
                }
                hotel.getRooms().add(room);
            }
        }
    }

    private void apply(Tour tour, CatalogDtos.TourRequest request) {
        tour.setCity(requireCity(request.cityId()));
        tour.setName(request.name());
        tour.setDescription(request.description());
        tour.setCurrency(THB);
        tour.setAdultPrice(request.adultPrice());
        tour.setChildPrice(request.childPrice());
        tour.setEntryTicketPrice(request.entryTicketPrice() == null ? request.adultPrice() : request.entryTicketPrice());
        tour.setSharedTransferPrice(request.sharedTransferPrice() == null ? request.adultPrice() : request.sharedTransferPrice());
        tour.setPrivateCarPrice(request.privateCarPrice() == null ? request.adultPrice() : request.privateCarPrice());
        tour.setEntryTime(request.entryTime());
        tour.setExitTime(request.exitTime());
        tour.setCancellationPolicy(request.cancellationPolicy());
        tour.setActive(true);
    }

    private void apply(Transport transport, CatalogDtos.TransportRequest request) {
        transport.setCity(requireCity(request.cityId()));
        transport.setRouteName(request.routeName());
        transport.setFromLocation(request.fromLocation());
        transport.setToLocation(request.toLocation());
        transport.setVehicleType(request.vehicleType());
        transport.setPassengerCapacity(request.passengerCapacity());
        transport.setLuggageCapacity(request.luggageCapacity());
        transport.setDurationOption(request.durationOption());
        transport.setCurrency(THB);
        transport.setPrice(request.price());
        transport.setCancellationPolicy(request.cancellationPolicy());
        transport.setActive(true);
    }

    private Country requireCountry(Long id) {
        return countries.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Country not found."));
    }

    private City requireCity(Long id) {
        return cities.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "City not found."));
    }

    private Hotel requireHotel(Long id) {
        return hotels.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Hotel not found."));
    }

    private Tour requireTour(Long id) {
        return tours.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Tour not found."));
    }

    private Transport requireTransport(Long id) {
        return transports.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Transport not found."));
    }

    private String normalizeCurrencyOrCode(String value) {
        return value == null ? null : value.trim().toUpperCase();
    }
}
