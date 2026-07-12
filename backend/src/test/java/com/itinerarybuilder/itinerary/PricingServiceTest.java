package com.itinerarybuilder.itinerary;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class PricingServiceTest {
    private final PricingService pricingService = new PricingService();

    @Test
    void appliesAgentMarginAfterExchangeRate() {
        ItineraryDtos.ItemRequest hotel = item(ItineraryItemType.HOTEL, 10L, "Hotel room", 2, "1000.00", "Non-refundable");
        ItineraryDtos.ItemRequest tour = item(ItineraryItemType.TOUR, 20L, "Safari World", 1, "500.00", "");

        PricingService.PriceTotals totals = pricingService.totals(
                List.of(hotel, tour),
                new BigDecimal("0.0300"),
                new BigDecimal("10.00")
        );

        assertThat(totals.supplierTotal()).isEqualByComparingTo("75.00");
        assertThat(totals.sellingTotal()).isEqualByComparingTo("82.50");
    }

    @Test
    void roundsMoneyValuesToTwoDecimals() {
        BigDecimal sellingTotal = pricingService.sellingTotal(
                new BigDecimal("99.995"),
                1,
                BigDecimal.ONE,
                new BigDecimal("12.50")
        );

        assertThat(sellingTotal).isEqualByComparingTo("112.49");
    }

    private ItineraryDtos.ItemRequest item(
            ItineraryItemType itemType,
            Long catalogItemId,
            String description,
            int quantity,
            String supplierUnitPrice,
            String cancellationPolicy
    ) {
        return new ItineraryDtos.ItemRequest(
                itemType,
                catalogItemId,
                null,
                "Bangkok",
                description,
                quantity,
                "THB",
                new BigDecimal(supplierUnitPrice),
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                BigDecimal.ZERO,
                cancellationPolicy,
                null
        );
    }
}
