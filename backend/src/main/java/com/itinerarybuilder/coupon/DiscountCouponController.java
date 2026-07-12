package com.itinerarybuilder.coupon;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/coupons")
public class DiscountCouponController {
    private final DiscountCouponService couponService;

    public DiscountCouponController(DiscountCouponService couponService) {
        this.couponService = couponService;
    }

    @GetMapping
    public List<DiscountCouponDtos.CouponResponse> list(@RequestParam(defaultValue = "false") boolean all) {
        return couponService.list(all);
    }

    @PostMapping
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'ADMIN')")
    public DiscountCouponDtos.CouponResponse create(@Valid @RequestBody DiscountCouponDtos.CouponRequest request) {
        return couponService.create(request);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('SUPER_ADMIN', 'ADMIN')")
    public DiscountCouponDtos.CouponResponse update(
            @PathVariable Long id,
            @Valid @RequestBody DiscountCouponDtos.CouponRequest request
    ) {
        return couponService.update(id, request);
    }
}
