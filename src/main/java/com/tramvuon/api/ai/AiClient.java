package com.tramvuon.api.ai;

/** Sends a photo to the AI. Two versions: MockAiClient (app.ai.mode=mock) and HttpAiClient (app.ai.mode=http). */
public interface AiClient {

    /**
     * @throws AiException when the image cannot be read or the AI service fails
     */
    AiResult analyze(byte[] image, String filename);
}
