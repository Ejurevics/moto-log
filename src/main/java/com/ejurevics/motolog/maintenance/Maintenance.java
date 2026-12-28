package com.ejurevics.motolog.maintenance;

import com.ejurevics.motolog.motorcycle.Motorcycle;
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

@Entity
@Table(name = "maintenance")
public class Maintenance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Muitas manutenções para uma moto. LAZY: a moto só é carregada do banco se for acessada. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "motorcycle_id", nullable = false)
    private Motorcycle motorcycle;

    @Column(name = "service_date", nullable = false)
    private LocalDate serviceDate;

    @Column(nullable = false)
    private Integer km;

    /** STRING grava o nome ("OIL_CHANGE"); ORDINAL gravaria a posição e quebraria se a ordem do enum mudasse. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private MaintenanceType type;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal cost;

    @Column(length = 500)
    private String notes;

    /** Exigido pelo JPA para instanciar a entidade ao ler do banco. */
    protected Maintenance() {
    }

    public Maintenance(Motorcycle motorcycle, LocalDate serviceDate, Integer km,
                       MaintenanceType type, BigDecimal cost, String notes) {
        this.motorcycle = motorcycle;
        this.serviceDate = serviceDate;
        this.km = km;
        this.type = type;
        this.cost = cost;
        this.notes = notes;
    }

    public Long getId() {
        return id;
    }

    public Motorcycle getMotorcycle() {
        return motorcycle;
    }

    public LocalDate getServiceDate() {
        return serviceDate;
    }

    public void setServiceDate(LocalDate serviceDate) {
        this.serviceDate = serviceDate;
    }

    public Integer getKm() {
        return km;
    }

    public void setKm(Integer km) {
        this.km = km;
    }

    public MaintenanceType getType() {
        return type;
    }

    public void setType(MaintenanceType type) {
        this.type = type;
    }

    public BigDecimal getCost() {
        return cost;
    }

    public void setCost(BigDecimal cost) {
        this.cost = cost;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
