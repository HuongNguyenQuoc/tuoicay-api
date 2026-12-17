package com.tramvuon.api.analysis;

import jakarta.persistence.*;

import java.time.Instant;

/** Which AI model produced an analysis, e.g. "mock-1" or "v1-2026-11-17". */
@Entity
@Table(name = "model_versions")
public class ModelVersion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "version", nullable = false, unique = true, length = 20, updatable = false)
    private String version;

    @Column(name = "num_classes", nullable = false)
    private short numClasses;

    @Column(name = "test_accuracy")
    private Float testAccuracy;

    @Column(name = "note")
    private String note;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected ModelVersion() {
    }

    public ModelVersion(String version, int numClasses, String note) {
        this.version = version;
        this.numClasses = (short) numClasses;
        this.note = note;
    }

    public Integer getId() {
        return id;
    }

    public String getVersion() {
        return version;
    }

    public short getNumClasses() {
        return numClasses;
    }

    public Float getTestAccuracy() {
        return testAccuracy;
    }

    public String getNote() {
        return note;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
