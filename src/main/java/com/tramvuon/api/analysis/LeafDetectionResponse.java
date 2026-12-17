package com.tramvuon.api.analysis;

public record LeafDetectionResponse(
        int leafIndex,
        int x1,
        int y1,
        int x2,
        int y2,
        float detectorScore,
        float diseaseProb,
        String level,
        String diseaseClass,
        float diseaseClassProb
) {
    public static LeafDetectionResponse from(LeafDetection leaf) {
        return new LeafDetectionResponse(
                leaf.getLeafIndex(),
                leaf.getX1(),
                leaf.getY1(),
                leaf.getX2(),
                leaf.getY2(),
                leaf.getDetectorScore(),
                leaf.getDiseaseProb(),
                leaf.getLevel(),
                leaf.getDiseaseClass(),
                leaf.getDiseaseClassProb()
        );
    }
}
