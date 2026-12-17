package com.tramvuon.api.analysis;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

/** One analysed photo (1 analysis → n leaf_detections). */
@Entity
@Table(name = "analyses")
public class Analysis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private Integer userId;

    @Column(name = "device_id", updatable = false)
    private Integer deviceId;

    @Column(name = "model_version_id", nullable = false, updatable = false)
    private Integer modelVersionId;

    /** upload | webcam | sample | schedule */
    @Column(name = "source", nullable = false, length = 10, updatable = false)
    private String source;

    @Column(name = "image_path", nullable = false, length = 255, updatable = false)
    private String imagePath;

    @Column(name = "width", nullable = false)
    private int width;

    @Column(name = "height", nullable = false)
    private int height;

    @Column(name = "brightness", nullable = false)
    private float brightness;

    /** ok | too_dark | no_leaf */
    @Column(name = "status", nullable = false, length = 10)
    private String status;

    /** healthy | suspect | diseased, null when status is not ok */
    @Column(name = "level", length = 10)
    private String level;

    @Column(name = "disease_class", length = 40)
    private String diseaseClass;

    @Column(name = "disease_prob")
    private Float diseaseProb;

    @Column(name = "disease_class_prob")
    private Float diseaseClassProb;

    @Column(name = "healthy_class", length = 40)
    private String healthyClass;

    @Column(name = "leaves_found", nullable = false)
    private short leavesFound;

    @Column(name = "lcd_line1", nullable = false, length = 16)
    private String lcdLine1;

    @Column(name = "lcd_line2", nullable = false, length = 40)
    private String lcdLine2;

    /** 0 = keep current mode, 1 normal, 2 stop, 3 boost */
    @Column(name = "mist_mode", nullable = false)
    private short mistMode;

    /** The user settings used for this decision, as JSON (settings can change later). */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "thresholds", nullable = false)
    private String thresholds;

    @Column(name = "duration_ms", nullable = false)
    private int durationMs;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected Analysis() {
    }

    public Analysis(Integer userId, Integer deviceId, Integer modelVersionId, String source, String imagePath) {
        this.userId = userId;
        this.deviceId = deviceId;
        this.modelVersionId = modelVersionId;
        this.source = source;
        this.imagePath = imagePath;
    }

    public Integer getId() {
        return id;
    }

    public Integer getUserId() {
        return userId;
    }

    public Integer getDeviceId() {
        return deviceId;
    }

    public Integer getModelVersionId() {
        return modelVersionId;
    }

    public String getSource() {
        return source;
    }

    public String getImagePath() {
        return imagePath;
    }

    public int getWidth() {
        return width;
    }

    public void setWidth(int width) {
        this.width = width;
    }

    public int getHeight() {
        return height;
    }

    public void setHeight(int height) {
        this.height = height;
    }

    public float getBrightness() {
        return brightness;
    }

    public void setBrightness(float brightness) {
        this.brightness = brightness;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getLevel() {
        return level;
    }

    public void setLevel(String level) {
        this.level = level;
    }

    public String getDiseaseClass() {
        return diseaseClass;
    }

    public void setDiseaseClass(String diseaseClass) {
        this.diseaseClass = diseaseClass;
    }

    public Float getDiseaseProb() {
        return diseaseProb;
    }

    public void setDiseaseProb(Float diseaseProb) {
        this.diseaseProb = diseaseProb;
    }

    public Float getDiseaseClassProb() {
        return diseaseClassProb;
    }

    public void setDiseaseClassProb(Float diseaseClassProb) {
        this.diseaseClassProb = diseaseClassProb;
    }

    public String getHealthyClass() {
        return healthyClass;
    }

    public void setHealthyClass(String healthyClass) {
        this.healthyClass = healthyClass;
    }

    public short getLeavesFound() {
        return leavesFound;
    }

    public void setLeavesFound(short leavesFound) {
        this.leavesFound = leavesFound;
    }

    public String getLcdLine1() {
        return lcdLine1;
    }

    public void setLcdLine1(String lcdLine1) {
        this.lcdLine1 = lcdLine1;
    }

    public String getLcdLine2() {
        return lcdLine2;
    }

    public void setLcdLine2(String lcdLine2) {
        this.lcdLine2 = lcdLine2;
    }

    public short getMistMode() {
        return mistMode;
    }

    public void setMistMode(short mistMode) {
        this.mistMode = mistMode;
    }

    public String getThresholds() {
        return thresholds;
    }

    public void setThresholds(String thresholds) {
        this.thresholds = thresholds;
    }

    public int getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(int durationMs) {
        this.durationMs = durationMs;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
