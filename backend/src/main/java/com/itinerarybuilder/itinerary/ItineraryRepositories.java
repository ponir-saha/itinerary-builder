package com.itinerarybuilder.itinerary;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface ItineraryRepository extends JpaRepository<Itinerary, Long> {
    @EntityGraph(attributePaths = {"client", "agent", "selectedVersion"})
    List<Itinerary> findAllByOrderByUpdatedAtDesc();

    @EntityGraph(attributePaths = {"client", "agent", "selectedVersion"})
    List<Itinerary> findByAgentIdOrderByUpdatedAtDesc(Long agentId);

    @EntityGraph(attributePaths = {"client", "agent", "selectedVersion", "versions", "versions.items", "versions.createdBy"})
    @Query("select i from Itinerary i where i.id = :id")
    Optional<Itinerary> findDetailedById(@Param("id") Long id);
}

interface ItineraryVersionRepository extends JpaRepository<ItineraryVersion, Long> {
    @EntityGraph(attributePaths = {"itinerary", "itinerary.client", "itinerary.agent", "items", "createdBy"})
    @Query("select v from ItineraryVersion v where v.id = :id")
    Optional<ItineraryVersion> findDetailedById(@Param("id") Long id);

    @Query("select coalesce(max(v.versionNumber), 0) from ItineraryVersion v where v.itinerary.id = :itineraryId")
    int maxVersionNumber(@Param("itineraryId") Long itineraryId);
}

interface ItineraryItemRepository extends JpaRepository<ItineraryItem, Long> {
    @EntityGraph(attributePaths = {"version", "version.itinerary", "version.itinerary.agent", "version.itinerary.client"})
    @Query("select item from ItineraryItem item where item.id = :id")
    Optional<ItineraryItem> findDetailedById(@Param("id") Long id);
}

interface EmailLogRepository extends JpaRepository<EmailLog, Long> {
    @EntityGraph(attributePaths = {"itineraryVersion", "itineraryVersion.itinerary"})
    List<EmailLog> findByItineraryVersionItineraryIdOrderBySentAtDesc(Long itineraryId);
}
