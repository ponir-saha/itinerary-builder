package com.itinerarybuilder.itinerary;

import com.itinerarybuilder.user.AppUser;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "itinerary_versions")
public class ItineraryVersion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "itinerary_id")
    private Itinerary itinerary;

    @Column(name = "version_number", nullable = false)
    private int versionNumber;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "agent_margin_percent", nullable = false)
    private BigDecimal agentMarginPercent;

    @Column(name = "exchange_rate_to_quote", nullable = false)
    private BigDecimal exchangeRateToQuote;

    @Column(name = "supplier_total", nullable = false)
    private BigDecimal supplierTotal;

    @Column(name = "selling_total", nullable = false)
    private BigDecimal sellingTotal;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_user_id")
    private AppUser createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @OneToMany(mappedBy = "version", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<ItineraryItem> items = new LinkedHashSet<>();

    public Long getId() {
        return id;
    }

    public Itinerary getItinerary() {
        return itinerary;
    }

    public void setItinerary(Itinerary itinerary) {
        this.itinerary = itinerary;
    }

    public int getVersionNumber() {
        return versionNumber;
    }

    public void setVersionNumber(int versionNumber) {
        this.versionNumber = versionNumber;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public BigDecimal getAgentMarginPercent() {
        return agentMarginPercent;
    }

    public void setAgentMarginPercent(BigDecimal agentMarginPercent) {
        this.agentMarginPercent = agentMarginPercent;
    }

    public BigDecimal getExchangeRateToQuote() {
        return exchangeRateToQuote;
    }

    public void setExchangeRateToQuote(BigDecimal exchangeRateToQuote) {
        this.exchangeRateToQuote = exchangeRateToQuote;
    }

    public BigDecimal getSupplierTotal() {
        return supplierTotal;
    }

    public void setSupplierTotal(BigDecimal supplierTotal) {
        this.supplierTotal = supplierTotal;
    }

    public BigDecimal getSellingTotal() {
        return sellingTotal;
    }

    public void setSellingTotal(BigDecimal sellingTotal) {
        this.sellingTotal = sellingTotal;
    }

    public AppUser getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(AppUser createdBy) {
        this.createdBy = createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Set<ItineraryItem> getItems() {
        return items;
    }
}
