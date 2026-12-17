package com.tramvuon.api.analysis;

import com.tramvuon.api.ai.AiLeaf;
import com.tramvuon.api.ai.AiResult;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class DiagnosisRulesTest {

    // A small set of classes is enough to test the rules
    private static final List<DiseaseClass> CLASSES = List.of(
            new DiseaseClass("Tomato_healthy", "tomato", "Ca chua - khoe", true, 1),
            new DiseaseClass("Tomato_Late_blight", "tomato", "Ca chua - moc suong (benh muon)", false, 2),
            new DiseaseClass("Tomato_Spider_mites", "tomato", "Ca chua - nhen do", false, 3),
            new DiseaseClass("Pepper_healthy", "pepper", "Ot - khoe", true, 1),
            new DiseaseClass("Pepper_Bacterial_spot", "pepper", "Ot - dom vi khuan", false, 2)
    );

    private static final DiagnosisRules.Thresholds DEFAULTS =
            new DiagnosisRules.Thresholds(0.9f, 0.6f, 2, 35f, List.of("tomato", "potato", "pepper"));

    /** A leaf where `code` has probability p and the rest is spread evenly. */
    private static AiLeaf leaf(String code, float p) {
        Map<String, Float> probs = new HashMap<>();
        for (DiseaseClass c : CLASSES) {
            probs.put(c.getCode(), c.getCode().equals(code) ? p : (1 - p) / (CLASSES.size() - 1));
        }
        return new AiLeaf(0, 0, 100, 100, 0.9f, probs);
    }

    private static AiResult photo(float brightness, AiLeaf... leaves) {
        return new AiResult("test", 640, 480, brightness, leaves.length, List.of(leaves));
    }

    @Test
    void darkPhotoKeepsMistMode() {
        var d = DiagnosisRules.diagnose(photo(20f, leaf("Tomato_Late_blight", 0.99f)), DEFAULTS, CLASSES);

        assertThat(d.status()).isEqualTo("too_dark");
        assertThat(d.lcdLine1()).isEqualTo("ANH QUA TOI");
        assertThat(d.lcdLine2()).isEmpty();
        assertThat(d.mistMode()).isEqualTo((short) 0);
        assertThat(d.leaves()).isEmpty();
    }

    @Test
    void noLeafFound() {
        var d = DiagnosisRules.diagnose(photo(120f), DEFAULTS, CLASSES);

        assertThat(d.status()).isEqualTo("no_leaf");
        assertThat(d.lcdLine1()).isEqualTo("KHONG THAY LA");
        assertThat(d.mistMode()).isEqualTo((short) 0);
    }

    @Test
    void twoSickLeavesMeanDiseased() {
        var d = DiagnosisRules.diagnose(photo(120f,
                leaf("Tomato_Late_blight", 0.97f),
                leaf("Tomato_Late_blight", 0.95f),
                leaf("Tomato_healthy", 0.9f)), DEFAULTS, CLASSES);

        assertThat(d.status()).isEqualTo("ok");
        assertThat(d.level()).isEqualTo("diseased");
        assertThat(d.diseaseClass()).isEqualTo("Tomato_Late_blight");
        assertThat(d.lcdLine1()).startsWith("BENH ");
        assertThat(d.lcdLine2()).isEqualTo("Ca chua - moc suong (benh muon)");
        assertThat(d.mistMode()).isEqualTo((short) 2);   // fungus: stop misting
        assertThat(d.leaves()).hasSize(3);
    }

    @Test
    void oneSickLeafIsOnlySuspect() {
        var d = DiagnosisRules.diagnose(photo(120f,
                leaf("Tomato_Late_blight", 0.99f),
                leaf("Tomato_healthy", 0.95f)), DEFAULTS, CLASSES);

        assertThat(d.level()).isEqualTo("suspect");
        assertThat(d.lcdLine1()).startsWith("NGHI ");
        assertThat(d.lcdLine2()).isEqualTo("Nghi: Ca chua - moc suong (benh muon)");
        assertThat(d.mistMode()).isEqualTo((short) 2);
    }

    @Test
    void healthyLeavesShowPlantName() {
        var d = DiagnosisRules.diagnose(photo(120f,
                leaf("Pepper_healthy", 0.95f),
                leaf("Pepper_healthy", 0.9f)), DEFAULTS, CLASSES);

        assertThat(d.level()).isEqualTo("healthy");
        assertThat(d.healthyClass()).isEqualTo("Pepper_healthy");
        assertThat(d.lcdLine1()).startsWith("KHOE ");
        assertThat(d.lcdLine2()).isEqualTo("Ot - khoe");
        assertThat(d.mistMode()).isEqualTo((short) 1);
    }

    @Test
    void spiderMitesBoostMisting() {
        var d = DiagnosisRules.diagnose(photo(120f,
                leaf("Tomato_Spider_mites", 0.98f),
                leaf("Tomato_Spider_mites", 0.96f)), DEFAULTS, CLASSES);

        assertThat(d.diseaseClass()).isEqualTo("Tomato_Spider_mites");
        assertThat(d.mistMode()).isEqualTo((short) 3);
    }

    @Test
    void percentIsRoundedDown() {
        // 1 leaf, P(disease) = 0.8975 → suspect → must show 89%, not 90%
        Map<String, Float> probs = new HashMap<>();
        probs.put("Tomato_healthy", 0.06f);
        probs.put("Pepper_healthy", 0.0425f);
        probs.put("Tomato_Late_blight", 0.8975f);
        var single = new DiagnosisRules.Thresholds(0.9f, 0.6f, 1, 35f, List.of("tomato", "pepper"));

        var d = DiagnosisRules.diagnose(photo(120f, new AiLeaf(0, 0, 50, 50, 0.9f, probs)), single, CLASSES);

        assertThat(d.lcdLine1()).isEqualTo("NGHI 89%");
    }

    @Test
    void onlyEnabledCropsAreNamed() {
        // Pepper disease is highest, but the user grows tomato only → name a tomato disease
        Map<String, Float> probs = new HashMap<>();
        probs.put("Pepper_Bacterial_spot", 0.6f);
        probs.put("Tomato_Late_blight", 0.38f);
        probs.put("Tomato_healthy", 0.01f);
        probs.put("Pepper_healthy", 0.01f);
        var tomatoOnly = new DiagnosisRules.Thresholds(0.9f, 0.6f, 1, 35f, List.of("tomato"));

        var d = DiagnosisRules.diagnose(photo(120f, new AiLeaf(0, 0, 50, 50, 0.9f, probs)), tomatoOnly, CLASSES);

        assertThat(d.diseaseClass()).isEqualTo("Tomato_Late_blight");
    }
}
