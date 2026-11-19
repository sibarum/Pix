package dev.sibarum.pix;

import dev.vexelray.gui.core.ImageRegion;

/**
 * Which way round the picture is shown: turned {@code quarters} quarter turns clockwise, after it is {@code mirrored}
 * left to right in its own frame. A value, replaced at each key; the next picture starts {@link #UPRIGHT}, and nothing
 * is written to the file (0.1's rule).
 *
 * <p>Every orientation of a rectangle is one of these eight, so a mirror is kept as one bit and the turn after it. H and
 * V mirror across the screen as it is seen, whichever way the picture is turned: flipping across the screen's vertical
 * is {@code F·R(q)·F^m = R(-q)·F^(m+1)}, and across its horizontal is that turned a half, {@code R(2-q)·F^(m+1)}.
 *
 * @param quarters quarter turns clockwise, 0 to 3
 * @param mirrored whether the picture is read right to left before it is turned
 */
record Turn(int quarters, boolean mirrored) {

    static final Turn UPRIGHT = new Turn(0, false);

    /** The picture read right to left: its region with the left and right edges swapped. */
    private static final ImageRegion MIRRORED = new ImageRegion(1f, 0f, 0f, 1f);

    Turn {
        quarters = Math.floorMod(quarters, 4);
    }

    /** R: a quarter clockwise. */
    Turn clockwise() {
        return new Turn(quarters + 1, mirrored);
    }

    /** Shift+R: a quarter counter-clockwise. */
    Turn counterClockwise() {
        return new Turn(quarters - 1, mirrored);
    }

    /** H: mirrored left to right, as the screen shows it. */
    Turn acrossH() {
        return new Turn(-quarters, !mirrored);
    }

    /** V: mirrored top to bottom, as the screen shows it. */
    Turn acrossV() {
        return new Turn(2 - quarters, !mirrored);
    }

    /** Whether the picture lies on its side, so its width runs down the screen. */
    boolean sideways() {
        return (quarters & 1) == 1;
    }

    /** What {@code Node.rotate} takes: clockwise degrees. */
    float degrees() {
        return quarters * 90f;
    }

    /** The region of the picture a node shows: the whole, read the other way when mirrored; null for the whole. */
    ImageRegion region() {
        return mirrored ? MIRRORED : null;
    }
}
