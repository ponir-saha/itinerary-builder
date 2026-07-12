package com.itinerarybuilder.payment;

import com.itinerarybuilder.itinerary.ItineraryDtos;
import com.itinerarybuilder.itinerary.ItineraryService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    private final ItineraryService itineraryService;

    public PaymentController(ItineraryService itineraryService) {
        this.itineraryService = itineraryService;
    }

    @PatchMapping("/itineraries/{id}/status")
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'ADMIN')")
    public ItineraryDtos.ItineraryDetailResponse updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody ItineraryDtos.UpdatePaymentStatusRequest request
    ) {
        return itineraryService.updateStatus(id, request.status());
    }
}
