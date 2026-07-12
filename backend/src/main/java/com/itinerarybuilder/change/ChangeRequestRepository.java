package com.itinerarybuilder.change;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChangeRequestRepository extends JpaRepository<ChangeRequest, Long> {
    List<ChangeRequest> findByStatusOrderByCreatedAtDesc(ChangeStatus status);

    List<ChangeRequest> findAllByOrderByCreatedAtDesc();
}
