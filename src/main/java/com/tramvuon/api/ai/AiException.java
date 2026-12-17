package com.tramvuon.api.ai;

public class AiException extends RuntimeException {

    /** true = the photo is the problem (→ 400), false = the AI service is the problem (→ 502). */
    private final boolean badImage;

    public AiException(String message, boolean badImage) {
        super(message);
        this.badImage = badImage;
    }

    public boolean isBadImage() {
        return badImage;
    }
}
