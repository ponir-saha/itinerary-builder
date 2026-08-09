package com.itinerarybuilder.catalog;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface CountryRepository extends JpaRepository<Country, Long> {
    List<Country> findByActiveTrueOrderByNameAsc();
}

interface CityRepository extends JpaRepository<City, Long> {
    List<City> findByActiveTrueOrderByNameAsc();

    List<City> findByCountryIdAndActiveTrueOrderByNameAsc(Long countryId);
}

interface HotelRepository extends JpaRepository<Hotel, Long> {
    @EntityGraph(attributePaths = {"city", "rooms", "rooms.prices"})
    @Query("""
            select distinct h from Hotel h
            where h.active = true
              and (:cityId is null or h.city.id = :cityId)
              and (:starRating is null or h.starRating = :starRating)
            order by h.name
            """)
    List<Hotel> findActiveWithRooms(@Param("cityId") Long cityId, @Param("starRating") Integer starRating);
}

interface TourRepository extends JpaRepository<Tour, Long> {
    @EntityGraph(attributePaths = {"city"})
    List<Tour> findByActiveTrueOrderByNameAsc();

    @EntityGraph(attributePaths = {"city"})
    List<Tour> findByCityIdAndActiveTrueOrderByNameAsc(Long cityId);
}

interface TransportRepository extends JpaRepository<Transport, Long> {
    @EntityGraph(attributePaths = {"city"})
    List<Transport> findByActiveTrueOrderByRouteNameAsc();

    @EntityGraph(attributePaths = {"city"})
    List<Transport> findByCityIdAndActiveTrueOrderByRouteNameAsc(Long cityId);
}
