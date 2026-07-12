package com.itinerarybuilder.coupon;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;
import java.time.LocalDate;

public final class DiscountCouponDtos {
    private DiscountCouponDtos() {
    }

    public record CouponRequest(
            @NotBlank String code,
            String description,
            @DecimalMin("0.00") BigDecimal discountPercent,
            @DecimalMin("0.00") BigDecimal discountAmount,
            LocalDate validFrom,
            LocalDate validTo,
            boolean active
    ) {
    }

    public record CouponResponse(
            Long id,
            String code,
            String description,
            BigDecimal discountPercent,
            BigDecimal discountAmount,
            LocalDate validFrom,
            LocalDate validTo,
            boolean active
    ) {
        static CouponResponse from(DiscountCoupon coupon) {
            return new CouponResponse(
                    coupon.getId(),
                    coupon.getCode(),
                    coupon.getDescription(),
                    coupon.getDiscountPercent(),
                    coupon.getDiscountAmount(),
                    coupon.getValidFrom(),
                    coupon.getValidTo(),
                    coupon.isActive()
            );
        }
    }
}
