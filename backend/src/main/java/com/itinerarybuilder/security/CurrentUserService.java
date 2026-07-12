package com.itinerarybuilder.security;

import com.itinerarybuilder.common.ApiException;
import com.itinerarybuilder.user.AppUser;
import com.itinerarybuilder.user.AppUserRepository;
import com.itinerarybuilder.user.UserRole;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class CurrentUserService {
    private final AppUserRepository users;

    public CurrentUserService(AppUserRepository users) {
        this.users = users;
    }

    public AppUser requireUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof AppUserPrincipal principal)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Authentication is required.");
        }
        return users.findById(principal.id())
                .filter(AppUser::isActive)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Current user is inactive or missing."));
    }

    public boolean hasRole(UserRole role) {
        return requireUser().getRole() == role;
    }
}
