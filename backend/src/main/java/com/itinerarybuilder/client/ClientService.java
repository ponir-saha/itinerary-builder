package com.itinerarybuilder.client;

import com.itinerarybuilder.common.ApiException;
import com.itinerarybuilder.security.CurrentUserService;
import com.itinerarybuilder.user.AppUser;
import jakarta.transaction.Transactional;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class ClientService {
    private final ClientRepository clients;
    private final CurrentUserService currentUserService;

    public ClientService(ClientRepository clients, CurrentUserService currentUserService) {
        this.clients = clients;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public List<ClientDtos.ClientResponse> search(String query) {
        String normalized = query == null ? "" : query.trim();
        return clients.search(normalized).stream().map(ClientDtos.ClientResponse::from).toList();
    }

    @Transactional
    public ClientDtos.ClientResponse create(ClientDtos.ClientRequest request) {
        AppUser current = currentUserService.requireUser();
        Client client = new Client();
        apply(client, request);
        client.setCreatedByAgent(current);
        return ClientDtos.ClientResponse.from(clients.save(client));
    }

    @Transactional
    public ClientDtos.ClientResponse update(Long id, ClientDtos.ClientRequest request) {
        Client client = require(id);
        apply(client, request);
        return ClientDtos.ClientResponse.from(client);
    }

    public Client require(Long id) {
        return clients.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Client not found."));
    }

    private void apply(Client client, ClientDtos.ClientRequest request) {
        client.setFullName(clean(request.fullName()));
        client.setPhone(clean(request.phone()));
        client.setPassportNumber(clean(request.passportNumber()));
        client.setEmail(clean(request.email()));
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
