package com.itinerarybuilder.client;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/clients")
@PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'ADMIN', 'AGENT')")
public class ClientController {
    private final ClientService clientService;

    public ClientController(ClientService clientService) {
        this.clientService = clientService;
    }

    @GetMapping
    public List<ClientDtos.ClientResponse> search(@RequestParam(defaultValue = "") String q) {
        return clientService.search(q);
    }

    @PostMapping
    public ClientDtos.ClientResponse create(@Valid @RequestBody ClientDtos.ClientRequest request) {
        return clientService.create(request);
    }

    @PutMapping("/{id}")
    public ClientDtos.ClientResponse update(@PathVariable Long id, @Valid @RequestBody ClientDtos.ClientRequest request) {
        return clientService.update(id, request);
    }
}
