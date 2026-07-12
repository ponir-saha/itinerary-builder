package com.itinerarybuilder.itinerary;

import com.itinerarybuilder.client.ClientDtos;
import com.itinerarybuilder.user.UserDtos;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public final class ItineraryDtos {
    private ItineraryDtos() {
    }

    public record ItemRequest(
            @NotNull ItineraryItemType itemType,
            Long catalogItemId,
            LocalDate serviceDate,
            String cityName,
            @NotBlank String description,
            @Min(1) int quantity,
            @NotBlank String supplierCurrency,
            @NotNull @DecimalMin("0.00") BigDecimal supplierUnitPrice,
            @Min(1) Integer roomCount,
            @Min(1) Integer passengerCount,
            String pickupLocation,
            String dropoffLocation,
            LocalTime pickupTime,
            LocalTime serviceEndTime,
            String couponCode,
            @DecimalMin("0.00") BigDecimal discountAmount,
            String cancellationPolicy,
            Long sourceItemId
    ) {
    }

    public record CreateItineraryRequest(
            @NotNull Long clientId,
            @NotBlank String title,
            LocalDate travelStartDate,
            LocalDate travelEndDate,
            @NotBlank String quoteCurrency,
            @NotNull @DecimalMin("0.000001") BigDecimal exchangeRateToQuote,
            String notes,
            @NotEmpty @Valid List<ItemRequest> items
    ) {
    }

    public record CreateVersionRequest(
            @NotNull @DecimalMin("0.000001") BigDecimal exchangeRateToQuote,
            String notes,
            @NotEmpty @Valid List<ItemRequest> items
    ) {
    }

    public record UpdatePaymentStatusRequest(@NotNull ItineraryStatus status) {
    }

    public record SelectVersionRequest(@NotNull Long versionId) {
    }

    public record ItemConfirmationRequest(String finalConfirmationCode) {
    }

    public record ItemSupplierStatusRequest(
            @NotNull SupplierItemStatus status,
            String confirmationCode,
            String note
    ) {
    }

    public record EmailVersionRequest(
            @NotEmpty List<@Email String> recipients,
            String subject,
            String message
    ) {
    }

    public record ItemResponse(
            Long id,
            ItineraryItemType itemType,
            Long catalogItemId,
            LocalDate serviceDate,
            String cityName,
            String description,
            int quantity,
            String supplierCurrency,
            BigDecimal supplierUnitPrice,
            BigDecimal supplierTotal,
            String quoteCurrency,
            BigDecimal exchangeRateToQuote,
            BigDecimal sellingTotal,
            Integer roomCount,
            Integer passengerCount,
            String pickupLocation,
            String dropoffLocation,
            LocalTime pickupTime,
            LocalTime serviceEndTime,
            String couponCode,
            BigDecimal discountAmount,
            String cancellationPolicy,
            String finalConfirmationCode,
            SupplierItemStatus supplierStatus,
            String supplierConfirmationNote,
            Instant supplierUpdatedAt
    ) {
        static ItemResponse from(ItineraryItem item) {
            return from(item, false);
        }

        static ItemResponse from(ItineraryItem item, boolean hideSupplier) {
            BigDecimal visibleUnitPrice = hideSupplier
                    ? item.getSellingTotal().divide(BigDecimal.valueOf(Math.max(1, item.getQuantity())), 2, java.math.RoundingMode.HALF_UP)
                    : item.getSupplierUnitPrice();
            BigDecimal visibleTotal = hideSupplier ? item.getSellingTotal() : item.getSupplierTotal();
            return new ItemResponse(
                    item.getId(),
                    item.getItemType(),
                    item.getCatalogItemId(),
                    item.getServiceDate(),
                    item.getCityName(),
                    item.getDescription(),
                    item.getQuantity(),
                    hideSupplier ? item.getQuoteCurrency() : item.getSupplierCurrency(),
                    visibleUnitPrice,
                    visibleTotal,
                    item.getQuoteCurrency(),
                    item.getExchangeRateToQuote(),
                    item.getSellingTotal(),
                    item.getRoomCount(),
                    item.getPassengerCount(),
                    item.getPickupLocation(),
                    item.getDropoffLocation(),
                    item.getPickupTime(),
                    item.getServiceEndTime(),
                    item.getCouponCode(),
                    item.getDiscountAmount(),
                    item.getCancellationPolicy(),
                    item.getFinalConfirmationCode(),
                    item.getSupplierStatus(),
                    item.getSupplierConfirmationNote(),
                    item.getSupplierUpdatedAt()
            );
        }
    }

    public record VersionResponse(
            Long id,
            int versionNumber,
            String notes,
            BigDecimal agentMarginPercent,
            BigDecimal exchangeRateToQuote,
            BigDecimal supplierTotal,
            BigDecimal sellingTotal,
            UserDtos.UserResponse createdBy,
            Instant createdAt,
            List<ItemResponse> items,
            boolean allItemsConfirmed,
            long pendingItemCount,
            long problemItemCount
    ) {
        static VersionResponse from(ItineraryVersion version) {
            return from(version, false);
        }

        static VersionResponse from(ItineraryVersion version, boolean hideSupplier) {
            List<ItemResponse> itemResponses = version.getItems().stream().map(item -> ItemResponse.from(item, hideSupplier)).toList();
            return new VersionResponse(
                    version.getId(),
                    version.getVersionNumber(),
                    version.getNotes(),
                    hideSupplier ? BigDecimal.ZERO : version.getAgentMarginPercent(),
                    version.getExchangeRateToQuote(),
                    hideSupplier ? version.getSellingTotal() : version.getSupplierTotal(),
                    version.getSellingTotal(),
                    UserDtos.UserResponse.from(version.getCreatedBy()),
                    version.getCreatedAt(),
                    itemResponses,
                    !version.getItems().isEmpty() && version.getItems().stream().allMatch(item -> item.getSupplierStatus() == SupplierItemStatus.CONFIRMED),
                    version.getItems().stream().filter(item -> item.getSupplierStatus() == SupplierItemStatus.REQUESTED).count(),
                    version.getItems().stream().filter(item -> item.getSupplierStatus() == SupplierItemStatus.REJECTED || item.getSupplierStatus() == SupplierItemStatus.UNAVAILABLE).count()
            );
        }
    }

    public record ItinerarySummaryResponse(
            Long id,
            ClientDtos.ClientResponse client,
            UserDtos.UserResponse agent,
            String title,
            ItineraryStatus status,
            LocalDate travelStartDate,
            LocalDate travelEndDate,
            String quoteCurrency,
            Long selectedVersionId
    ) {
        static ItinerarySummaryResponse from(Itinerary itinerary) {
            return new ItinerarySummaryResponse(
                    itinerary.getId(),
                    ClientDtos.ClientResponse.from(itinerary.getClient()),
                    UserDtos.UserResponse.from(itinerary.getAgent()),
                    itinerary.getTitle(),
                    itinerary.getStatus(),
                    itinerary.getTravelStartDate(),
                    itinerary.getTravelEndDate(),
                    itinerary.getQuoteCurrency(),
                    itinerary.getSelectedVersion() == null ? null : itinerary.getSelectedVersion().getId()
            );
        }
    }

    public record ItineraryDetailResponse(
            Long id,
            ClientDtos.ClientResponse client,
            UserDtos.UserResponse agent,
            String title,
            ItineraryStatus status,
            LocalDate travelStartDate,
            LocalDate travelEndDate,
            String quoteCurrency,
            Long selectedVersionId,
            List<VersionResponse> versions
    ) {
        static ItineraryDetailResponse from(Itinerary itinerary) {
            return from(itinerary, false);
        }

        static ItineraryDetailResponse from(Itinerary itinerary, boolean hideSupplier) {
            return new ItineraryDetailResponse(
                    itinerary.getId(),
                    ClientDtos.ClientResponse.from(itinerary.getClient()),
                    UserDtos.UserResponse.from(itinerary.getAgent()),
                    itinerary.getTitle(),
                    itinerary.getStatus(),
                    itinerary.getTravelStartDate(),
                    itinerary.getTravelEndDate(),
                    itinerary.getQuoteCurrency(),
                    itinerary.getSelectedVersion() == null ? null : itinerary.getSelectedVersion().getId(),
                    itinerary.getVersions().stream()
                            .sorted((a, b) -> Integer.compare(b.getVersionNumber(), a.getVersionNumber()))
                            .map(version -> VersionResponse.from(version, hideSupplier))
                            .toList()
            );
        }
    }

    public record EmailLogResponse(
            Long id,
            Long itineraryVersionId,
            String recipient,
            String subject,
            EmailStatus status,
            String errorMessage,
            Instant sentAt
    ) {
        static EmailLogResponse from(EmailLog log) {
            return new EmailLogResponse(
                    log.getId(),
                    log.getItineraryVersion().getId(),
                    log.getRecipient(),
                    log.getSubject(),
                    log.getStatus(),
                    log.getErrorMessage(),
                    log.getSentAt()
            );
        }
    }
}
