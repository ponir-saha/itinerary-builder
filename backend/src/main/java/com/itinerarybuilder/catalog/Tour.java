package com.itinerarybuilder.catalog;

import com.itinerarybuilder.common.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalTime;

@Entity
@Table(name = "tours")
public class Tour extends AuditableEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "city_id")
    private City city;

    @Column(nullable = false)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private String currency;

    @Column(name = "adult_price", nullable = false)
    private BigDecimal adultPrice;

    @Column(name = "child_price", nullable = false)
    private BigDecimal childPrice;

    @Column(name = "entry_ticket_price", nullable = false)
    private BigDecimal entryTicketPrice;

    @Column(name = "shared_transfer_price", nullable = false)
    private BigDecimal sharedTransferPrice;

    @Column(name = "private_car_price", nullable = false)
    private BigDecimal privateCarPrice;

    @Column(name = "entry_time")
    private LocalTime entryTime;

    @Column(name = "exit_time")
    private LocalTime exitTime;

    @Column(name = "cancellation_policy", columnDefinition = "TEXT")
    private String cancellationPolicy;

    @Column(nullable = false)
    private boolean active = true;

    public City getCity() {
        return city;
    }

    public void setCity(City city) {
        this.city = city;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public BigDecimal getAdultPrice() {
        return adultPrice;
    }

    public void setAdultPrice(BigDecimal adultPrice) {
        this.adultPrice = adultPrice;
    }

    public BigDecimal getChildPrice() {
        return childPrice;
    }

    public void setChildPrice(BigDecimal childPrice) {
        this.childPrice = childPrice;
    }

    public BigDecimal getEntryTicketPrice() {
        return entryTicketPrice;
    }

    public void setEntryTicketPrice(BigDecimal entryTicketPrice) {
        this.entryTicketPrice = entryTicketPrice;
    }

    public BigDecimal getSharedTransferPrice() {
        return sharedTransferPrice;
    }

    public void setSharedTransferPrice(BigDecimal sharedTransferPrice) {
        this.sharedTransferPrice = sharedTransferPrice;
    }

    public BigDecimal getPrivateCarPrice() {
        return privateCarPrice;
    }

    public void setPrivateCarPrice(BigDecimal privateCarPrice) {
        this.privateCarPrice = privateCarPrice;
    }

    public LocalTime getEntryTime() {
        return entryTime;
    }

    public void setEntryTime(LocalTime entryTime) {
        this.entryTime = entryTime;
    }

    public LocalTime getExitTime() {
        return exitTime;
    }

    public void setExitTime(LocalTime exitTime) {
        this.exitTime = exitTime;
    }

    public String getCancellationPolicy() {
        return cancellationPolicy;
    }

    public void setCancellationPolicy(String cancellationPolicy) {
        this.cancellationPolicy = cancellationPolicy;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
