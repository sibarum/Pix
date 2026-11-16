package dev.sibarum.pix.core;

import dev.sibarum.pix.core.Messages.Pictured;
import dev.sibarum.pix.core.Messages.Read;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A sound file read: what it is, and nothing to see. The read opens it with no device and closes it again, so what it
 * answers holds nothing open; the view cues the track. Real FFmpeg, on a WAV written here.
 */
class SoundFileTest {

    @TempDir
    Path dir;

    @Test
    void aSoundFileIsReadAsSoundWithNoFeed() throws IOException {
        Path wav = Files.write(dir.resolve("tone.wav"), wav(8_000, 4_000));
        Pictured p = new ReadPicture(null).run(new Read(wav));
        assertTrue(p.sound(), p.identity());
        assertEquals("PCM sound · mono · 8 kHz", p.identity());
        assertTrue(p.feed().isEmpty(), "nothing to see");
        assertTrue(p.plays().isEmpty(), "plays is a picture's frames, and a sound has none");
        assertTrue(p.bytes() > 0);
    }

    @Test
    void aFileNamedAsSoundThatIsNotSaysWhy() throws IOException {
        Path text = Files.writeString(dir.resolve("notes.mp3"), "not an mp3 at all");
        Pictured p = new ReadPicture(null).run(new Read(text));
        assertFalse(p.sound());
        assertEquals("not sound", p.identity());
        assertTrue(p.feed().isEmpty());
    }

    @Test
    void aPictureIsNotSound() throws IOException {
        Path gif = Files.write(dir.resolve("dot.gif"), MotionVideoTest.Gif.of(4, 4, new int[]{0, 0xFFFFFF}, -1,
                java.util.List.of(new byte[16]), new int[]{0}));
        assertFalse(new ReadPicture(null).run(new Read(gif)).sound());
    }

    /** {@code samples} of a 440 Hz tone at {@code rate}, mono 16-bit PCM in a RIFF WAVE file. */
    private static byte[] wav(int rate, int samples) {
        ByteBuffer b = ByteBuffer.allocate(44 + 2 * samples).order(ByteOrder.LITTLE_ENDIAN);
        b.put("RIFF".getBytes()).putInt(36 + 2 * samples).put("WAVE".getBytes());
        b.put("fmt ".getBytes()).putInt(16).putShort((short) 1).putShort((short) 1).putInt(rate).putInt(2 * rate)
                .putShort((short) 2).putShort((short) 16);
        b.put("data".getBytes()).putInt(2 * samples);
        for (int i = 0; i < samples; i++) {
            b.putShort((short) Math.round(8_000 * Math.sin(2 * Math.PI * 440 * i / rate)));
        }
        return b.array();
    }
}
