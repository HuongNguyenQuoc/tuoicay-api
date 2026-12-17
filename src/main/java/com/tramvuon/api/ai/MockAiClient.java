package com.tramvuon.api.ai;

import com.tramvuon.api.analysis.DiseaseClass;
import com.tramvuon.api.analysis.DiseaseClassRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.*;

/**
 * Fake AI so the whole flow works before tuoicay-ai exists.
 * Width/height/brightness are REAL (read from the photo). Leaves and probabilities are random,
 * but seeded by the image bytes → the same photo always gives the same result.
 */
@Component
@ConditionalOnProperty(prefix = "app.ai", name = "mode", havingValue = "mock", matchIfMissing = true)
public class MockAiClient implements AiClient {

    static final String VERSION = "mock-1";

    private final DiseaseClassRepository diseaseClassRepository;

    public MockAiClient(DiseaseClassRepository diseaseClassRepository) {
        this.diseaseClassRepository = diseaseClassRepository;
    }

    @Override
    public AiResult analyze(byte[] image, String filename) {
        BufferedImage img;
        try {
            img = ImageIO.read(new ByteArrayInputStream(image));
        } catch (IOException e) {
            img = null;
        }
        if (img == null) {
            throw new AiException("Cannot read image (use JPEG or PNG)", true);
        }

        int w = img.getWidth();
        int h = img.getHeight();
        float brightness = brightness(img);

        List<DiseaseClass> classes = diseaseClassRepository.findAll();
        classes.sort(Comparator.comparing(DiseaseClass::getCode));
        // Mix the hash: java.util.Random gives similar first numbers for similar seeds
        Random rnd = new Random(Arrays.hashCode(image) * 0x9E3779B97F4A7C15L);

        // The "truth" for this photo: one class; leaves mostly agree with it
        DiseaseClass truth = classes.get(rnd.nextInt(classes.size()));
        DiseaseClass healthyOfCrop = classes.stream()
                .filter(c -> c.isHealthy() && c.getCrop().equals(truth.getCrop()))
                .findFirst().orElse(truth);

        int found = rnd.nextInt(6);          // 0..5 → 0 gives a "no_leaf" result
        List<AiLeaf> leaves = new ArrayList<>();
        for (int i = 0; i < found; i++) {
            int bw = Math.max(32, w / (3 + rnd.nextInt(3)));
            int bh = Math.max(32, h / (3 + rnd.nextInt(3)));
            int x1 = rnd.nextInt(Math.max(1, w - bw));
            int y1 = rnd.nextInt(Math.max(1, h - bh));
            DiseaseClass top = rnd.nextFloat() < 0.75f ? truth : healthyOfCrop;
            leaves.add(new AiLeaf(x1, y1, Math.min(w, x1 + bw), Math.min(h, y1 + bh),
                    0.5f + rnd.nextFloat() * 0.45f, probs(classes, top, rnd)));
        }
        return new AiResult(VERSION, w, h, brightness, found, leaves);
    }

    /** "top" gets 55–99 %, the rest is spread RANDOMLY over the other classes (no ties). */
    private static Map<String, Float> probs(List<DiseaseClass> classes, DiseaseClass top, Random rnd) {
        float main = 0.55f + rnd.nextFloat() * 0.44f;
        Map<String, Float> weights = new LinkedHashMap<>();
        float total = 0;
        for (DiseaseClass c : classes) {
            if (c != top) {
                float w = rnd.nextFloat();
                weights.put(c.getCode(), w);
                total += w;
            }
        }
        Map<String, Float> probs = new LinkedHashMap<>();
        for (DiseaseClass c : classes) {
            probs.put(c.getCode(), c == top ? main : (1 - main) * weights.get(c.getCode()) / total);
        }
        return probs;
    }

    /** Mean of max(R,G,B) (= V of HSV) on a 64×64 grid, like predict.py. */
    private static float brightness(BufferedImage img) {
        long sum = 0;
        for (int gy = 0; gy < 64; gy++) {
            for (int gx = 0; gx < 64; gx++) {
                int rgb = img.getRGB(gx * img.getWidth() / 64, gy * img.getHeight() / 64);
                int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
                sum += Math.max(r, Math.max(g, b));
            }
        }
        return sum / (64f * 64f);
    }
}
