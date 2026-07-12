package com.itinerarybuilder.change;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/change-requests")
public class ChangeRequestController {
    private final ChangeRequestService service;

    public ChangeRequestController(ChangeRequestService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'ADMIN')")
    public List<ChangeRequestDtos.ChangeRequestResponse> list(@RequestParam(defaultValue = "false") boolean all) {
        return all ? service.listAll() : service.listPending();
    }

    @PostMapping
    @PreAuthorize("hasAuthority('ADMIN')")
    public ChangeRequestDtos.ChangeRequestResponse create(@Valid @RequestBody ChangeRequestDtos.CreateChangeRequest request) {
        return service.create(request);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('SUPER_ADMIN')")
    public ChangeRequestDtos.ChangeRequestResponse approve(
            @PathVariable Long id,
            @RequestBody(required = false) ChangeRequestDtos.ReviewRequest request
    ) {
        return service.approve(id, request);
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAuthority('SUPER_ADMIN')")
    public ChangeRequestDtos.ChangeRequestResponse reject(
            @PathVariable Long id,
            @RequestBody(required = false) ChangeRequestDtos.ReviewRequest request
    ) {
        return service.reject(id, request);
    }
}
