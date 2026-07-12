package com.itinerarybuilder.itinerary;

import com.itinerarybuilder.client.Client;
import com.itinerarybuilder.client.ClientService;
import com.itinerarybuilder.common.ApiException;
import com.itinerarybuilder.security.CurrentUserService;
import com.itinerarybuilder.user.AppUser;
import com.itinerarybuilder.user.UserRole;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class ItineraryService {
    private static final String THB = "THB";
    private static final BigDecimal THB_EXCHANGE_RATE = BigDecimal.ONE;

    private final ItineraryRepository itineraries;
    private final ItineraryVersionRepository versions;
    private final ItineraryItemRepository items;
    private final ClientService clientService;
    private final CurrentUserService currentUserService;
    private final PricingService pricingService;

    public ItineraryService(
            ItineraryRepository itineraries,
            ItineraryVersionRepository versions,
            ItineraryItemRepository items,
            ClientService clientService,
            CurrentUserService currentUserService,
            PricingService pricingService
    ) {
        this.itineraries = itineraries;
        this.versions = versions;
        this.items = items;
        this.clientService = clientService;
        this.currentUserService = currentUserService;
        this.pricingService = pricingService;
    }

    @Transactional
    public List<ItineraryDtos.ItinerarySummaryResponse> list() {
        AppUser user = currentUserService.requireUser();
        List<Itinerary> result = user.getRole() == UserRole.AGENT
                ? itineraries.findByAgentIdOrderByUpdatedAtDesc(user.getId())
                : itineraries.findAllByOrderByUpdatedAtDesc();
        return result.stream().map(ItineraryDtos.ItinerarySummaryResponse::from).toList();
    }

    @Transactional
    public ItineraryDtos.ItineraryDetailResponse get(Long id) {
        Itinerary itinerary = requireDetailed(id);
        enforceCanRead(itinerary);
        return ItineraryDtos.ItineraryDetailResponse.from(itinerary, currentUserService.requireUser().getRole() == UserRole.AGENT);
    }

    @Transactional
    public ItineraryDtos.ItineraryDetailResponse create(ItineraryDtos.CreateItineraryRequest request) {
        AppUser agent = currentUserService.requireUser();
        if (agent.getRole() != UserRole.AGENT) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only agents can create client itineraries.");
        }
        Client client = clientService.require(request.clientId());
        Itinerary itinerary = new Itinerary();
        itinerary.setAgent(agent);
        itinerary.setClient(client);
        itinerary.setTitle(request.title());
        itinerary.setStatus(ItineraryStatus.QUOTED);
        itinerary.setTravelStartDate(request.travelStartDate());
        itinerary.setTravelEndDate(request.travelEndDate());
        itinerary.setQuoteCurrency(THB);
        itineraries.save(itinerary);
        ItineraryVersion version = buildVersion(
                itinerary,
                1,
                request.notes(),
                THB_EXCHANGE_RATE,
                request.items(),
                agent
        );
        versions.save(version);
        itinerary.getVersions().add(version);
        refreshSupplierStatus(itinerary);
        return ItineraryDtos.ItineraryDetailResponse.from(itinerary, true);
    }

    @Transactional
    public ItineraryDtos.ItineraryDetailResponse addVersion(Long itineraryId, ItineraryDtos.CreateVersionRequest request) {
        Itinerary itinerary = requireDetailed(itineraryId);
        enforceCanWrite(itinerary);
        if (List.of(ItineraryStatus.PAID, ItineraryStatus.CANCELLED, ItineraryStatus.REFUNDED).contains(itinerary.getStatus())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Paid, cancelled, and refunded itineraries cannot receive new quote versions.");
        }
        AppUser current = currentUserService.requireUser();
        int nextVersion = versions.maxVersionNumber(itineraryId) + 1;
        ItineraryVersion version = buildVersion(
                itinerary,
                nextVersion,
                request.notes(),
                THB_EXCHANGE_RATE,
                request.items(),
                current
        );
        versions.save(version);
        itinerary.getVersions().add(version);
        return ItineraryDtos.ItineraryDetailResponse.from(itinerary, true);
    }

    @Transactional
    public ItineraryDtos.ItineraryDetailResponse updateStatus(Long itineraryId, ItineraryStatus status) {
        Itinerary itinerary = requireDetailed(itineraryId);
        if (status == ItineraryStatus.CONFIRMED && !allItemsConfirmed(activeVersion(itinerary))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Every itinerary item must be supplier confirmed before the itinerary can be confirmed.");
        }
        itinerary.setStatus(status);
        return ItineraryDtos.ItineraryDetailResponse.from(itinerary, currentUserService.requireUser().getRole() == UserRole.AGENT);
    }

    @Transactional
    public ItineraryDtos.ItineraryDetailResponse selectVersionForPayment(Long itineraryId, Long versionId) {
        Itinerary itinerary = requireDetailed(itineraryId);
        enforceCanWrite(itinerary);
        if (List.of(ItineraryStatus.PAID, ItineraryStatus.CANCELLED, ItineraryStatus.REFUNDED).contains(itinerary.getStatus())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Final version cannot be changed after payment, cancellation, or refund.");
        }
        ItineraryVersion selected = itinerary.getVersions().stream()
                .filter(version -> version.getId().equals(versionId))
                .findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Selected version does not belong to this itinerary."));
        itinerary.setSelectedVersion(selected);
        refreshSupplierStatus(itinerary);
        return ItineraryDtos.ItineraryDetailResponse.from(itinerary, true);
    }

    @Transactional
    public ItineraryDtos.ItineraryDetailResponse updateItemConfirmationCode(Long itemId, String finalConfirmationCode) {
        SupplierItemStatus status = clean(finalConfirmationCode) == null
                ? SupplierItemStatus.REQUESTED
                : SupplierItemStatus.CONFIRMED;
        return updateSupplierStatus(itemId, new ItineraryDtos.ItemSupplierStatusRequest(status, finalConfirmationCode, null));
    }

    @Transactional
    public ItineraryDtos.ItineraryDetailResponse updateSupplierStatus(
            Long itemId,
            ItineraryDtos.ItemSupplierStatusRequest request
    ) {
        AppUser user = currentUserService.requireUser();
        if (user.getRole() == UserRole.AGENT) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only admin users can update supplier item status.");
        }
        ItineraryItem item = items.findDetailedById(itemId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Itinerary item not found."));
        String code = clean(request.confirmationCode());
        String note = clean(request.note());
        if (request.status() == SupplierItemStatus.CONFIRMED && code == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A supplier confirmation code is required for confirmed items.");
        }
        item.setSupplierStatus(request.status());
        item.setFinalConfirmationCode(request.status() == SupplierItemStatus.CONFIRMED ? code : null);
        item.setSupplierConfirmationNote(note);
        item.setSupplierUpdatedAt(Instant.now());
        Itinerary itinerary = item.getVersion().getItinerary();
        refreshSupplierStatus(itinerary);
        return ItineraryDtos.ItineraryDetailResponse.from(itinerary, false);
    }

    public ItineraryVersion requireVersion(Long versionId) {
        ItineraryVersion version = versions.findDetailedById(versionId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Itinerary version not found."));
        enforceCanRead(version.getItinerary());
        return version;
    }

    private ItineraryVersion buildVersion(
            Itinerary itinerary,
            int versionNumber,
            String notes,
            BigDecimal exchangeRateToQuote,
            List<ItineraryDtos.ItemRequest> items,
            AppUser createdBy
    ) {
        BigDecimal margin = itinerary.getAgent().getAgentMarginPercent() == null
                ? BigDecimal.ZERO
                : itinerary.getAgent().getAgentMarginPercent();
        List<ItineraryDtos.ItemRequest> effectiveItems = items.stream()
                .map(request -> effectiveRequest(request, itinerary, createdBy))
                .toList();
        PricingService.PriceTotals totals = pricingService.totals(effectiveItems, exchangeRateToQuote, margin);

        ItineraryVersion version = new ItineraryVersion();
        version.setItinerary(itinerary);
        version.setVersionNumber(versionNumber);
        version.setNotes(notes);
        version.setAgentMarginPercent(margin);
        version.setExchangeRateToQuote(exchangeRateToQuote);
        version.setSupplierTotal(totals.supplierTotal());
        version.setSellingTotal(totals.sellingTotal());
        version.setCreatedBy(createdBy);

        for (int index = 0; index < effectiveItems.size(); index++) {
            ItineraryDtos.ItemRequest originalRequest = items.get(index);
            ItineraryDtos.ItemRequest itemRequest = effectiveItems.get(index);
            ItineraryItem item = new ItineraryItem();
            item.setVersion(version);
            item.setItemType(itemRequest.itemType());
            item.setCatalogItemId(itemRequest.catalogItemId());
            item.setServiceDate(itemRequest.serviceDate());
            item.setCityName(itemRequest.cityName());
            item.setDescription(itemRequest.description());
            item.setQuantity(itemRequest.quantity());
            item.setSupplierCurrency(THB);
            item.setSupplierUnitPrice(itemRequest.supplierUnitPrice());
            item.setSupplierTotal(pricingService.supplierTotal(itemRequest.supplierUnitPrice(), itemRequest.quantity()));
            item.setQuoteCurrency(itinerary.getQuoteCurrency());
            item.setExchangeRateToQuote(exchangeRateToQuote);
            item.setSellingTotal(pricingService.sellingTotal(itemRequest.supplierUnitPrice(), itemRequest.quantity(), exchangeRateToQuote, margin, itemRequest.discountAmount()));
            item.setRoomCount(itemRequest.roomCount());
            item.setPassengerCount(itemRequest.passengerCount());
            item.setPickupLocation(itemRequest.pickupLocation());
            item.setDropoffLocation(itemRequest.dropoffLocation());
            item.setPickupTime(itemRequest.pickupTime());
            item.setServiceEndTime(itemRequest.serviceEndTime());
            item.setCouponCode(itemRequest.couponCode());
            item.setDiscountAmount(itemRequest.discountAmount() == null ? BigDecimal.ZERO : itemRequest.discountAmount());
            item.setCancellationPolicy(itemRequest.cancellationPolicy());
            copySupplierResultIfUnchanged(item, originalRequest, itinerary, createdBy);
            version.getItems().add(item);
        }
        return version;
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private void copySupplierResultIfUnchanged(
            ItineraryItem target,
            ItineraryDtos.ItemRequest request,
            Itinerary itinerary,
            AppUser createdBy
    ) {
        ItineraryItem source = sourceItem(request, itinerary);
        if (source == null || !sameServiceSnapshot(source, request, createdBy)) {
            return;
        }
        target.setSupplierStatus(source.getSupplierStatus());
        target.setFinalConfirmationCode(source.getFinalConfirmationCode());
        target.setSupplierConfirmationNote(source.getSupplierConfirmationNote());
        target.setSupplierUpdatedAt(source.getSupplierUpdatedAt());
    }

    private ItineraryDtos.ItemRequest effectiveRequest(
            ItineraryDtos.ItemRequest request,
            Itinerary itinerary,
            AppUser createdBy
    ) {
        ItineraryItem source = sourceItem(request, itinerary);
        if (source == null || createdBy.getRole() != UserRole.AGENT) {
            return request;
        }
        BigDecimal effectivePrice = sameServiceSnapshot(source, request, createdBy)
                ? source.getSupplierUnitPrice()
                : supplierPriceFromVisibleAgentPrice(request, itinerary.getAgent().getAgentMarginPercent());
        return new ItineraryDtos.ItemRequest(
                request.itemType(),
                request.catalogItemId(),
                request.serviceDate(),
                request.cityName(),
                request.description(),
                request.quantity(),
                request.supplierCurrency(),
                effectivePrice,
                request.roomCount(),
                request.passengerCount(),
                request.pickupLocation(),
                request.dropoffLocation(),
                request.pickupTime(),
                request.serviceEndTime(),
                request.couponCode(),
                request.discountAmount(),
                request.cancellationPolicy(),
                request.sourceItemId()
        );
    }

    private BigDecimal supplierPriceFromVisibleAgentPrice(
            ItineraryDtos.ItemRequest request,
            BigDecimal marginPercent
    ) {
        BigDecimal marginMultiplier = BigDecimal.ONE.add(
                (marginPercent == null ? BigDecimal.ZERO : marginPercent).movePointLeft(2)
        );
        BigDecimal discountPerUnit = (request.discountAmount() == null ? BigDecimal.ZERO : request.discountAmount())
                .divide(BigDecimal.valueOf(Math.max(1, request.quantity())), 6, java.math.RoundingMode.HALF_UP);
        return request.supplierUnitPrice()
                .add(discountPerUnit)
                .divide(marginMultiplier, 6, java.math.RoundingMode.HALF_UP);
    }

    private ItineraryItem sourceItem(ItineraryDtos.ItemRequest request, Itinerary itinerary) {
        if (request.sourceItemId() == null) {
            return null;
        }
        return itinerary.getVersions().stream()
                .flatMap(version -> version.getItems().stream())
                .filter(candidate -> candidate.getId().equals(request.sourceItemId()))
                .findFirst()
                .orElse(null);
    }

    private boolean sameServiceSnapshot(ItineraryItem source, ItineraryDtos.ItemRequest request, AppUser createdBy) {
        BigDecimal expectedVisibleUnitPrice = source.getSellingTotal()
                .divide(BigDecimal.valueOf(Math.max(1, source.getQuantity())), 2, java.math.RoundingMode.HALF_UP);
        boolean samePrice = createdBy.getRole() == UserRole.AGENT
                ? request.supplierUnitPrice().compareTo(expectedVisibleUnitPrice) == 0
                : request.supplierUnitPrice().compareTo(source.getSupplierUnitPrice()) == 0;
        return source.getItemType() == request.itemType()
                && Objects.equals(source.getCatalogItemId(), request.catalogItemId())
                && Objects.equals(source.getServiceDate(), request.serviceDate())
                && Objects.equals(source.getCityName(), request.cityName())
                && Objects.equals(source.getDescription(), request.description())
                && source.getQuantity() == request.quantity()
                && samePrice
                && Objects.equals(source.getRoomCount(), request.roomCount())
                && Objects.equals(source.getPassengerCount(), request.passengerCount())
                && Objects.equals(source.getPickupLocation(), request.pickupLocation())
                && Objects.equals(source.getDropoffLocation(), request.dropoffLocation())
                && Objects.equals(source.getPickupTime(), request.pickupTime())
                && Objects.equals(source.getServiceEndTime(), request.serviceEndTime())
                && Objects.equals(source.getCouponCode(), request.couponCode())
                && source.getDiscountAmount().compareTo(request.discountAmount() == null ? BigDecimal.ZERO : request.discountAmount()) == 0
                && Objects.equals(source.getCancellationPolicy(), request.cancellationPolicy());
    }

    private void refreshSupplierStatus(Itinerary itinerary) {
        ItineraryVersion activeVersion = activeVersion(itinerary);
        if (activeVersion == null || activeVersion.getItems().isEmpty()) {
            return;
        }
        if (allItemsConfirmed(activeVersion)) {
            if (!List.of(ItineraryStatus.PAID, ItineraryStatus.CANCELLED, ItineraryStatus.REFUNDED).contains(itinerary.getStatus())) {
                itinerary.setStatus(ItineraryStatus.CONFIRMED);
            }
        } else if (itinerary.getStatus() == ItineraryStatus.CONFIRMED) {
            itinerary.setStatus(ItineraryStatus.QUOTED);
        }
    }

    private ItineraryVersion activeVersion(Itinerary itinerary) {
        if (itinerary.getSelectedVersion() != null) {
            return itinerary.getSelectedVersion();
        }
        return itinerary.getVersions().stream()
                .max((left, right) -> Integer.compare(left.getVersionNumber(), right.getVersionNumber()))
                .orElse(null);
    }

    private boolean allItemsConfirmed(ItineraryVersion version) {
        return version != null
                && !version.getItems().isEmpty()
                && version.getItems().stream().allMatch(item -> item.getSupplierStatus() == SupplierItemStatus.CONFIRMED);
    }

    private Itinerary requireDetailed(Long id) {
        return itineraries.findDetailedById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Itinerary not found."));
    }

    private void enforceCanRead(Itinerary itinerary) {
        AppUser user = currentUserService.requireUser();
        if (user.getRole() == UserRole.AGENT && !itinerary.getAgent().getId().equals(user.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Agents can only access their own itineraries.");
        }
    }

    private void enforceCanWrite(Itinerary itinerary) {
        AppUser user = currentUserService.requireUser();
        if (user.getRole() != UserRole.AGENT || !itinerary.getAgent().getId().equals(user.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the assigned agent can change itinerary versions.");
        }
    }
}
