package com.itinerarybuilder.catalog;

import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class CatalogSeedService {
    private static final String THB = "THB";

    private final CountryRepository countries;
    private final CityRepository cities;
    private final HotelRepository hotels;
    private final TourRepository tours;
    private final TransportRepository transports;

    public CatalogSeedService(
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
    public void ensureThailandDemoInventory() {
        Country thailand = ensureCountry("Thailand", "TH");
        List.of("Bangkok", "Phuket", "Chiang Mai", "Pattaya", "Krabi")
                .forEach(cityName -> ensureCity(thailand, cityName));

        seedHotels();
        seedTours();
        seedTransports();
    }

    public InventoryCounts inventoryCounts() {
        return new InventoryCounts(
                countries.count(),
                cities.count(),
                hotels.count(),
                tours.count(),
                transports.count()
        );
    }

    public record InventoryCounts(
            long countries,
            long cities,
            long hotels,
            long tours,
            long transports
    ) {
    }

    private void seedHotels() {
        List.of(
                new HotelSeed("Bangkok", "Sukhumvit Grand Residence", 5, "Sukhumvit", "Sukhumvit Road, Bangkok", true, "Child under 6 shares bed free.", "Extra bed THB 1200 per night.", "Free cancellation until 7 days before check-in.", "Deluxe King", 2, 1, "5200.00"),
                new HotelSeed("Bangkok", "Riverside Orchid Hotel", 4, "Chao Phraya Riverside", "Charoen Krung Road, Bangkok", true, "Child under 5 shares bed free.", "Extra bed THB 900 per night.", "One night charge inside 5 days.", "River View Twin", 2, 1, "3900.00"),
                new HotelSeed("Bangkok", "Silom City Stay", 3, "Silom", "Silom Road, Bangkok", true, "Child under 4 shares bed free.", "Extra bed THB 700 per night.", "Non-refundable inside 3 days.", "Superior Room", 2, 1, "2400.00"),
                new HotelSeed("Bangkok", "Pratunam Family Suites", 4, "Pratunam", "Phetchaburi Road, Bangkok", true, "Child under 8 shares bed free.", "Extra bed THB 950 per night.", "Free cancellation until 5 days before check-in.", "Family Suite", 4, 2, "4300.00"),
                new HotelSeed("Bangkok", "Ari Boutique Hotel", 3, "Ari", "Phahon Yothin Road, Bangkok", false, "Child policy on request.", "Extra bed THB 600 per night.", "One night charge inside 4 days.", "Studio Room", 2, 0, "2100.00"),

                new HotelSeed("Phuket", "Patong Beachfront Resort", 5, "Patong Beach", "Thawewong Road, Phuket", true, "Child under 6 shares bed free.", "Extra bed THB 1400 per night.", "Free cancellation until 10 days before check-in.", "Sea View Deluxe", 2, 1, "6100.00"),
                new HotelSeed("Phuket", "Kata Palm Retreat", 4, "Kata", "Kata Road, Phuket", true, "Child under 5 shares bed free.", "Extra bed THB 1000 per night.", "One night charge inside 7 days.", "Pool Access Room", 2, 1, "4700.00"),
                new HotelSeed("Phuket", "Old Town Heritage Inn", 3, "Phuket Old Town", "Dibuk Road, Phuket", true, "Child under 4 shares bed free.", "Extra bed THB 650 per night.", "Non-refundable inside 3 days.", "Heritage Room", 2, 1, "2300.00"),
                new HotelSeed("Phuket", "Karon Hill View Hotel", 4, "Karon", "Patak Road, Phuket", true, "Child under 7 shares bed free.", "Extra bed THB 950 per night.", "Free cancellation until 5 days before check-in.", "Hill View Room", 2, 1, "3600.00"),
                new HotelSeed("Phuket", "Rawai Garden Villas", 5, "Rawai", "Rawai Beach Road, Phuket", false, "Child policy on request.", "Extra bed THB 1500 per night.", "Two nights charge inside 7 days.", "Garden Villa", 4, 2, "7200.00"),

                new HotelSeed("Chiang Mai", "Nimman Art Hotel", 4, "Nimman", "Nimmanhaemin Road, Chiang Mai", true, "Child under 6 shares bed free.", "Extra bed THB 850 per night.", "Free cancellation until 5 days before check-in.", "Art Deluxe", 2, 1, "3200.00"),
                new HotelSeed("Chiang Mai", "Old City Lanna Resort", 5, "Old City", "Ratchadamnoen Road, Chiang Mai", true, "Child under 6 shares bed free.", "Extra bed THB 1200 per night.", "Free cancellation until 7 days before check-in.", "Lanna Suite", 2, 1, "5400.00"),
                new HotelSeed("Chiang Mai", "Night Bazaar Comfort Inn", 3, "Night Bazaar", "Chang Klan Road, Chiang Mai", true, "Child under 4 shares bed free.", "Extra bed THB 600 per night.", "Non-refundable inside 3 days.", "Superior Twin", 2, 1, "1900.00"),
                new HotelSeed("Chiang Mai", "Mae Rim Mountain Lodge", 4, "Mae Rim", "Mae Rim Road, Chiang Mai", true, "Child under 7 shares bed free.", "Extra bed THB 900 per night.", "One night charge inside 5 days.", "Mountain View Room", 2, 1, "4100.00"),
                new HotelSeed("Chiang Mai", "Ping River Boutique Stay", 3, "Ping River", "Charoen Prathet Road, Chiang Mai", false, "Child policy on request.", "Extra bed THB 550 per night.", "Free cancellation until 4 days before check-in.", "Boutique Room", 2, 0, "2200.00"),

                new HotelSeed("Pattaya", "Jomtien Beachfront Suites", 4, "Jomtien Beach", "Jomtien Beach Road, Pattaya", true, "Child under 6 shares bed free.", "Extra bed THB 900 per night.", "Free cancellation until 5 days before check-in.", "Sea View Suite", 2, 1, "3800.00"),
                new HotelSeed("Pattaya", "Central Pattaya Tower Hotel", 4, "Central Pattaya", "Pattaya Sai 2 Road, Pattaya", true, "Child under 7 shares bed free.", "Extra bed THB 850 per night.", "One night charge inside 5 days.", "Tower Deluxe", 2, 1, "3400.00"),
                new HotelSeed("Pattaya", "Walking Street View Hotel", 3, "Walking Street", "Pattaya Beach Road, Pattaya", false, "Child policy on request.", "Extra bed THB 650 per night.", "Non-refundable inside 3 days.", "Superior Room", 2, 0, "2300.00"),
                new HotelSeed("Pattaya", "Naklua Bay Resort", 5, "Naklua", "Naklua Soi 12, Pattaya", true, "Child under 6 shares bed free.", "Extra bed THB 1300 per night.", "Free cancellation until 10 days before check-in.", "Bay View Deluxe", 2, 1, "5900.00"),
                new HotelSeed("Pattaya", "Pratumnak Hill Villas", 5, "Pratumnak Hill", "Pratumnak Soi 4, Pattaya", true, "Child under 5 shares bed free.", "Extra bed THB 1200 per night.", "Two nights charge inside 7 days.", "Hill Villa", 4, 2, "6800.00"),

                new HotelSeed("Krabi", "Ao Nang Beachside Resort", 4, "Ao Nang", "Ao Nang Beach Road, Krabi", true, "Child under 6 shares bed free.", "Extra bed THB 900 per night.", "Free cancellation until 5 days before check-in.", "Beachside Deluxe", 2, 1, "3600.00"),
                new HotelSeed("Krabi", "Railay Cliffside Lodge", 5, "Railay Beach", "Railay East, Krabi", true, "Child under 5 shares bed free.", "Extra bed THB 1300 per night.", "Free cancellation until 10 days before check-in.", "Cliffside Suite", 2, 1, "6200.00"),
                new HotelSeed("Krabi", "Krabi Town Riverside Inn", 3, "Krabi Town", "Utarakit Road, Krabi Town", true, "Child under 4 shares bed free.", "Extra bed THB 550 per night.", "Non-refundable inside 3 days.", "Riverside Room", 2, 1, "2000.00"),
                new HotelSeed("Krabi", "Klong Muang Garden Resort", 4, "Klong Muang Beach", "Klong Muang Road, Krabi", true, "Child under 7 shares bed free.", "Extra bed THB 950 per night.", "One night charge inside 5 days.", "Garden Bungalow", 2, 1, "3900.00"),
                new HotelSeed("Krabi", "Noppharat Thara Beach Hotel", 3, "Noppharat Thara", "Noppharat Thara Road, Krabi", false, "Child policy on request.", "Extra bed THB 600 per night.", "Free cancellation until 4 days before check-in.", "Standard Room", 2, 0, "2100.00")
        ).forEach(this::ensureHotel);
    }

    private void seedTours() {
        List.of(
                new TourSeed("Bangkok", "Safari World and Marine Park", "Full day wildlife and marine show tour.", "1650.00", "1250.00", "Free cancellation until 72 hours before tour."),
                new TourSeed("Bangkok", "Dream World Theme Park", "Theme park entry with transfers.", "1450.00", "1150.00", "One day charge inside 48 hours."),
                new TourSeed("Bangkok", "Grand Palace and Emerald Buddha", "Half day temple and palace tour.", "1200.00", "800.00", "Free cancellation until 48 hours before tour."),
                new TourSeed("Bangkok", "Chao Phraya Dinner Cruise", "Evening dinner cruise on the river.", "1900.00", "1400.00", "Non-refundable inside 48 hours."),
                new TourSeed("Bangkok", "Siam Amazing Park", "Water park and amusement park day pass.", "1300.00", "950.00", "Free cancellation until 72 hours before tour."),

                new TourSeed("Phuket", "Phi Phi Island Speedboat", "Full day Phi Phi island tour by speedboat.", "2600.00", "2100.00", "Free cancellation until 72 hours before tour."),
                new TourSeed("Phuket", "James Bond Island Canoe", "Phang Nga Bay and canoeing tour.", "2400.00", "1900.00", "One day charge inside 48 hours."),
                new TourSeed("Phuket", "Coral Island Day Trip", "Beach day with shared speedboat.", "1800.00", "1400.00", "Free cancellation until 48 hours before tour."),
                new TourSeed("Phuket", "Phuket City and Big Buddha", "Half day city sightseeing tour.", "1100.00", "800.00", "Free cancellation until 24 hours before tour."),
                new TourSeed("Phuket", "Fantasea Show", "Evening cultural show ticket.", "1700.00", "1300.00", "Non-refundable after ticket issue."),

                new TourSeed("Chiang Mai", "Doi Suthep Temple Tour", "Half day Doi Suthep and viewpoint tour.", "950.00", "650.00", "Free cancellation until 48 hours before tour."),
                new TourSeed("Chiang Mai", "Elephant Sanctuary Visit", "Ethical elephant sanctuary day visit.", "2500.00", "2000.00", "One day charge inside 72 hours."),
                new TourSeed("Chiang Mai", "Doi Inthanon National Park", "Full day national park and waterfall tour.", "2200.00", "1700.00", "Free cancellation until 72 hours before tour."),
                new TourSeed("Chiang Mai", "Thai Cooking Class", "Half day market visit and cooking class.", "1400.00", "1000.00", "Free cancellation until 24 hours before class."),
                new TourSeed("Chiang Mai", "Night Safari", "Evening safari tour with transfers.", "1500.00", "1100.00", "Non-refundable inside 48 hours."),

                new TourSeed("Pattaya", "Coral Island Speedboat Tour", "Full day Koh Larn island tour by speedboat.", "1400.00", "1050.00", "Free cancellation until 48 hours before tour."),
                new TourSeed("Pattaya", "Nong Nooch Tropical Garden", "Half day garden and cultural show tour.", "1100.00", "800.00", "Free cancellation until 24 hours before tour."),
                new TourSeed("Pattaya", "Sanctuary of Truth and City Tour", "Half day sightseeing and temple tour.", "950.00", "700.00", "One day charge inside 48 hours."),
                new TourSeed("Pattaya", "Pattaya Floating Market", "Half day floating market and boat ride.", "850.00", "600.00", "Free cancellation until 24 hours before tour."),
                new TourSeed("Pattaya", "Alcazar Cabaret Show", "Evening cabaret show ticket with transfers.", "1200.00", "900.00", "Non-refundable after ticket issue."),

                new TourSeed("Krabi", "Four Island Speedboat Tour", "Full day four island tour by speedboat.", "1900.00", "1450.00", "Free cancellation until 72 hours before tour."),
                new TourSeed("Krabi", "Railay Beach and Viewpoint Hike", "Half day Railay beach and viewpoint tour.", "1300.00", "950.00", "Free cancellation until 48 hours before tour."),
                new TourSeed("Krabi", "Emerald Pool and Hot Springs", "Full day national park and hot springs tour.", "1600.00", "1200.00", "One day charge inside 48 hours."),
                new TourSeed("Krabi", "Krabi Town Night Market Walk", "Evening guided night market food walk.", "750.00", "550.00", "Free cancellation until 24 hours before tour."),
                new TourSeed("Krabi", "Sea Cave Canoeing", "Half day sea cave canoeing tour.", "1450.00", "1100.00", "Non-refundable inside 48 hours.")
        ).forEach(this::ensureTour);
    }

    private void seedTransports() {
        List.of(
                new TransportSeed("Bangkok", "Suvarnabhumi Airport to Bangkok Hotel", "Suvarnabhumi Airport", "Bangkok Hotel", "Sedan", 2, 2, "One way", "950.00", "Free cancellation until 24 hours before pickup."),
                new TransportSeed("Bangkok", "Bangkok Hotel to Suvarnabhumi Airport", "Bangkok Hotel", "Suvarnabhumi Airport", "SUV", 4, 4, "One way", "1250.00", "Free cancellation until 24 hours before pickup."),
                new TransportSeed("Bangkok", "Bangkok City Van Charter 6 Hours", "Bangkok Hotel", "Bangkok City", "Van", 6, 6, "6 hours", "3200.00", "One day charge inside 24 hours."),
                new TransportSeed("Bangkok", "Bangkok to Pattaya Transfer", "Bangkok Hotel", "Pattaya Hotel", "Van", 6, 6, "Intercity one way", "3800.00", "Free cancellation until 48 hours before pickup."),
                new TransportSeed("Bangkok", "Bangkok Full Day Charter", "Bangkok Hotel", "Bangkok City", "Van", 8, 8, "Full day", "5200.00", "One day charge inside 24 hours."),

                new TransportSeed("Phuket", "Phuket Airport to Patong Hotel", "Phuket Airport", "Patong Hotel", "Sedan", 2, 2, "One way", "1000.00", "Free cancellation until 24 hours before pickup."),
                new TransportSeed("Phuket", "Patong Hotel to Phuket Airport", "Patong Hotel", "Phuket Airport", "SUV", 4, 4, "One way", "1300.00", "Free cancellation until 24 hours before pickup."),
                new TransportSeed("Phuket", "Phuket City Van Charter 6 Hours", "Phuket Hotel", "Phuket City", "Van", 6, 6, "6 hours", "3600.00", "One day charge inside 24 hours."),
                new TransportSeed("Phuket", "Phuket Beach Hopping Charter", "Phuket Hotel", "Kata Karon Patong", "Van", 6, 6, "Full day", "4800.00", "One day charge inside 24 hours."),
                new TransportSeed("Phuket", "Phuket to Krabi Transfer", "Phuket Hotel", "Krabi Hotel", "Van", 6, 6, "Intercity one way", "5200.00", "Free cancellation until 48 hours before pickup."),

                new TransportSeed("Chiang Mai", "Chiang Mai Airport to Hotel", "Chiang Mai Airport", "Chiang Mai Hotel", "Sedan", 2, 2, "One way", "700.00", "Free cancellation until 24 hours before pickup."),
                new TransportSeed("Chiang Mai", "Hotel to Chiang Mai Airport", "Chiang Mai Hotel", "Chiang Mai Airport", "SUV", 4, 4, "One way", "950.00", "Free cancellation until 24 hours before pickup."),
                new TransportSeed("Chiang Mai", "Chiang Mai City Charter 6 Hours", "Chiang Mai Hotel", "Chiang Mai City", "Van", 6, 6, "6 hours", "2800.00", "One day charge inside 24 hours."),
                new TransportSeed("Chiang Mai", "Doi Suthep Half Day Transfer", "Chiang Mai Hotel", "Doi Suthep", "Van", 6, 6, "3 hours", "2200.00", "Free cancellation until 24 hours before pickup."),
                new TransportSeed("Chiang Mai", "Chiang Mai Full Day Charter", "Chiang Mai Hotel", "Chiang Mai Province", "Van", 8, 8, "Full day", "4300.00", "One day charge inside 24 hours."),

                new TransportSeed("Pattaya", "U-Tapao Airport to Pattaya Hotel", "U-Tapao Airport", "Pattaya Hotel", "Sedan", 2, 2, "One way", "850.00", "Free cancellation until 24 hours before pickup."),
                new TransportSeed("Pattaya", "Pattaya Hotel to Suvarnabhumi Airport", "Pattaya Hotel", "Suvarnabhumi Airport", "SUV", 4, 4, "One way", "1600.00", "Free cancellation until 24 hours before pickup."),
                new TransportSeed("Pattaya", "Pattaya City Van Charter 6 Hours", "Pattaya Hotel", "Pattaya City", "Van", 6, 6, "6 hours", "3000.00", "One day charge inside 24 hours."),
                new TransportSeed("Pattaya", "Pattaya to Bangkok Transfer", "Pattaya Hotel", "Bangkok Hotel", "Van", 6, 6, "Intercity one way", "3800.00", "Free cancellation until 48 hours before pickup."),
                new TransportSeed("Pattaya", "Pattaya Full Day Charter", "Pattaya Hotel", "Pattaya City", "Van", 8, 8, "Full day", "4900.00", "One day charge inside 24 hours."),

                new TransportSeed("Krabi", "Krabi Airport to Ao Nang Hotel", "Krabi Airport", "Ao Nang Hotel", "Sedan", 2, 2, "One way", "900.00", "Free cancellation until 24 hours before pickup."),
                new TransportSeed("Krabi", "Ao Nang Hotel to Krabi Airport", "Ao Nang Hotel", "Krabi Airport", "SUV", 4, 4, "One way", "1200.00", "Free cancellation until 24 hours before pickup."),
                new TransportSeed("Krabi", "Krabi City Van Charter 6 Hours", "Krabi Hotel", "Krabi Town", "Van", 6, 6, "6 hours", "3300.00", "One day charge inside 24 hours."),
                new TransportSeed("Krabi", "Krabi to Phuket Transfer", "Krabi Hotel", "Phuket Hotel", "Van", 6, 6, "Intercity one way", "5200.00", "Free cancellation until 48 hours before pickup."),
                new TransportSeed("Krabi", "Krabi Full Day Charter", "Krabi Hotel", "Krabi Province", "Van", 8, 8, "Full day", "4600.00", "One day charge inside 24 hours.")
        ).forEach(this::ensureTransport);
    }

    private Country ensureCountry(String name, String isoCode) {
        Country country = countries.findAll().stream()
                .filter(candidate -> candidate.getName().equalsIgnoreCase(name))
                .findFirst()
                .orElseGet(Country::new);
        country.setName(name);
        country.setIsoCode(isoCode);
        country.setActive(true);
        return countries.save(country);
    }

    private City ensureCity(Country country, String name) {
        City city = cities.findAll().stream()
                .filter(candidate -> candidate.getCountry().getId().equals(country.getId()) && candidate.getName().equalsIgnoreCase(name))
                .findFirst()
                .orElseGet(City::new);
        city.setCountry(country);
        city.setName(name);
        city.setActive(true);
        return cities.save(city);
    }

    private void ensureHotel(HotelSeed seed) {
        City city = requireCity(seed.cityName());
        Hotel hotel = hotels.findAll().stream()
                .filter(candidate -> candidate.getName().equalsIgnoreCase(seed.name())
                        && candidate.getCity().getId().equals(city.getId()))
                .findFirst()
                .orElseGet(Hotel::new);
        hotel.setCity(city);
        hotel.setName(seed.name());
        hotel.setStarRating(seed.starRating());
        hotel.setLocation(seed.location());
        hotel.setAddress(seed.address());
        hotel.setBreakfastIncluded(seed.breakfastIncluded());
        hotel.setChildPolicy(seed.childPolicy());
        hotel.setExtraBedPolicy(seed.extraBedPolicy());
        hotel.setCancellationPolicy(seed.cancellationPolicy());
        hotel.setActive(true);
        hotel.getRooms().clear();

        HotelRoom room = new HotelRoom();
        room.setHotel(hotel);
        room.setRoomType(seed.roomType());
        room.setMaxPersons(seed.maxPersons());
        room.setMaxChildren(seed.maxChildren());
        room.setExtraBedAvailable(true);
        room.setActive(true);

        HotelRoomPrice price = new HotelRoomPrice();
        price.setRoom(room);
        price.setCurrency(THB);
        price.setPricePerNight(new BigDecimal(seed.price()));
        price.setPriceType("SEASONAL");
        price.setLabel("Base contract");
        price.setActive(true);
        room.getPrices().add(price);
        hotel.getRooms().add(room);
        hotels.save(hotel);
    }

    private void ensureTour(TourSeed seed) {
        City city = requireCity(seed.cityName());
        Tour tour = tours.findAll().stream()
                .filter(candidate -> candidate.getName().equalsIgnoreCase(seed.name())
                        && candidate.getCity().getId().equals(city.getId()))
                .findFirst()
                .orElseGet(Tour::new);
        tour.setCity(city);
        tour.setName(seed.name());
        tour.setDescription(seed.description());
        tour.setCurrency(THB);
        tour.setAdultPrice(new BigDecimal(seed.adultPrice()));
        tour.setChildPrice(new BigDecimal(seed.childPrice()));
        tour.setEntryTicketPrice(new BigDecimal(seed.adultPrice()));
        tour.setSharedTransferPrice(new BigDecimal(seed.adultPrice()).add(new BigDecimal("250.00")));
        tour.setPrivateCarPrice(new BigDecimal(seed.adultPrice()).add(new BigDecimal("900.00")));
        tour.setEntryTime(java.time.LocalTime.of(9, 0));
        tour.setExitTime(java.time.LocalTime.of(17, 0));
        tour.setCancellationPolicy(seed.cancellationPolicy());
        tour.setActive(true);
        tours.save(tour);
    }

    private void ensureTransport(TransportSeed seed) {
        City city = requireCity(seed.cityName());
        Transport transport = transports.findAll().stream()
                .filter(candidate -> candidate.getRouteName().equalsIgnoreCase(seed.routeName())
                        && candidate.getCity().getId().equals(city.getId()))
                .findFirst()
                .orElseGet(Transport::new);
        transport.setCity(city);
        transport.setRouteName(seed.routeName());
        transport.setFromLocation(seed.fromLocation());
        transport.setToLocation(seed.toLocation());
        transport.setVehicleType(seed.vehicleType());
        transport.setPassengerCapacity(seed.passengerCapacity());
        transport.setLuggageCapacity(seed.luggageCapacity());
        transport.setDurationOption(seed.durationOption());
        transport.setCurrency(THB);
        transport.setPrice(new BigDecimal(seed.price()));
        transport.setCancellationPolicy(seed.cancellationPolicy());
        transport.setActive(true);
        transports.save(transport);
    }

    private City requireCity(String cityName) {
        return cities.findAll().stream()
                .filter(city -> city.getName().equalsIgnoreCase(cityName))
                .findFirst()
                .orElseThrow();
    }

    private record HotelSeed(
            String cityName,
            String name,
            int starRating,
            String location,
            String address,
            boolean breakfastIncluded,
            String childPolicy,
            String extraBedPolicy,
            String cancellationPolicy,
            String roomType,
            int maxPersons,
            int maxChildren,
            String price
    ) {
    }

    private record TourSeed(
            String cityName,
            String name,
            String description,
            String adultPrice,
            String childPrice,
            String cancellationPolicy
    ) {
    }

    private record TransportSeed(
            String cityName,
            String routeName,
            String fromLocation,
            String toLocation,
            String vehicleType,
            int passengerCapacity,
            int luggageCapacity,
            String durationOption,
            String price,
            String cancellationPolicy
    ) {
    }
}
