package com.tramvuon.api.analysis;

import com.tramvuon.api.ai.AiLeaf;
import com.tramvuon.api.ai.AiResult;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/**
 * Turns the raw AI output into a verdict using the user's settings.
 * Same rules as the old Python code (ai/predict.py + ai/service.py), so results match the original system.
 * Pure logic, no Spring, no DB → easy to unit test (DiagnosisRulesTest).
 */
public final class DiagnosisRules {

    public static final String OK = "ok";
    public static final String TOO_DARK = "too_dark";
    public static final String NO_LEAF = "no_leaf";

    public static final String HEALTHY = "healthy";
    public static final String SUSPECT = "suspect";
    public static final String DISEASED = "diseased";

    /** 0 = do not change the mist mode (dark photo / no leaf: we don't know). */
    public static final short MIST_KEEP = 0;
    public static final short MIST_NORMAL = 1;
    public static final short MIST_STOP = 2;

    private DiagnosisRules() {
    }

    /** User settings used for one decision. Saved as JSON in analyses.thresholds. */
    public record Thresholds(float diseaseThreshold, float suspectThreshold, int minVotes,
                             float darkMaxBrightness, List<String> cropsEnabled) {
    }

    public record LeafVerdict(AiLeaf leaf, float diseaseProb, String level,
                              String diseaseClass, float diseaseClassProb) {
    }

    /** For status != ok: level/diseaseClass/probabilities are null and leaves is empty. */
    public record Diagnosis(String status, String level, String diseaseClass, Float diseaseProb,
                            Float diseaseClassProb, String healthyClass, List<LeafVerdict> leaves,
                            String lcdLine1, String lcdLine2, short mistMode) {
    }

    public static Diagnosis diagnose(AiResult ai, Thresholds t, Collection<DiseaseClass> allClasses) {
        if (ai.brightness() < t.darkMaxBrightness()) {
            return notOk(TOO_DARK, "ANH QUA TOI");
        }
        if (ai.leaves() == null || ai.leaves().isEmpty()) {
            return notOk(NO_LEAF, "KHONG THAY LA");
        }

        List<DiseaseClass> healthyClasses = allClasses.stream().filter(DiseaseClass::isHealthy).toList();
        // Only pick names from crops the user grows (fallback: all crops)
        List<DiseaseClass> candidates = allClasses.stream()
                .filter(c -> t.cropsEnabled() == null || t.cropsEnabled().contains(c.getCrop()))
                .toList();
        if (candidates.isEmpty()) {
            candidates = List.copyOf(allClasses);
        }
        List<DiseaseClass> diseaseCandidates = candidates.stream().filter(c -> !c.isHealthy()).toList();
        List<DiseaseClass> healthyCandidates = candidates.stream().filter(DiseaseClass::isHealthy).toList();

        // Step 1: score each leaf. P(disease) = 1 - sum of P(healthy classes)
        List<LeafVerdict> verdicts = new ArrayList<>();
        for (AiLeaf leaf : ai.leaves()) {
            float healthySum = 0;
            for (DiseaseClass c : healthyClasses) {
                healthySum += prob(leaf, c.getCode());
            }
            float diseaseProb = clamp(1 - healthySum);
            DiseaseClass best = argmax(diseaseCandidates, List.of(leaf));
            verdicts.add(new LeafVerdict(leaf, diseaseProb, level(diseaseProb, t),
                    best.getCode(), prob(leaf, best.getCode())));
        }

        // Step 2: vote. Take the minVotes-th highest leaf: if it passes, at least minVotes leaves pass
        List<Float> ranked = verdicts.stream().map(LeafVerdict::diseaseProb)
                .sorted(Comparator.reverseOrder()).toList();
        float score = ranked.get(Math.min(Math.max(t.minVotes(), 1), ranked.size()) - 1);
        String level = level(score, t);
        if (level.equals(HEALTHY) && ranked.getFirst() >= t.diseaseThreshold()) {
            level = SUSPECT;                // only 1 clearly sick leaf: not enough votes, but go check the plant
            score = ranked.getFirst();
        }

        // Step 3: which disease = highest mean probability over the suspicious leaves (none → all leaves)
        List<AiLeaf> voters = verdicts.stream()
                .filter(v -> v.diseaseProb() >= t.suspectThreshold())
                .map(LeafVerdict::leaf).toList();
        if (voters.isEmpty()) {
            voters = ai.leaves();
        }
        DiseaseClass disease = argmax(diseaseCandidates, voters);
        float diseaseClassProb = mean(voters, disease.getCode());

        // Which plant (when healthy) = healthy class with the highest mean over all leaves
        DiseaseClass healthy = argmax(healthyCandidates, ai.leaves());

        String line1 = switch (level) {
            case DISEASED -> "BENH " + percent(score) + "%";
            case SUSPECT -> "NGHI " + percent(score) + "%";
            default -> "KHOE " + percent(1 - score) + "%";
        };
        String line2 = switch (level) {
            case DISEASED -> disease.getLcdText();
            case SUSPECT -> "Nghi: " + disease.getLcdText();
            default -> healthy.getLcdText();
        };
        short mist = switch (level) {
            case DISEASED -> disease.getMistMode();   // from disease_classes: fungus/bacteria 2, mites 3, virus 1
            case SUSPECT -> MIST_STOP;                // not sure yet: stop misting to be safe
            default -> MIST_NORMAL;
        };

        return new Diagnosis(OK, level, disease.getCode(), score, diseaseClassProb, healthy.getCode(),
                verdicts, line1, truncate(line2, 40), mist);
    }

    static String level(float diseaseProb, Thresholds t) {
        if (diseaseProb >= t.diseaseThreshold()) {
            return DISEASED;
        }
        if (diseaseProb >= t.suspectThreshold()) {
            return SUSPECT;
        }
        return HEALTHY;
    }

    private static Diagnosis notOk(String status, String line1) {
        return new Diagnosis(status, null, null, null, null, null, List.of(), line1, "", MIST_KEEP);
    }

    private static DiseaseClass argmax(List<DiseaseClass> classes, List<AiLeaf> leaves) {
        return classes.stream()
                .max(Comparator.comparingDouble(c -> mean(leaves, c.getCode())))
                .orElseThrow();
    }

    private static float mean(List<AiLeaf> leaves, String code) {
        float sum = 0;
        for (AiLeaf leaf : leaves) {
            sum += prob(leaf, code);
        }
        return sum / leaves.size();
    }

    private static float prob(AiLeaf leaf, String code) {
        if (leaf.probs() == null) {
            return 0f;
        }
        Float p = leaf.probs().get(code);
        return p == null ? 0f : p;
    }

    /** Round DOWN so 89.7 % (suspect) shows "89%", never a confusing "NGHI 90%". */
    private static int percent(float p) {
        return (int) Math.floor(p * 100);
    }

    private static float clamp(float p) {
        return Math.max(0f, Math.min(1f, p));
    }

    private static String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }
}
