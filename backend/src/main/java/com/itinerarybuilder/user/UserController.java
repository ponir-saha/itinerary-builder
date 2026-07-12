package com.itinerarybuilder.user;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestParam;

@RestController
@RequestMapping("/api")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/users/me")
    public UserDtos.UserResponse me() {
        return userService.currentUser();
    }

    @PatchMapping("/users/me/business-profile")
    @PreAuthorize("hasAuthority('AGENT')")
    public UserDtos.UserResponse updateBusinessProfile(
            @RequestBody UserDtos.UpdateAgentBusinessProfileRequest request
    ) {
        return userService.updateCurrentAgentBusinessProfile(request);
    }

    @PostMapping(value = "/users/me/logo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('AGENT')")
    public UserDtos.UserResponse uploadLogo(@RequestParam MultipartFile file) {
        return userService.uploadCurrentAgentLogo(file);
    }

    @GetMapping("/users/admins")
    @PreAuthorize("hasAuthority('SUPER_ADMIN')")
    public List<UserDtos.UserResponse> admins() {
        return userService.listAdmins();
    }

    @PostMapping("/users/admins")
    @PreAuthorize("hasAuthority('SUPER_ADMIN')")
    public UserDtos.UserResponse createAdmin(@Valid @RequestBody UserDtos.CreateUserRequest request) {
        return userService.createAdmin(request);
    }

    @GetMapping("/agents")
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'ADMIN')")
    public List<UserDtos.UserResponse> agents() {
        return userService.listAgents();
    }

    @PostMapping("/agents")
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'ADMIN')")
    public UserDtos.UserResponse createAgent(@Valid @RequestBody UserDtos.CreateUserRequest request) {
        return userService.createAgent(request);
    }

    @PatchMapping("/agents/{agentId}/margin")
    @PreAuthorize("hasAuthority('SUPER_ADMIN')")
    public UserDtos.UserResponse updateMargin(
            @PathVariable Long agentId,
            @Valid @RequestBody UserDtos.UpdateAgentMarginRequest request
    ) {
        return userService.updateAgentMargin(agentId, request.agentMarginPercent());
    }

    @PatchMapping("/agents/{agentId}/active")
    @PreAuthorize("hasAuthority('SUPER_ADMIN')")
    public UserDtos.UserResponse updateActive(
            @PathVariable Long agentId,
            @RequestBody UserDtos.UpdateActiveRequest request
    ) {
        return userService.updateAgentActive(agentId, request.active());
    }
}
