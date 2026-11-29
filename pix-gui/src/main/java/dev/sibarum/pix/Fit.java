package dev.sibarum.pix;

/**
 * Where a picture sits on the stage, fitted: whole, at its own aspect, and never larger than its own pixels. Said in
 * percent of the stage, the one unit the layout takes that needs neither the density nor a pixel length.
 *
 * @param widthPercent  the picture's width over the stage's, in percent
 * @param heightPercent the same, down
 */
record Fit(float widthPercent, float heightPercent) {

    /** A picture of {@code width x height} pixels on a stage of {@code stageW x stageH} layout px. */
    static Fit of(int width, int height, float stageW, float stageH) {
        return of(width, height, stageW, stageH, false);
    }

    /**
     * The same, or with {@code fills} as large as the stage allows, past its own pixels: a video, which is watched at
     * the size of the window whatever size it was made at.
     */
    static Fit of(int width, int height, float stageW, float stageH, boolean fills) {
        return of(width, height, stageW, stageH, fills, false);
    }

    /**
     * The same, for a picture shown on its side ({@code sideways}, a quarter turn either way): fitted so that, turned,
     * its width runs down the stage and its height across. The box is still the picture's own way round, since a node is
     * laid out upright and turned only as it is drawn ({@code Node.rotate}); only the scale that fits it changes.
     */
    static Fit of(int width, int height, float stageW, float stageH, boolean fills, boolean sideways) {
        if (width <= 0 || height <= 0 || !(stageW > 0f) || !(stageH > 0f)) {
            return new Fit(100f, 100f);
        }
        float scale = sideways ? Math.min(stageW / height, stageH / width) : Math.min(stageW / width, stageH / height);
        if (!fills) {
            scale = Math.min(1f, scale);
        }
        return new Fit(width * scale / stageW * 100f, height * scale / stageH * 100f);
    }

    /**
     * How many times larger than the stage a box of {@code widthPercent x heightPercent} is, on its larger side, or 1
     * for one within it: what a layer's box is shrunk by to be laid out, and scaled by to be drawn (FN-53).
     */
    static float over(float widthPercent, float heightPercent) {
        return Math.max(1f, Math.max(widthPercent, heightPercent) / 100f);
    }

    /** How wide the picture looks on a stage {@code stageW x stageH}, layout px: its box's width, or turned, its height. */
    float acrossPx(float stageW, float stageH, boolean sideways) {
        return sideways ? heightPercent / 100f * stageH : widthPercent / 100f * stageW;
    }

    /** How tall it looks: its box's height, or turned, its width. */
    float downPx(float stageW, float stageH, boolean sideways) {
        return sideways ? widthPercent / 100f * stageW : heightPercent / 100f * stageH;
    }
}
