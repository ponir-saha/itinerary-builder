package com.itinerarybuilder.user;

import com.itinerarybuilder.common.ApiException;
import com.itinerarybuilder.security.CurrentUserService;
import jakarta.transaction.Transactional;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.Base64;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class UserService {
    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUserService currentUserService;

    public UserService(AppUserRepository users, PasswordEncoder passwordEncoder, CurrentUserService currentUserService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.currentUserService = currentUserService;
    }

    public List<UserDtos.UserResponse> listAgents() {
        return users.findByRole(UserRole.AGENT).stream().map(UserDtos.UserResponse::from).toList();
    }

    public List<UserDtos.UserResponse> listAdmins() {
        return users.findByRoleIn(List.of(UserRole.ADMIN, UserRole.SUPER_ADMIN)).stream()
                .map(UserDtos.UserResponse::from)
                .toList();
    }

    public UserDtos.UserResponse currentUser() {
        return UserDtos.UserResponse.from(currentUserService.requireUser());
    }

    @Transactional
    public UserDtos.UserResponse updateCurrentAgentBusinessProfile(UserDtos.UpdateAgentBusinessProfileRequest request) {
        AppUser user = currentUserService.requireUser();
        if (user.getRole() != UserRole.AGENT) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only agents can update business profile details.");
        }
        user.setBusinessName(clean(request.businessName()));
        user.setBusinessAddress(clean(request.businessAddress()));
        user.setBusinessPhone(clean(request.businessPhone()));
        user.setCompanyLogoUrl(clean(request.companyLogoUrl()));
        return UserDtos.UserResponse.from(user);
    }

    @Transactional
    public UserDtos.UserResponse uploadCurrentAgentLogo(MultipartFile file) {
        AppUser user = currentUserService.requireUser();
        if (user.getRole() != UserRole.AGENT) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only agents can update business profile details.");
        }
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Choose a logo image to upload.");
        }
        if (file.getSize() > 2 * 1024 * 1024) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Logo image must be 2 MB or less.");
        }
        String contentType = StringUtils.hasText(file.getContentType()) ? file.getContentType() : "application/octet-stream";
        if (!contentType.startsWith("image/")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Logo must be an image file.");
        }
        try {
            String dataUrl = "data:" + contentType + ";base64," + Base64.getEncoder().encodeToString(file.getBytes());
            user.setCompanyLogoUrl(dataUrl);
            return UserDtos.UserResponse.from(user);
        } catch (IOException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Could not read the uploaded logo.");
        }
    }

    @Transactional
    public UserDtos.UserResponse createAgent(UserDtos.CreateUserRequest request) {
        BigDecimal margin = request.agentMarginPercent() == null ? BigDecimal.ZERO : request.agentMarginPercent();
        return UserDtos.UserResponse.from(createUser(request, UserRole.AGENT, margin));
    }

    @Transactional
    public UserDtos.UserResponse createAdmin(UserDtos.CreateUserRequest request) {
        return UserDtos.UserResponse.from(createUser(request, UserRole.ADMIN, null));
    }

    @Transactional
    public UserDtos.UserResponse updateAgentMargin(Long agentId, BigDecimal margin) {
        AppUser agent = requireUser(agentId);
        if (agent.getRole() != UserRole.AGENT) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only agent users can have an agent margin.");
        }
        agent.setAgentMarginPercent(margin);
        return UserDtos.UserResponse.from(agent);
    }

    @Transactional
    public UserDtos.UserResponse updateAgentActive(Long agentId, boolean active) {
        AppUser agent = requireUser(agentId);
        if (agent.getRole() != UserRole.AGENT) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only agent users can be updated through this endpoint.");
        }
        agent.setActive(active);
        return UserDtos.UserResponse.from(agent);
    }

    private AppUser createUser(UserDtos.CreateUserRequest request, UserRole role, BigDecimal margin) {
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "A user with this email already exists.");
        }
        AppUser user = new AppUser();
        user.setFullName(request.fullName());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(role);
        user.setAgentMarginPercent(margin);
        user.setActive(true);
        return users.save(user);
    }

    private AppUser requireUser(Long userId) {
        return users.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found."));
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
