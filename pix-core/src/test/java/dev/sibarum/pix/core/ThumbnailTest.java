package dev.sibarum.pix.core;

import dev.sibarum.pix.core.Messages.ReadThumb;
import dev.sibarum.pix.core.Messages.Thumb;
import dev.sibarum.pix.core.Messages.Thumbnailed;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A thumbnail that cannot be made is a cell with nothing in it, never a throw: a job that throws halts Rasterware, and
 * the filmstrip reads every file in the folder, broken ones too.
 */
class ThumbnailTest {

    @TempDir
    Path dir;

    @Test
    void aThrowWhileMakingOneIsNoThumbnail() {
        Path p = dir.resolve("bad.png");
        Thumb t = ReadPicture.safely(p, () -> {
            throw new ArrayIndexOutOfBoundsException("a codec reading past a truncated row");
        });
        assertEquals(p, t.path());
        assertTrue(t.feed().isEmpty());
    }

    @Test
    void runningOutOfHeapOrStackIsNoThumbnail() {
        Path p = dir.resolve("huge.png");
        assertTrue(ReadPicture.safely(p, () -> {
            throw new OutOfMemoryError("a header that claims 100000 x 100000");
        }).feed().isEmpty());
        assertTrue(ReadPicture.safely(p, () -> {
            throw new StackOverflowError();
        }).feed().isEmpty());
        assertTrue(ReadPicture.safely(p, () -> null).feed().isEmpty(), "nothing made is none");
    }

    @Test
    void aBrokenBuildStillHalts() {
        assertThrows(NoClassDefFoundError.class, () -> ReadPicture.safely(dir.resolve("x.png"), () -> {
            throw new NoClassDefFoundError("dev/vexelray/codec/Missing");
        }));
    }

    @Test
    void garbageNamedAsAPictureOrAVideoIsNoThumbnail() throws IOException {
        byte[] noise = new byte[4096];
        new Random(42).nextBytes(noise);
        for (String name : new String[] {"noise.png", "noise.jpg", "noise.webp", "noise.gif", "noise.mp4"}) {
            Path p = Files.write(dir.resolve(name), noise);
            Thumbnailed t = new ReadThumbnail().run(new ReadThumb(p));
            assertEquals(p, t.thumb().path(), name);
            assertTrue(t.thumb().feed().isEmpty(), name);
        }
    }

    @Test
    void aPngCutShortIsNoThumbnail() throws IOException {
        byte[] head = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0, 0, 0, 13, 'I', 'H', 'D', 'R',
                0, 0, 0x10, 0, 0, 0, 0x10, 0, 8, 6, 0, 0, 0};
        Path p = Files.write(dir.resolve("cut.png"), head);
        assertTrue(new ReadThumbnail().run(new ReadThumb(p)).thumb().feed().isEmpty());
    }
}
