package com.itinerarybuilder.itinerary;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Instant;

@Entity
@Table(name = "itinerary_items")
public class ItineraryItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "version_id")
    private ItineraryVersion version;

    @Enumerated(EnumType.STRING)
    @Column(name = "item_type", nullable = false)
    private ItineraryItemType itemType;

    @Column(name = "catalog_item_id")
    private Long catalogItemId;

    @Column(name = "service_date")
    private LocalDate serviceDate;

    @Column(name = "city_name")
    private String cityName;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "supplier_currency", nullable = false)
    private String supplierCurrency;

    @Column(name = "supplier_unit_price", nullable = false)
    private BigDecimal supplierUnitPrice;

    @Column(name = "supplier_total", nullable = false)
    private BigDecimal supplierTotal;

    @Column(name = "quote_currency", nullable = false)
    private String quoteCurrency;

    @Column(name = "exchange_rate_to_quote", nullable = false)
    private BigDecimal exchangeRateToQuote;

    @Column(name = "selling_total", nullable = false)
    private BigDecimal sellingTotal;

    @Column(name = "cancellation_policy", columnDefinition = "TEXT")
    private String cancellationPolicy;

    @Column(name = "room_count")
    private Integer roomCount;

    @Column(name = "passenger_count")
    private Integer passengerCount;

    @Column(name = "pickup_location")
    private String pickupLocation;

    @Column(name = "dropoff_location")
    private String dropoffLocation;

    @Column(name = "pickup_time")
    private LocalTime pickupTime;

    @Column(name = "service_end_time")
    private LocalTime serviceEndTime;

    @Column(name = "coupon_code")
    private String couponCode;

    @Column(name = "discount_amount", nullable = false)
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(name = "final_confirmation_code")
    private String finalConfirmationCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "supplier_status", nullable = false)
    private SupplierItemStatus supplierStatus = SupplierItemStatus.REQUESTED;

    @Column(name = "supplier_confirmation_note", columnDefinition = "TEXT")
    private String supplierConfirmationNote;

    @Column(name = "supplier_updated_at")
    private Instant supplierUpdatedAt;

    public Long getId() {
        return id;
    }

    public ItineraryVersion getVersion() {
        return version;
    }

    public void setVersion(ItineraryVersion version) {
        this.version = version;
    }

    public ItineraryItemType getItemType() {
        return itemType;
    }

    public void setItemType(ItineraryItemType itemType) {
        this.itemType = itemType;
    }

    public Long getCatalogItemId() {
        return catalogItemId;
    }

    public void setCatalogItemId(Long catalogItemId) {
        this.catalogItemId = catalogItemId;
    }

    public LocalDate getServiceDate() {
        return serviceDate;
    }

    public void setServiceDate(LocalDate serviceDate) {
        this.serviceDate = serviceDate;
    }

    public String getCityName() {
        return cityName;
    }

    public void setCityName(String cityName) {
        this.cityName = cityName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public String getSupplierCurrency() {
        return supplierCurrency;
    }

    public void setSupplierCurrency(String supplierCurrency) {
        this.supplierCurrency = supplierCurrency;
    }

    public BigDecimal getSupplierUnitPrice() {
        return supplierUnitPrice;
    }

    public void setSupplierUnitPrice(BigDecimal supplierUnitPrice) {
        this.supplierUnitPrice = supplierUnitPrice;
    }

    public BigDecimal getSupplierTotal() {
        return supplierTotal;
    }

    public void setSupplierTotal(BigDecimal supplierTotal) {
        this.supplierTotal = supplierTotal;
    }

    public String getQuoteCurrency() {
        return quoteCurrency;
    }

    public void setQuoteCurrency(String quoteCurrency) {
        this.quoteCurrency = quoteCurrency;
    }

    public BigDecimal getExchangeRateToQuote() {
        return exchangeRateToQuote;
    }

    public void setExchangeRateToQuote(BigDecimal exchangeRateToQuote) {
        this.exchangeRateToQuote = exchangeRateToQuote;
    }

    public BigDecimal getSellingTotal() {
        return sellingTotal;
    }

    public void setSellingTotal(BigDecimal sellingTotal) {
        this.sellingTotal = sellingTotal;
    }

    public String getCancellationPolicy() {
        return cancellationPolicy;
    }

    public void setCancellationPolicy(String cancellationPolicy) {
        this.cancellationPolicy = cancellationPolicy;
    }

    public Integer getRoomCount() {
        return roomCount;
    }

    public void setRoomCount(Integer roomCount) {
        this.roomCount = roomCount;
    }

    public Integer getPassengerCount() {
        return passengerCount;
    }

    public void setPassengerCount(Integer passengerCount) {
        this.passengerCount = passengerCount;
    }

    public String getPickupLocation() {
        return pickupLocation;
    }

    public void setPickupLocation(String pickupLocation) {
        this.pickupLocation = pickupLocation;
    }

    public String getDropoffLocation() {
        return dropoffLocation;
    }

    public void setDropoffLocation(String dropoffLocation) {
        this.dropoffLocation = dropoffLocation;
    }

    public LocalTime getPickupTime() {
        return pickupTime;
    }

    public void setPickupTime(LocalTime pickupTime) {
        this.pickupTime = pickupTime;
    }

    public LocalTime getServiceEndTime() {
        return serviceEndTime;
    }

    public void setServiceEndTime(LocalTime serviceEndTime) {
        this.serviceEndTime = serviceEndTime;
    }

    public String getCouponCode() {
        return couponCode;
    }

    public void setCouponCode(String couponCode) {
        this.couponCode = couponCode;
    }

    public BigDecimal getDiscountAmount() {
        return discountAmount;
    }

    public void setDiscountAmount(BigDecimal discountAmount) {
        this.discountAmount = discountAmount;
    }

    public String getFinalConfirmationCode() {
        return finalConfirmationCode;
    }

    public void setFinalConfirmationCode(String finalConfirmationCode) {
        this.finalConfirmationCode = finalConfirmationCode;
    }

    public SupplierItemStatus getSupplierStatus() {
        return supplierStatus;
    }

    public void setSupplierStatus(SupplierItemStatus supplierStatus) {
        this.supplierStatus = supplierStatus;
    }

    public String getSupplierConfirmationNote() {
        return supplierConfirmationNote;
    }

    public void setSupplierConfirmationNote(String supplierConfirmationNote) {
        this.supplierConfirmationNote = supplierConfirmationNote;
    }

    public Instant getSupplierUpdatedAt() {
        return supplierUpdatedAt;
    }

    public void setSupplierUpdatedAt(Instant supplierUpdatedAt) {
        this.supplierUpdatedAt = supplierUpdatedAt;
    }
}
