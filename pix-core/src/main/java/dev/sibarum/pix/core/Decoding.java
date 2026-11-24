package dev.sibarum.pix.core;

import java.util.Optional;

/**
 * How a video is decoded, the Settings window's first setting (docs/settings.md): the graphics card's decoder where it
 * has one for the video, falling back to the CPU's by itself, or the CPU's always. Automatic never stops a video
 * playing: where the GPU's decoder cannot, the CPU's does, and the person is not asked.
 */
public enum Decoding {

    AUTOMATIC("Automatic", "The graphics card decodes a video where it can, and the CPU where it cannot."),
    CPU("CPU only", "The CPU decodes every video, and the graphics card only shows it.");

    private final String label;
    private final String says;

    Decoding(String label, String says) {
        this.label = label;
        this.says = says;
    }

    /** What the Settings window calls it. */
    public String label() {
        return label;
    }

    /** The line under the choice, saying what it does. */
    public String says() {
        return says;
    }

    /** Whether the GPU's decoder may be used: what the codec is told when a video is played ({@code Player.gpuDecoding}). */
    public boolean gpuAllowed() {
        return this == AUTOMATIC;
    }

    /** What the store keeps: the constant's name, so a label reworded later still reads back. */
    String key() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    /** The choice the store's {@code text} names; none for text that names none, which reads as the first run's. */
    static Optional<Decoding> keyed(String text) {
        for (Decoding d : values()) {
            if (d.key().equals(text)) {
                return Optional.of(d);
            }
        }
        return Optional.empty();
    }
}
