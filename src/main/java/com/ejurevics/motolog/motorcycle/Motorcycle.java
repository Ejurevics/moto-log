package com.ejurevics.motolog.motorcycle;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "motorcycle")
public class Motorcycle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String model;

    @Column(name = "model_year", nullable = false)
    private Integer modelYear;

    @Column(name = "current_km", nullable = false)
    private Integer currentKm;

    @Column(length = 7, unique = true)
    private String plate;

    /** Exigido pelo JPA para instanciar a entidade ao ler do banco. */
    protected Motorcycle() {
    }

    public Motorcycle(String model, Integer modelYear, Integer currentKm, String plate) {
        this.model = model;
        this.modelYear = modelYear;
        this.currentKm = currentKm;
        this.plate = plate;
    }

    public Long getId() {
        return id;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public Integer getModelYear() {
        return modelYear;
    }

    public void setModelYear(Integer modelYear) {
        this.modelYear = modelYear;
    }

    public Integer getCurrentKm() {
        return currentKm;
    }

    public void setCurrentKm(Integer currentKm) {
        this.currentKm = currentKm;
    }

    /** Atualiza o km atual se o informado for maior. O odômetro nunca anda para trás por causa de uma manutenção. */
    public void raiseKmTo(int km) {
        if (km > currentKm) {
            currentKm = km;
        }
    }

    public String getPlate() {
        return plate;
    }

    public void setPlate(String plate) {
        this.plate = plate;
    }
}
