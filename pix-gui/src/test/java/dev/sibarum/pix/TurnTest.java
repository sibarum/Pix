package dev.sibarum.pix;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Which way round a picture is shown. Checked against where the picture's own top-left corner lands on the screen, worked
 * out by hand as the transform each key names, so a mirror is across the screen whichever way the picture is turned.
 */
class TurnTest {

    /** Where the picture's top-left corner shows, as a corner of the screen: 0 top-left, then clockwise 1, 2, 3. */
    private static int topLeftLandsAt(Turn t) {
        int corner = t.mirrored() ? 1 : 0;  // read right to left: its top-left is at the top right
        return (corner + t.quarters()) % 4;  // each quarter clockwise moves a corner on one
    }

    /** Where the picture's top-right corner shows. */
    private static int topRightLandsAt(Turn t) {
        int corner = t.mirrored() ? 0 : 1;
        return (corner + t.quarters()) % 4;
    }

    @Test
    void fourQuartersAreUprightAgain() {
        Turn t = Turn.UPRIGHT;
        for (int i = 0; i < 4; i++) {
            t = t.clockwise();
        }
        assertEquals(Turn.UPRIGHT, t);
        assertEquals(Turn.UPRIGHT, Turn.UPRIGHT.clockwise().counterClockwise());
        assertEquals(new Turn(3, false), Turn.UPRIGHT.counterClockwise());
    }

    @Test
    void sidewaysOnAnOddQuarter() {
        assertFalse(Turn.UPRIGHT.sideways());
        assertTrue(Turn.UPRIGHT.clockwise().sideways());
        assertFalse(Turn.UPRIGHT.clockwise().clockwise().sideways());
        assertEquals(270f, Turn.UPRIGHT.counterClockwise().degrees());
    }

    @Test
    void mirroringTwiceEitherWayIsWhereItWas() {
        for (int q = 0; q < 4; q++) {
            for (boolean m : new boolean[] {false, true}) {
                Turn t = new Turn(q, m);
                assertEquals(t, t.acrossH().acrossH());
                assertEquals(t, t.acrossV().acrossV());
                assertEquals(t.clockwise().clockwise(), t.acrossH().acrossV(), "both mirrors are a half turn");
            }
        }
    }

    @Test
    void hSwapsLeftAndRightAsTheScreenShowsThem() {
        // Across the screen's vertical: top-left (0) and top-right (1) swap, as do bottom-right (2) and bottom-left (3).
        int[] across = {1, 0, 3, 2};
        for (int q = 0; q < 4; q++) {
            for (boolean m : new boolean[] {false, true}) {
                Turn t = new Turn(q, m);
                assertEquals(across[topLeftLandsAt(t)], topLeftLandsAt(t.acrossH()), t + " H");
                assertEquals(across[topRightLandsAt(t)], topRightLandsAt(t.acrossH()), t + " H");
            }
        }
    }

    @Test
    void vSwapsTopAndBottomAsTheScreenShowsThem() {
        int[] down = {3, 2, 1, 0};
        for (int q = 0; q < 4; q++) {
            for (boolean m : new boolean[] {false, true}) {
                Turn t = new Turn(q, m);
                assertEquals(down[topLeftLandsAt(t)], topLeftLandsAt(t.acrossV()), t + " V");
                assertEquals(down[topRightLandsAt(t)], topRightLandsAt(t.acrossV()), t + " V");
            }
        }
    }

    @Test
    void onlyAMirrorReadsThePictureTheOtherWay() {
        assertNull(Turn.UPRIGHT.clockwise().region(), "the whole picture, as it is");
        var r = Turn.UPRIGHT.acrossH().region();
        assertEquals(1f, r.u0());
        assertEquals(0f, r.u1());
    }
}
