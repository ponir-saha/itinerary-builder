package com.itinerarybuilder.itinerary;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class PricingService {
    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    public PriceTotals totals(List<ItineraryDtos.ItemRequest> items, BigDecimal exchangeRateToQuote, BigDecimal marginPercent) {
        BigDecimal supplierTotalInQuoteCurrency = BigDecimal.ZERO;
        BigDecimal sellingTotal = BigDecimal.ZERO;
        BigDecimal multiplier = BigDecimal.ONE.add(marginPercent.divide(ONE_HUNDRED, 8, RoundingMode.HALF_UP));

        for (ItineraryDtos.ItemRequest item : items) {
            BigDecimal supplierTotal = item.supplierUnitPrice().multiply(BigDecimal.valueOf(item.quantity()));
            BigDecimal quoteTotal = supplierTotal.multiply(exchangeRateToQuote);
            supplierTotalInQuoteCurrency = supplierTotalInQuoteCurrency.add(quoteTotal);
            BigDecimal discount = item.discountAmount() == null ? BigDecimal.ZERO : item.discountAmount();
            sellingTotal = sellingTotal.add(quoteTotal.multiply(multiplier).subtract(discount).max(BigDecimal.ZERO));
        }

        return new PriceTotals(money(supplierTotalInQuoteCurrency), money(sellingTotal));
    }

    public BigDecimal sellingTotal(BigDecimal supplierUnitPrice, int quantity, BigDecimal exchangeRateToQuote, BigDecimal marginPercent) {
        BigDecimal supplierTotal = supplierUnitPrice.multiply(BigDecimal.valueOf(quantity));
        BigDecimal quoteTotal = supplierTotal.multiply(exchangeRateToQuote);
        BigDecimal multiplier = BigDecimal.ONE.add(marginPercent.divide(ONE_HUNDRED, 8, RoundingMode.HALF_UP));
        return money(quoteTotal.multiply(multiplier));
    }

    public BigDecimal sellingTotal(BigDecimal supplierUnitPrice, int quantity, BigDecimal exchangeRateToQuote, BigDecimal marginPercent, BigDecimal discountAmount) {
        BigDecimal discount = discountAmount == null ? BigDecimal.ZERO : discountAmount;
        return money(sellingTotal(supplierUnitPrice, quantity, exchangeRateToQuote, marginPercent).subtract(discount).max(BigDecimal.ZERO));
    }

    public BigDecimal supplierTotal(BigDecimal supplierUnitPrice, int quantity) {
        return money(supplierUnitPrice.multiply(BigDecimal.valueOf(quantity)));
    }

    private BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    public record PriceTotals(BigDecimal supplierTotal, BigDecimal sellingTotal) {
    }
}
