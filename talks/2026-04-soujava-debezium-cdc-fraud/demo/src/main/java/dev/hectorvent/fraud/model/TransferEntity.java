package dev.hectorvent.fraud.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "transfers")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class TransferEntity extends PanacheEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "person_id", nullable = false)
    @JsonIgnore
    public Person person;

    @Column(name = "amount", nullable = false)
    public BigDecimal amount;

    @Column(name = "currency", length = 3)
    public String currency = "USD";

    @Column(name = "location", nullable = false, length = 100)
    public String location;

    @Column(name = "latitude", nullable = false)
    public double latitude;

    @Column(name = "longitude", nullable = false)
    public double longitude;

    @Column(name = "transferred_at", nullable = false)
    public OffsetDateTime transferredAt;

    @Column(name = "status", length = 20)
    public String status = "COMPLETED";

    @PrePersist
    void prePersist() {
        if (transferredAt == null) transferredAt = OffsetDateTime.now();
    }
}
