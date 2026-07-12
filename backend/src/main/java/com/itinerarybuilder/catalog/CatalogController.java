package com.itinerarybuilder.catalog;

import com.itinerarybuilder.change.ChangeAction;
import com.itinerarybuilder.change.ChangeRequestDtos;
import com.itinerarybuilder.change.ChangeRequestService;
import com.itinerarybuilder.security.CurrentUserService;
import com.itinerarybuilder.user.AppUser;
import com.itinerarybuilder.user.UserRole;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/catalog")
public class CatalogController {
    private final CatalogService catalogService;
    private final ChangeRequestService changeRequestService;
    private final CurrentUserService currentUserService;

    public CatalogController(
            CatalogService catalogService,
            ChangeRequestService changeRequestService,
            CurrentUserService currentUserService
    ) {
        this.catalogService = catalogService;
        this.changeRequestService = changeRequestService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/countries")
    public List<CatalogDtos.CountryResponse> countries() {
        return catalogService.countries();
    }

    @PostMapping("/countries")
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public CatalogDtos.CountryResponse createCountry(@Valid @RequestBody CatalogDtos.CountryRequest request) {
        return catalogService.createCountry(request);
    }

    @PutMapping("/countries/{id}")
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'ADMIN')")
    public Object updateCountry(@PathVariable Long id, @Valid @RequestBody CatalogDtos.CountryRequest request) {
        return superAdminOrChangeRequest("COUNTRY", id, ChangeAction.UPDATE, request, () -> catalogService.updateCountry(id, request));
    }

    @DeleteMapping("/countries/{id}")
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'ADMIN')")
    public Object deleteCountry(@PathVariable Long id) {
        return superAdminOrChangeRequest("COUNTRY", id, ChangeAction.DELETE, null, () -> catalogService.deleteCountry(id));
    }

    @GetMapping("/cities")
    public List<CatalogDtos.CityResponse> cities(@RequestParam(required = false) Long countryId) {
        return catalogService.cities(countryId);
    }

    @PostMapping("/cities")
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public CatalogDtos.CityResponse createCity(@Valid @RequestBody CatalogDtos.CityRequest request) {
        return catalogService.createCity(request);
    }

    @PutMapping("/cities/{id}")
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'ADMIN')")
    public Object updateCity(@PathVariable Long id, @Valid @RequestBody CatalogDtos.CityRequest request) {
        return superAdminOrChangeRequest("CITY", id, ChangeAction.UPDATE, request, () -> catalogService.updateCity(id, request));
    }

    @DeleteMapping("/cities/{id}")
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'ADMIN')")
    public Object deleteCity(@PathVariable Long id) {
        return superAdminOrChangeRequest("CITY", id, ChangeAction.DELETE, null, () -> catalogService.deleteCity(id));
    }

    @GetMapping("/hotels")
    public List<CatalogDtos.HotelResponse> hotels(
            @RequestParam(required = false) Long cityId,
            @RequestParam(required = false) Integer starRating
    ) {
        return catalogService.hotels(cityId, starRating);
    }

    @PostMapping("/hotels")
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public CatalogDtos.HotelResponse createHotel(@Valid @RequestBody CatalogDtos.HotelRequest request) {
        return catalogService.createHotel(request);
    }

    @PutMapping("/hotels/{id}")
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'ADMIN')")
    public Object updateHotel(@PathVariable Long id, @Valid @RequestBody CatalogDtos.HotelRequest request) {
        return superAdminOrChangeRequest("HOTEL", id, ChangeAction.UPDATE, request, () -> catalogService.updateHotel(id, request));
    }

    @DeleteMapping("/hotels/{id}")
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'ADMIN')")
    public Object deleteHotel(@PathVariable Long id) {
        return superAdminOrChangeRequest("HOTEL", id, ChangeAction.DELETE, null, () -> catalogService.deleteHotel(id));
    }

    @GetMapping("/tours")
    public List<CatalogDtos.TourResponse> tours(@RequestParam(required = false) Long cityId) {
        return catalogService.tours(cityId);
    }

    @PostMapping("/tours")
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public CatalogDtos.TourResponse createTour(@Valid @RequestBody CatalogDtos.TourRequest request) {
        return catalogService.createTour(request);
    }

    @PutMapping("/tours/{id}")
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'ADMIN')")
    public Object updateTour(@PathVariable Long id, @Valid @RequestBody CatalogDtos.TourRequest request) {
        return superAdminOrChangeRequest("TOUR", id, ChangeAction.UPDATE, request, () -> catalogService.updateTour(id, request));
    }

    @DeleteMapping("/tours/{id}")
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'ADMIN')")
    public Object deleteTour(@PathVariable Long id) {
        return superAdminOrChangeRequest("TOUR", id, ChangeAction.DELETE, null, () -> catalogService.deleteTour(id));
    }

    @GetMapping("/transports")
    public List<CatalogDtos.TransportResponse> transports(@RequestParam(required = false) Long cityId) {
        return catalogService.transports(cityId);
    }

    @PostMapping("/transports")
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public CatalogDtos.TransportResponse createTransport(@Valid @RequestBody CatalogDtos.TransportRequest request) {
        return catalogService.createTransport(request);
    }

    @PutMapping("/transports/{id}")
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'ADMIN')")
    public Object updateTransport(@PathVariable Long id, @Valid @RequestBody CatalogDtos.TransportRequest request) {
        return superAdminOrChangeRequest("TRANSPORT", id, ChangeAction.UPDATE, request, () -> catalogService.updateTransport(id, request));
    }

    @DeleteMapping("/transports/{id}")
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'ADMIN')")
    public Object deleteTransport(@PathVariable Long id) {
        return superAdminOrChangeRequest("TRANSPORT", id, ChangeAction.DELETE, null, () -> catalogService.deleteTransport(id));
    }

    private Object superAdminOrChangeRequest(String entityType, Long entityId, ChangeAction action, Object payload, CatalogMutation mutation) {
        AppUser user = currentUserService.requireUser();
        if (user.getRole() == UserRole.SUPER_ADMIN) {
            return mutation.apply();
        }
        return ChangeRequestDtos.ChangeRequestResponse.from(changeRequestService.create(
                user,
                entityType,
                entityId,
                action,
                payload,
                "Admin requested catalog " + action.name().toLowerCase()
        ));
    }

    @FunctionalInterface
    private interface CatalogMutation {
        Object apply();
    }
}
