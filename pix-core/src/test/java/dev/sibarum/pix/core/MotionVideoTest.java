package dev.sibarum.pix.core;

import dev.sibarum.pix.core.Messages.Format;
import dev.sibarum.pix.core.Messages.WriteCopy;
import dev.sibarum.pix.core.Messages.Converted;
import dev.vexelray.codec.image.Picture;
import dev.vexelray.codec.video.Probed;
import dev.vexelray.codec.video.VideoFile;
import dev.vexelray.codec.video.Videos;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A picture that plays made a video: its frames, their times, and what shows through where it was transparent. */
class MotionVideoTest {

    @TempDir
    Path dir;

    /** 15 x 9, odd both ways: blue on the left, transparent on the right for 100 ms; then all green for 300 ms. */
    private Path spin() throws IOException {
        int w = 15;
        int h = 9;
        byte[] first = new byte[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                first[y * w + x] = (byte) (x < 7 ? 1 : 0);
            }
        }
        byte[] second = new byte[w * h];
        java.util.Arrays.fill(second, (byte) 2);
        return Files.write(dir.resolve("spin.gif"), Gif.of(w, h, new int[]{0x000000, 0x0000FF, 0x00FF00, 0xFFFFFF}, 0,
                List.of(first, second), new int[]{10, 30}));
    }

    @Test
    void aGifBecomesAVideoBesideItOnTheBackgroundChosen() throws IOException {
        Path gif = spin();
        Converted w = new ConvertPicture().run(new WriteCopy(1L, gif, Format.WEBM, 0xFF0000));
        assertEquals(dir.resolve("spin.webm"), w.file().orElseThrow(), w.why());
        try (var files = Files.list(dir)) {
            assertEquals(2, files.count(), "nothing but the picture and its video");
        }

        Probed probed = Videos.probe(w.file().get(), 0);
        VideoFile v = probed.video().orElseThrow(() -> new AssertionError(probed.identity()));
        assertEquals(15, v.width());
        assertEquals(9, v.height());
        assertFalse(v.sound());
        assertEquals(400, v.durationMicros() / 1000.0, 40, "every frame for as long as it is shown");

        Picture p = Videos.poster(w.file().get(), 0, true).picture();
        byte[] f = ReadPicture.firstFrame(p);
        assertNear(new int[]{0, 0, 255}, f, p.frameWidth(), 2, 4);
        assertNear(new int[]{255, 0, 0}, f, p.frameWidth(), 12, 4);

        var read = new ReadPicture(null).run(new Messages.Read(w.file().get()));
        var plays = read.plays().orElseThrow(() -> new AssertionError(read.identity()));
        assertTrue(plays.video());
        assertFalse(plays.sound(), "a video made of a picture is silent, so no Mute or volume is shown for it");
    }

    /**
     * A picture that plays is read into an empty feed, which its player fills, and a poster of its first frame, which
     * stands in until the player's first frame lands; a still has no poster. With no device to hand ({@code null}
     * feeds), the empty feed is in the heap, as a tree no window has shown gets.
     */
    @Test
    void aPictureThatPlaysIsReadEmptyWithItsFirstFrameAsAPoster() throws IOException {
        var plays = new ReadPicture(null).run(new Messages.Read(spin()));
        var feed = plays.feed().orElseThrow();
        assertTrue(plays.plays().isPresent());
        assertFalse(plays.plays().get().sound(), "an animation has no sound");
        assertEquals(-1, feed.newest(), "nothing handed over: the player makes every frame, the first too");
        var poster = plays.poster().orElseThrow(() -> new AssertionError("a picture that plays has a poster"));
        assertEquals(feed.width(), poster.width());
        assertEquals(feed.height(), poster.height());
        assertTrue(poster.newest() >= 0, "the poster is its first frame, handed over");

        Path still = Files.write(dir.resolve("still.gif"), Gif.of(16, 16, new int[]{0, 0xFFFFFF}, -1,
                List.of(new byte[256]), new int[]{0}));
        var shown = new ReadPicture(null).run(new Messages.Read(still));
        assertTrue(shown.feed().isPresent());
        assertTrue(shown.poster().isEmpty(), "a still is its own feed");
    }

    /** A poster is at most {@code ReadPicture.POSTER} on its longer side, its shape kept; the feed is the picture's size. */
    @Test
    void aPosterLargerThanItsLimitIsScaledDown() throws IOException {
        int w = 2000;
        int h = 50;
        byte[] first = new byte[w * h];
        byte[] second = new byte[w * h];
        java.util.Arrays.fill(second, (byte) 1);
        Path wide = Files.write(dir.resolve("wide.gif"), Gif.of(w, h, new int[]{0x0000FF, 0x00FF00}, -1,
                List.of(first, second), new int[]{10, 10}));
        var read = new ReadPicture(null).run(new Messages.Read(wide));
        assertEquals(w, read.feed().orElseThrow().width());
        var poster = read.poster().orElseThrow();
        assertEquals(ReadPicture.POSTER, poster.width());
        assertEquals(32, poster.height(), "50 x 1280/2000, its shape kept");
        byte[] px = poster.chain(poster.newest())[0];
        assertNear(new int[]{0, 0, 255}, px, poster.width(), 640, 16);
    }

    @Test
    void oneFrameMakesAVideoAsLongAsItIsShownAndNoPartIsLeft() throws IOException {
        Path gif = Files.write(dir.resolve("still.gif"), Gif.of(16, 16, new int[]{0, 0xFFFFFF}, -1,
                List.of(new byte[256]), new int[]{0}));
        Converted w = new ConvertPicture().run(new WriteCopy(1L, gif, Format.WEBM, 0));
        assertTrue(w.file().isPresent(), w.why());
        try (var files = Files.list(dir)) {
            assertTrue(files.noneMatch(x -> x.getFileName().toString().contains(".part")));
        }
    }

    /**
     * A picture within 8 x 8 cannot be a video: the AV1 encoder corrupts memory on one, so the recorder refuses it. It
     * is an answer that says why, with nothing left behind, and the process goes on (it used to end it, now and then).
     */
    @Test
    void aPictureTooSmallForAVideoIsRefusedWithWhy() throws IOException {
        Path gif = Files.write(dir.resolve("tiny.gif"), Gif.of(4, 4, new int[]{0, 0xFFFFFF}, -1,
                List.of(new byte[16]), new int[]{0}));
        Converted w = new ConvertPicture().run(new WriteCopy(1L, gif, Format.WEBM, 0));
        assertFalse(w.file().isPresent());
        assertTrue(w.why().contains("too small"), w.why());
        try (var files = Files.list(dir)) {
            assertEquals(1, files.count(), "nothing but the picture");
        }
    }

    @Test
    void transparentPixelsAreLaidOverTheBackgroundAsABrowserDrawsThem() {
        byte[] px = {(byte) 255, 0, 0, (byte) 255, 0, 0, (byte) 255, 0, 0, (byte) 255, 0, (byte) 128};
        MotionVideo.over(px, 0xFFFFFF);
        assertArrayEquals(new byte[]{(byte) 255, 0, 0, (byte) 255, (byte) 255, (byte) 255, (byte) 255, (byte) 255,
                (byte) 127, (byte) 255, (byte) 127, (byte) 255}, px);
        assertTrue(ReadPicture.transparent(new byte[]{1, 2, 3, (byte) 255, 1, 2, 3, (byte) 254}));
        assertFalse(ReadPicture.transparent(new byte[]{1, 2, 3, (byte) 255}));
    }

    private static void assertNear(int[] rgb, byte[] frame, int width, int x, int y) {
        int i = (y * width + x) * 4;
        for (int c = 0; c < 3; c++) {
            int got = frame[i + c] & 0xFF;
            assertEquals(rgb[c], got, 40, "channel " + c + " at " + x + "," + y);
        }
    }

    /**
     * The smallest GIF writer that will do for a test, since the stack writes none: each frame's indices sent as 8-bit
     * LZW codes with a clear code often enough that the code never grows, so no compression is needed to make one.
     */
    static final class Gif {

        private Gif() {
        }

        /**
         * A {@code w x h} GIF of {@code frames}, each a palette index per pixel, shown {@code delays} hundredths of a
         * second each; {@code transparent} the index that is transparent, or -1. Loops forever.
         */
        static byte[] of(int w, int h, int[] palette, int transparent, List<byte[]> frames, int[] delays) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            out.writeBytes("GIF89a".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
            short16(out, w);
            short16(out, h);
            int bits = 1;
            while ((1 << bits) < palette.length) {
                bits++;
            }
            out.write(0x80 | 0x70 | (bits - 1));
            out.write(0);
            out.write(0);
            for (int i = 0; i < (1 << bits); i++) {
                int c = i < palette.length ? palette[i] : 0;
                out.write((c >> 16) & 0xFF);
                out.write((c >> 8) & 0xFF);
                out.write(c & 0xFF);
            }
            if (frames.size() > 1) {
                out.writeBytes(new byte[]{0x21, (byte) 0xFF, 0x0B});
                out.writeBytes("NETSCAPE2.0".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
                out.writeBytes(new byte[]{3, 1, 0, 0, 0});
            }
            for (int f = 0; f < frames.size(); f++) {
                out.writeBytes(new byte[]{0x21, (byte) 0xF9, 4});
                out.write((1 << 2) | (transparent >= 0 ? 1 : 0));
                short16(out, delays[f]);
                out.write(Math.max(0, transparent));
                out.write(0);
                out.write(0x2C);
                short16(out, 0);
                short16(out, 0);
                short16(out, w);
                short16(out, h);
                out.write(0);
                out.write(7);
                ByteArrayOutputStream codes = new ByteArrayOutputStream();
                byte[] px = frames.get(f);
                for (int i = 0; i < px.length; i++) {
                    if (i % 100 == 0) {
                        codes.write(128);
                    }
                    codes.write(px[i]);
                }
                codes.write(129);
                byte[] data = codes.toByteArray();
                for (int at = 0; at < data.length; at += 255) {
                    int n = Math.min(255, data.length - at);
                    out.write(n);
                    out.write(data, at, n);
                }
                out.write(0);
            }
            out.write(0x3B);
            return out.toByteArray();
        }

        private static void short16(ByteArrayOutputStream out, int v) {
            out.write(v & 0xFF);
            out.write((v >> 8) & 0xFF);
        }
    }
}
