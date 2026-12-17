package com.tramvuon.api.analysis;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.tramvuon.api.command.CommandResponse;

import java.time.Instant;
import java.util.List;

/**
 * leaves + commands are only filled for a single analysis (POST, GET /{id}), not in the list → hidden when null.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AnalysisResponse(
        Integer id,
        Integer deviceId,
        String source,
        String status,
        String level,
        String diseaseClass,
        String diseaseName,
        String advice,
        Float diseaseProb,
        Float diseaseClassProb,
        String healthyClass,
        short leavesFound,
        String lcdLine1,
        String lcdLine2,
        short mistMode,
        int width,
        int height,
        float brightness,
        int durationMs,
        Instant createdAt,
        String imageUrl,
        List<LeafDetectionResponse> leaves,
        List<CommandResponse> commands
) {
    public static AnalysisResponse from(Analysis a, DiseaseClass disease,
                                        List<LeafDetectionResponse> leaves, List<CommandResponse> commands) {
        return new AnalysisResponse(
                a.getId(),
                a.getDeviceId(),
                a.getSource(),
                a.getStatus(),
                a.getLevel(),
                a.getDiseaseClass(),
                disease == null ? null : disease.getNameVi(),
                disease == null ? null : disease.getAdvice(),
                a.getDiseaseProb(),
                a.getDiseaseClassProb(),
                a.getHealthyClass(),
                a.getLeavesFound(),
                a.getLcdLine1(),
                a.getLcdLine2(),
                a.getMistMode(),
                a.getWidth(),
                a.getHeight(),
                a.getBrightness(),
                a.getDurationMs(),
                a.getCreatedAt(),
                "/api/analyses/" + a.getId() + "/image",
                leaves,
                commands
        );
    }
}
