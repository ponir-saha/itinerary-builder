package com.itinerarybuilder.user;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public final class UserDtos {
    private UserDtos() {
    }

    public record UserResponse(
            Long id,
            String fullName,
            String email,
            UserRole role,
            BigDecimal agentMarginPercent,
            boolean active,
            String businessName,
            String businessAddress,
            String businessPhone,
            String companyLogoUrl
    ) {
        public static UserResponse from(AppUser user) {
            return new UserResponse(
                    user.getId(),
                    user.getFullName(),
                    user.getEmail(),
                    user.getRole(),
                    user.getAgentMarginPercent(),
                    user.isActive(),
                    user.getBusinessName(),
                    user.getBusinessAddress(),
                    user.getBusinessPhone(),
                    user.getCompanyLogoUrl()
            );
        }
    }

    public record UpdateAgentBusinessProfileRequest(
            String businessName,
            String businessAddress,
            String businessPhone,
            String companyLogoUrl
    ) {
    }

    public record CreateUserRequest(
            @NotBlank String fullName,
            @Email @NotBlank String email,
            @NotBlank String password,
            @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal agentMarginPercent
    ) {
    }

    public record UpdateAgentMarginRequest(
            @NotNull @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal agentMarginPercent
    ) {
    }

    public record UpdateActiveRequest(boolean active) {
    }
}
