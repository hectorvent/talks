package dev.hectorvent.fraud.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.quarkus.hibernate.orm.panache.PanacheEntity;
import io.quarkus.panache.common.Sort;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

@Entity
@Table(name = "fraud_alerts")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class FraudAlertEntity extends PanacheEntity {

    @Column(name = "alert_type", nullable = false, length = 30)
    public String alertType;

    @Column(name = "transfer_id", nullable = false)
    public Long transferId;

    @Column(name = "person_id", nullable = false)
    public Long personId;

    @Column(name = "person_name", nullable = false, length = 120)
    public String personName;

    @Column(name = "amount")
    public BigDecimal amount;

    @Column(name = "from_location", length = 100)
    public String fromLocation;

    @Column(name = "to_location", length = 100)
    public String toLocation;

    @Column(name = "distance_km")
    public Double distanceKm;

    @Column(name = "speed_kmh")
    public Double speedKmh;

    @Column(name = "elapsed_seconds")
    public Double elapsedSeconds;

    @Column(name = "detail", nullable = false, columnDefinition = "TEXT")
    public String detail;

    @Column(name = "detected_at", nullable = false)
    public OffsetDateTime detectedAt;

    @PrePersist
    void prePersist() {
        if (detectedAt == null) detectedAt = OffsetDateTime.now();
    }

    public static List<FraudAlertEntity> findRecent(int limit) {
        return findAll(Sort.by("detectedAt").descending()).page(0, limit).list();
    }
}
