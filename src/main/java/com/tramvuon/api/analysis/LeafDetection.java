package com.tramvuon.api.analysis;

import jakarta.persistence.*;

/** One leaf box found in an analysed photo. */
@Entity
@Table(name = "leaf_detections")
public class LeafDetection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "analysis_id", nullable = false, updatable = false)
    private Integer analysisId;

    @Column(name = "leaf_index", nullable = false, updatable = false)
    private short leafIndex;

    @Column(name = "x1", nullable = false, updatable = false)
    private int x1;

    @Column(name = "y1", nullable = false, updatable = false)
    private int y1;

    @Column(name = "x2", nullable = false, updatable = false)
    private int x2;

    @Column(name = "y2", nullable = false, updatable = false)
    private int y2;

    @Column(name = "detector_score", nullable = false, updatable = false)
    private float detectorScore;

    @Column(name = "disease_prob", nullable = false, updatable = false)
    private float diseaseProb;

    @Column(name = "level", nullable = false, length = 10, updatable = false)
    private String level;

    @Column(name = "disease_class", nullable = false, length = 40, updatable = false)
    private String diseaseClass;

    @Column(name = "disease_class_prob", nullable = false, updatable = false)
    private float diseaseClassProb;

    protected LeafDetection() {
    }

    public LeafDetection(Integer analysisId, int leafIndex, int x1, int y1, int x2, int y2, float detectorScore,
                         float diseaseProb, String level, String diseaseClass, float diseaseClassProb) {
        this.analysisId = analysisId;
        this.leafIndex = (short) leafIndex;
        this.x1 = x1;
        this.y1 = y1;
        this.x2 = x2;
        this.y2 = y2;
        this.detectorScore = detectorScore;
        this.diseaseProb = diseaseProb;
        this.level = level;
        this.diseaseClass = diseaseClass;
        this.diseaseClassProb = diseaseClassProb;
    }

    public Integer getId() {
        return id;
    }

    public Integer getAnalysisId() {
        return analysisId;
    }

    public short getLeafIndex() {
        return leafIndex;
    }

    public int getX1() {
        return x1;
    }

    public int getY1() {
        return y1;
    }

    public int getX2() {
        return x2;
    }

    public int getY2() {
        return y2;
    }

    public float getDetectorScore() {
        return detectorScore;
    }

    public float getDiseaseProb() {
        return diseaseProb;
    }

    public String getLevel() {
        return level;
    }

    public String getDiseaseClass() {
        return diseaseClass;
    }

    public float getDiseaseClassProb() {
        return diseaseClassProb;
    }
}
