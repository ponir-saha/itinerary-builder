package com.itinerarybuilder.config;

import com.itinerarybuilder.catalog.CatalogSeedService;
import com.itinerarybuilder.client.ClientRepository;
import com.itinerarybuilder.user.AppUserRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/system/demo-data")
@PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'ADMIN')")
public class DemoDataController {
    private final BootstrapData bootstrapData;
    private final CatalogSeedService catalogSeedService;
    private final AppUserRepository users;
    private final ClientRepository clients;

    public DemoDataController(
            BootstrapData bootstrapData,
            CatalogSeedService catalogSeedService,
            AppUserRepository users,
            ClientRepository clients
    ) {
        this.bootstrapData = bootstrapData;
        this.catalogSeedService = catalogSeedService;
        this.users = users;
        this.clients = clients;
    }

    @GetMapping("/status")
    public DemoDataStatus status() {
        return snapshot(false);
    }

    @PostMapping("/restore")
    @PreAuthorize("hasAuthority('SUPER_ADMIN')")
    public DemoDataStatus restore() {
        bootstrapData.restoreDemoData();
        return snapshot(true);
    }

    private DemoDataStatus snapshot(boolean restored) {
        CatalogSeedService.InventoryCounts inventory = catalogSeedService.inventoryCounts();
        return new DemoDataStatus(
                restored,
                users.count(),
                clients.count(),
                inventory.countries(),
                inventory.cities(),
                inventory.hotels(),
                inventory.tours(),
                inventory.transports()
        );
    }

    public record DemoDataStatus(
            boolean restored,
            long users,
            long clients,
            long countries,
            long cities,
            long hotels,
            long tours,
            long transports
    ) {
    }
}
