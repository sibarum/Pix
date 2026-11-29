package dev.sibarum.pix;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** A picture fitted to the stage: whole, at its own aspect, and never past its own pixels. */
class FitTest {

    @Test
    void aWidePictureFillsTheStagesWidth() {
        Fit f = Fit.of(2000, 1000, 1000, 800);
        assertEquals(100f, f.widthPercent(), 1e-4);
        assertEquals(500f / 800f * 100f, f.heightPercent(), 1e-4);
    }

    @Test
    void aTallPictureFillsTheStagesHeight() {
        Fit f = Fit.of(1000, 4000, 1000, 800);
        assertEquals(100f, f.heightPercent(), 1e-4);
        assertEquals(200f / 1000f * 100f, f.widthPercent(), 1e-4);
    }

    @Test
    void aSmallPictureIsNotEnlarged() {
        Fit f = Fit.of(100, 50, 1000, 500);
        assertEquals(10f, f.widthPercent(), 1e-4);
        assertEquals(10f, f.heightPercent(), 1e-4);
    }

    @Test
    void aWidePictureOnItsSideFillsTheStagesHeightWithItsWidth() {
        // 2000 x 1000 turned a quarter is 1000 across and 2000 down: fitted to 800 down, so 400 across.
        Fit f = Fit.of(2000, 1000, 1000, 800, false, true);
        assertEquals(800f / 1000f * 100f, f.widthPercent(), 1e-4, "the box is still the picture's own way round");
        assertEquals(400f / 800f * 100f, f.heightPercent(), 1e-4);
        assertEquals(400f, f.acrossPx(1000, 800, true), 1e-3);
        assertEquals(800f, f.downPx(1000, 800, true), 1e-3);
        assertEquals(800f, f.acrossPx(1000, 800, false), 1e-3);
    }

    @Test
    void noStageYetFillsWhateverItIsGiven() {
        assertEquals(new Fit(100f, 100f), Fit.of(100, 50, 0, 0));
    }

    @Test
    void aBoxPastTheStageIsShrunkToFitTheSameBothWays() {
        // 64 x 48 on its side on a 700 x 900 stage: 900 across turned, 675 down, so its own box is 128.6% of the width.
        Fit f = Fit.of(64, 48, 700, 900, true, true);
        float over = Fit.over(f.widthPercent(), f.heightPercent());
        assertEquals(900f / 700f, over, 1e-4);
        assertEquals(100f, f.widthPercent() / over, 1e-3, "laid out at the stage's width");
        assertEquals(f.widthPercent() / f.heightPercent(), (f.widthPercent() / over) / (f.heightPercent() / over), 1e-4,
                "and at its own aspect");
    }

    @Test
    void aBoxWithinTheStageIsNotScaled() {
        assertEquals(1f, Fit.over(100f, 56f), 0f);
        assertEquals(1f, Fit.over(30f, 90f), 0f);
    }
}
