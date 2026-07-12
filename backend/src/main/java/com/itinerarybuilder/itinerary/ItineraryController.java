package com.itinerarybuilder.itinerary;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/itineraries")
@PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'ADMIN', 'AGENT')")
public class ItineraryController {
    private final ItineraryService itineraryService;
    private final ItineraryMailService mailService;
    private final PdfService pdfService;

    public ItineraryController(ItineraryService itineraryService, ItineraryMailService mailService, PdfService pdfService) {
        this.itineraryService = itineraryService;
        this.mailService = mailService;
        this.pdfService = pdfService;
    }

    @GetMapping
    public List<ItineraryDtos.ItinerarySummaryResponse> list() {
        return itineraryService.list();
    }

    @GetMapping("/{id}")
    public ItineraryDtos.ItineraryDetailResponse get(@PathVariable Long id) {
        return itineraryService.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('AGENT')")
    public ItineraryDtos.ItineraryDetailResponse create(@Valid @RequestBody ItineraryDtos.CreateItineraryRequest request) {
        return itineraryService.create(request);
    }

    @PostMapping("/{id}/versions")
    @PreAuthorize("hasAuthority('AGENT')")
    public ItineraryDtos.ItineraryDetailResponse addVersion(
            @PathVariable Long id,
            @Valid @RequestBody ItineraryDtos.CreateVersionRequest request
    ) {
        return itineraryService.addVersion(id, request);
    }

    @PatchMapping("/{id}/selected-version")
    @PreAuthorize("hasAuthority('AGENT')")
    public ItineraryDtos.ItineraryDetailResponse selectVersion(
            @PathVariable Long id,
            @Valid @RequestBody ItineraryDtos.SelectVersionRequest request
    ) {
        return itineraryService.selectVersionForPayment(id, request.versionId());
    }

    @PatchMapping("/items/{itemId}/confirmation-code")
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'ADMIN')")
    public ItineraryDtos.ItineraryDetailResponse confirmationCode(
            @PathVariable Long itemId,
            @RequestBody ItineraryDtos.ItemConfirmationRequest request
    ) {
        return itineraryService.updateItemConfirmationCode(itemId, request.finalConfirmationCode());
    }

    @PatchMapping("/items/{itemId}/supplier-status")
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'ADMIN')")
    public ItineraryDtos.ItineraryDetailResponse supplierStatus(
            @PathVariable Long itemId,
            @Valid @RequestBody ItineraryDtos.ItemSupplierStatusRequest request
    ) {
        return itineraryService.updateSupplierStatus(itemId, request);
    }

    @GetMapping("/{id}/emails")
    public List<ItineraryDtos.EmailLogResponse> emailLogs(@PathVariable Long id) {
        itineraryService.get(id);
        return mailService.logs(id);
    }

    @GetMapping("/{id}/versions/{versionId}/pdf")
    public ResponseEntity<byte[]> pdf(@PathVariable Long id, @PathVariable Long versionId) {
        ItineraryVersion version = itineraryService.requireVersion(versionId);
        byte[] pdf = pdfService.itineraryPdf(version);
        return pdfResponse(id, version, "itinerary", pdf);
    }

    @GetMapping("/{id}/versions/{versionId}/voucher")
    public ResponseEntity<byte[]> voucher(@PathVariable Long id, @PathVariable Long versionId) {
        ItineraryVersion version = itineraryService.requireVersion(versionId);
        byte[] pdf = pdfService.voucherPdf(version);
        return pdfResponse(id, version, "voucher", pdf);
    }

    @GetMapping("/{id}/versions/{versionId}/invoice")
    public ResponseEntity<byte[]> invoice(@PathVariable Long id, @PathVariable Long versionId) {
        ItineraryVersion version = itineraryService.requireVersion(versionId);
        byte[] pdf = pdfService.invoicePdf(version);
        return pdfResponse(id, version, "invoice", pdf);
    }

    private ResponseEntity<byte[]> pdfResponse(Long itineraryId, ItineraryVersion version, String documentType, byte[] pdf) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(documentType + "-" + itineraryId + "-v" + version.getVersionNumber() + ".pdf")
                        .build()
                        .toString())
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @PostMapping("/{id}/versions/{versionId}/email")
    public List<ItineraryDtos.EmailLogResponse> email(
            @PathVariable Long id,
            @PathVariable Long versionId,
            @Valid @RequestBody ItineraryDtos.EmailVersionRequest request
    ) {
        itineraryService.get(id);
        ItineraryVersion version = itineraryService.requireVersion(versionId);
        return mailService.send(version, request);
    }
}
