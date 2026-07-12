package com.itinerarybuilder.client;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public final class ClientDtos {
    private ClientDtos() {
    }

    public record ClientRequest(
            @NotBlank String fullName,
            @NotBlank String phone,
            String passportNumber,
            @Email String email
    ) {
    }

    public record ClientResponse(
            Long id,
            String fullName,
            String phone,
            String passportNumber,
            String email,
            Long createdByAgentId
    ) {
        public static ClientResponse from(Client client) {
            return new ClientResponse(
                    client.getId(),
                    client.getFullName(),
                    client.getPhone(),
                    client.getPassportNumber(),
                    client.getEmail(),
                    client.getCreatedByAgent() == null ? null : client.getCreatedByAgent().getId()
            );
        }
    }
}
