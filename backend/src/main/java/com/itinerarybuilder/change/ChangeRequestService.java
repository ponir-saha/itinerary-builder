package com.itinerarybuilder.change;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.itinerarybuilder.common.ApiException;
import com.itinerarybuilder.security.CurrentUserService;
import com.itinerarybuilder.user.AppUser;
import jakarta.transaction.Transactional;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class ChangeRequestService {
    private final ChangeRequestRepository requests;
    private final CurrentUserService currentUserService;
    private final ObjectMapper objectMapper;
    private final List<ChangeRequestApplier> appliers;

    public ChangeRequestService(
            ChangeRequestRepository requests,
            CurrentUserService currentUserService,
            ObjectMapper objectMapper,
            List<ChangeRequestApplier> appliers
    ) {
        this.requests = requests;
        this.currentUserService = currentUserService;
        this.objectMapper = objectMapper;
        this.appliers = appliers;
    }

    public List<ChangeRequestDtos.ChangeRequestResponse> listPending() {
        return requests.findByStatusOrderByCreatedAtDesc(ChangeStatus.PENDING).stream()
                .map(ChangeRequestDtos.ChangeRequestResponse::from)
                .toList();
    }

    public List<ChangeRequestDtos.ChangeRequestResponse> listAll() {
        return requests.findAllByOrderByCreatedAtDesc().stream()
                .map(ChangeRequestDtos.ChangeRequestResponse::from)
                .toList();
    }

    @Transactional
    public ChangeRequestDtos.ChangeRequestResponse create(ChangeRequestDtos.CreateChangeRequest request) {
        return ChangeRequestDtos.ChangeRequestResponse.from(create(
                currentUserService.requireUser(),
                request.entityType(),
                request.entityId(),
                request.action(),
                request.proposedPayload(),
                request.reason()
        ));
    }

    @Transactional
    public ChangeRequest create(
            AppUser requestedBy,
            String entityType,
            Long entityId,
            ChangeAction action,
            Object payload,
            String reason
    ) {
        ChangeRequest request = new ChangeRequest();
        request.setRequestedBy(requestedBy);
        request.setEntityType(entityType);
        request.setEntityId(entityId);
        request.setAction(action);
        request.setProposedPayload(toJson(payload));
        request.setReason(reason);
        return requests.save(request);
    }

    @Transactional
    public ChangeRequestDtos.ChangeRequestResponse approve(Long requestId, ChangeRequestDtos.ReviewRequest review) {
        ChangeRequest request = requirePending(requestId);
        ChangeRequestApplier applier = appliers.stream()
                .filter(candidate -> candidate.supports(request.getEntityType()))
                .findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "No applier exists for this entity type."));
        applier.apply(request);
        request.setStatus(ChangeStatus.APPROVED);
        request.setReviewedBy(currentUserService.requireUser());
        request.setReviewNote(review == null ? null : review.reviewNote());
        request.setReviewedAt(Instant.now());
        return ChangeRequestDtos.ChangeRequestResponse.from(request);
    }

    @Transactional
    public ChangeRequestDtos.ChangeRequestResponse reject(Long requestId, ChangeRequestDtos.ReviewRequest review) {
        ChangeRequest request = requirePending(requestId);
        request.setStatus(ChangeStatus.REJECTED);
        request.setReviewedBy(currentUserService.requireUser());
        request.setReviewNote(review == null ? null : review.reviewNote());
        request.setReviewedAt(Instant.now());
        return ChangeRequestDtos.ChangeRequestResponse.from(request);
    }

    private ChangeRequest requirePending(Long requestId) {
        ChangeRequest request = requests.findById(requestId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Change request not found."));
        if (request.getStatus() != ChangeStatus.PENDING) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only pending change requests can be reviewed.");
        }
        return request;
    }

    private String toJson(Object payload) {
        if (payload == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Could not serialize proposed change.");
        }
    }
}
