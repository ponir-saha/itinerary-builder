package com.itinerarybuilder.change;

import com.itinerarybuilder.user.UserDtos;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public final class ChangeRequestDtos {
    private ChangeRequestDtos() {
    }

    public record CreateChangeRequest(
            @NotBlank String entityType,
            @NotNull Long entityId,
            @NotNull ChangeAction action,
            Object proposedPayload,
            String reason
    ) {
    }

    public record ReviewRequest(String reviewNote) {
    }

    public record ChangeRequestResponse(
            Long id,
            UserDtos.UserResponse requestedBy,
            UserDtos.UserResponse reviewedBy,
            String entityType,
            Long entityId,
            ChangeAction action,
            ChangeStatus status,
            String proposedPayload,
            String reason,
            String reviewNote,
            Instant createdAt,
            Instant reviewedAt
    ) {
        public static ChangeRequestResponse from(ChangeRequest request) {
            return new ChangeRequestResponse(
                    request.getId(),
                    UserDtos.UserResponse.from(request.getRequestedBy()),
                    request.getReviewedBy() == null ? null : UserDtos.UserResponse.from(request.getReviewedBy()),
                    request.getEntityType(),
                    request.getEntityId(),
                    request.getAction(),
                    request.getStatus(),
                    request.getProposedPayload(),
                    request.getReason(),
                    request.getReviewNote(),
                    request.getCreatedAt(),
                    request.getReviewedAt()
            );
        }
    }
}
