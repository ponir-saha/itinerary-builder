package com.itinerarybuilder.client;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ClientRepository extends JpaRepository<Client, Long> {
    boolean existsByPassportNumber(String passportNumber);

    @Query("""
            select c from Client c
            where lower(c.fullName) like lower(concat('%', :query, '%'))
               or lower(coalesce(c.phone, '')) like lower(concat('%', :query, '%'))
               or lower(coalesce(c.passportNumber, '')) like lower(concat('%', :query, '%'))
            order by c.updatedAt desc
            """)
    List<Client> search(@Param("query") String query);
}
