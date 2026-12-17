package com.tramvuon.api.analysis;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

/** One of the 15 classes the AI model knows (seeded by V2). Read-only lookup table. */
@Entity
@Immutable
@Table(name = "disease_classes")
public class DiseaseClass {

    @Id
    @Column(name = "code", length = 40)
    private String code;

    @Column(name = "crop", nullable = false, length = 10)
    private String crop;

    @Column(name = "name_vi", nullable = false, length = 100)
    private String nameVi;

    @Column(name = "lcd_text", nullable = false, length = 40)
    private String lcdText;

    @Column(name = "short_code", nullable = false, length = 3)
    private String shortCode;

    @Column(name = "is_healthy", nullable = false)
    private boolean healthy;

    @Column(name = "mist_mode", nullable = false)
    private short mistMode;

    @Column(name = "advice")
    private String advice;

    protected DiseaseClass() {
    }

    /** Used by unit tests. */
    public DiseaseClass(String code, String crop, String lcdText, boolean healthy, int mistMode) {
        this.code = code;
        this.crop = crop;
        this.nameVi = code;
        this.lcdText = lcdText;
        this.shortCode = "---";
        this.healthy = healthy;
        this.mistMode = (short) mistMode;
    }

    public String getCode() {
        return code;
    }

    public String getCrop() {
        return crop;
    }

    public String getNameVi() {
        return nameVi;
    }

    public String getLcdText() {
        return lcdText;
    }

    public String getShortCode() {
        return shortCode;
    }

    public boolean isHealthy() {
        return healthy;
    }

    public short getMistMode() {
        return mistMode;
    }

    public String getAdvice() {
        return advice;
    }
}
