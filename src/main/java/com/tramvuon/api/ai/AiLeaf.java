package com.tramvuon.api.ai;

import java.util.Map;

/**
 * One scored leaf.
 *
 * @param score detector confidence 0-1
 * @param probs class code → probability (the 15 classes, sum ≈ 1)
 */
public record AiLeaf(
        int x1,
        int y1,
        int x2,
        int y2,
        float score,
        Map<String, Float> probs
) {
}
