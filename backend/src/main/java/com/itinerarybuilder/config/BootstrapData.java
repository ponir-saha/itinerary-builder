package com.itinerarybuilder.config;

import com.itinerarybuilder.client.Client;
import com.itinerarybuilder.client.ClientRepository;
import com.itinerarybuilder.catalog.CatalogSeedService;
import com.itinerarybuilder.user.AppUser;
import com.itinerarybuilder.user.AppUserRepository;
import com.itinerarybuilder.user.UserRole;
import java.math.BigDecimal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import jakarta.transaction.Transactional;

@Component
public class BootstrapData implements ApplicationRunner {
    private final AppUserRepository users;
    private final ClientRepository clients;
    private final CatalogSeedService catalogSeedService;
    private final PasswordEncoder passwordEncoder;
    private final String superAdminEmail;
    private final String superAdminPassword;
    private final String agentOnePassword;
    private final String agentTwoPassword;

    public BootstrapData(
            AppUserRepository users,
            ClientRepository clients,
            CatalogSeedService catalogSeedService,
            PasswordEncoder passwordEncoder,
            @Value("${app.bootstrap.super-admin-email}") String superAdminEmail,
            @Value("${app.bootstrap.super-admin-password}") String superAdminPassword,
            @Value("${app.bootstrap.agent-one-password}") String agentOnePassword,
            @Value("${app.bootstrap.agent-two-password}") String agentTwoPassword
    ) {
        this.users = users;
        this.clients = clients;
        this.catalogSeedService = catalogSeedService;
        this.passwordEncoder = passwordEncoder;
        this.superAdminEmail = superAdminEmail;
        this.superAdminPassword = superAdminPassword;
        this.agentOnePassword = agentOnePassword;
        this.agentTwoPassword = agentTwoPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        restoreDemoData();
    }

    @Transactional
    public void restoreDemoData() {
        ensureSuperAdmin();
        AppUser agentOne = ensureAgent("Agent One", "agent1@itinerary.local", agentOnePassword, new BigDecimal("10.00"));
        AppUser agentTwo = ensureAgent("Agent Two", "agent2@itinerary.local", agentTwoPassword, new BigDecimal("12.00"));
        ensureClient("Demo Bangkok Phuket Client", "+8801700001001", "DEMO-P1001", "client1@example.com", agentOne);
        ensureClient("Demo Chiang Mai Client", "+8801700001002", "DEMO-P1002", "client2@example.com", agentTwo);
        catalogSeedService.ensureThailandDemoInventory();
    }

    private void ensureSuperAdmin() {
        String email = superAdminEmail.trim().toLowerCase();
        if (users.existsByEmail(email)) {
            AppUser existing = users.findByEmail(email).orElseThrow();
            existing.setRole(UserRole.SUPER_ADMIN);
            existing.setActive(true);
            users.save(existing);
            return;
        }
        AppUser user = new AppUser();
        user.setFullName("Super Admin");
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(superAdminPassword));
        user.setRole(UserRole.SUPER_ADMIN);
        user.setAgentMarginPercent(BigDecimal.ZERO);
        user.setActive(true);
        users.save(user);
    }

    private AppUser ensureAgent(String fullName, String email, String password, BigDecimal marginPercent) {
        String normalizedEmail = email.trim().toLowerCase();
        if (users.existsByEmail(normalizedEmail)) {
            AppUser existing = users.findByEmail(normalizedEmail).orElseThrow();
            if (existing.getRole() == UserRole.AGENT) {
                existing.setActive(true);
                if (existing.getAgentMarginPercent() == null) {
                    existing.setAgentMarginPercent(marginPercent);
                }
                users.save(existing);
            }
            return existing;
        }
        AppUser user = new AppUser();
        user.setFullName(fullName);
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole(UserRole.AGENT);
        user.setAgentMarginPercent(marginPercent);
        user.setActive(true);
        return users.save(user);
    }

    private void ensureClient(String fullName, String phone, String passportNumber, String email, AppUser agent) {
        if (clients.existsByPassportNumber(passportNumber)) {
            return;
        }
        Client client = new Client();
        client.setFullName(fullName);
        client.setPhone(phone);
        client.setPassportNumber(passportNumber);
        client.setEmail(email);
        client.setCreatedByAgent(agent);
        clients.save(client);
    }
}
