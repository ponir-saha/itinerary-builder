package com.itinerarybuilder.coupon;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DiscountCouponRepository extends JpaRepository<DiscountCoupon, Long> {
    boolean existsByCodeIgnoreCase(String code);

    Optional<DiscountCoupon> findByCodeIgnoreCase(String code);

    List<DiscountCoupon> findByActiveTrueOrderByCreatedAtDesc();

    List<DiscountCoupon> findAllByOrderByCreatedAtDesc();
}
