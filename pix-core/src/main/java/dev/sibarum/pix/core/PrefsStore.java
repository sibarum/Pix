package dev.sibarum.pix.core;

import dev.sibarum.pix.core.Messages.Preferences;
import dev.vexelray.gui.core.app.Settings;

/**
 * The settings as the store keeps them (docs/settings.md): read by {@link ReadSettings} and written by
 * {@link SaveSettings}, the two jobs that touch the file, and nothing else.
 *
 * <p>Nothing read here stops a launch: a value that is missing or malformed is the first run's.
 */
final class PrefsStore {

    static final String DECODING = "video.decoding";

    private PrefsStore() {
    }

    static Preferences read(Settings s) {
        Preferences first = Preferences.DEFAULT;
        return new Preferences(Decoding.keyed(s.getString(DECODING, "")).orElse(first.decoding()));
    }

    /** Every setting into the store, and saved. */
    static void write(Settings s, Preferences p) {
        s.putString(DECODING, p.decoding().key());
        s.save();
    }
}
