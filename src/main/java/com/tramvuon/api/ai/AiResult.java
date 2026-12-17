package com.tramvuon.api.ai;

import java.util.List;

/**
 * What the AI service returns for one photo (the contract with tuoicay-ai POST /predict).
 * The AI only does machine learning; the API applies the user's thresholds (see DiagnosisRules).
 *
 * <pre>
 * {"modelVersion":"v1-2026-11-17","width":1280,"height":720,"brightness":121.4,"leavesFound":5,
 *  "leaves":[{"x1":10,"y1":20,"x2":200,"y2":240,"score":0.91,
 *             "probs":{"Tomato_healthy":0.02,"Tomato_Late_blight":0.95, ...}}]}
 * </pre>
 *
 * @param brightness  mean brightness 0-255 (V channel of HSV)
 * @param leavesFound number of leaves the detector found (before filtering tiny ones / keeping the top 12)
 * @param leaves      leaves that were scored by the disease model
 */
public record AiResult(
        String modelVersion,
        int width,
        int height,
        float brightness,
        int leavesFound,
        List<AiLeaf> leaves
) {
}
