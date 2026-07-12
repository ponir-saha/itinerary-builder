package com.itinerarybuilder.coupon;

import com.itinerarybuilder.common.ApiException;
import com.itinerarybuilder.security.CurrentUserService;
import jakarta.transaction.Transactional;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class DiscountCouponService {
    private final DiscountCouponRepository coupons;
    private final CurrentUserService currentUserService;

    public DiscountCouponService(DiscountCouponRepository coupons, CurrentUserService currentUserService) {
        this.coupons = coupons;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public List<DiscountCouponDtos.CouponResponse> list(boolean all) {
        return (all ? coupons.findAllByOrderByCreatedAtDesc() : coupons.findByActiveTrueOrderByCreatedAtDesc())
                .stream()
                .map(DiscountCouponDtos.CouponResponse::from)
                .toList();
    }

    @Transactional
    public DiscountCouponDtos.CouponResponse create(DiscountCouponDtos.CouponRequest request) {
        String code = request.code().trim().toUpperCase();
        if (coupons.existsByCodeIgnoreCase(code)) {
            throw new ApiException(HttpStatus.CONFLICT, "Coupon code already exists.");
        }
        DiscountCoupon coupon = new DiscountCoupon();
        apply(coupon, request, code);
        coupon.setCreatedBy(currentUserService.requireUser());
        return DiscountCouponDtos.CouponResponse.from(coupons.save(coupon));
    }

    @Transactional
    public DiscountCouponDtos.CouponResponse update(Long id, DiscountCouponDtos.CouponRequest request) {
        DiscountCoupon coupon = coupons.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Coupon not found."));
        apply(coupon, request, request.code().trim().toUpperCase());
        return DiscountCouponDtos.CouponResponse.from(coupon);
    }

    private void apply(DiscountCoupon coupon, DiscountCouponDtos.CouponRequest request, String code) {
        coupon.setCode(code);
        coupon.setDescription(request.description());
        coupon.setDiscountPercent(request.discountPercent());
        coupon.setDiscountAmount(request.discountAmount());
        coupon.setValidFrom(request.validFrom());
        coupon.setValidTo(request.validTo());
        coupon.setActive(request.active());
    }
}
