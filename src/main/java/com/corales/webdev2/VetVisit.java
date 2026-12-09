package com.corales.webdev2;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "vet_visit")
public class VetVisit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pet_id", nullable = false)
    private Pet pet;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private PetOwner owner;

    @Column(name = "visit_at", nullable = false)
    private LocalDateTime visitAt;

    @Column(name = "visit_type", nullable = false, length = 80)
    private String visitType;

    @Column(length = 500)
    private String notes;

    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal fee;

    protected VetVisit() {
    }

    public VetVisit(Pet pet, PetOwner owner, LocalDateTime visitAt, String visitType,
            String notes, BigDecimal fee) {
        this.pet = pet;
        this.owner = owner;
        this.visitAt = visitAt;
        this.visitType = visitType;
        this.notes = notes;
        this.fee = fee;
    }

    public Long getId() {
        return id;
    }

    public Pet getPet() {
        return pet;
    }

    public PetOwner getOwner() {
        return owner;
    }

    public LocalDateTime getVisitAt() {
        return visitAt;
    }

    public String getVisitType() {
        return visitType;
    }

    public String getNotes() {
        return notes;
    }

    public BigDecimal getFee() {
        return fee;
    }
}
