package dev.sibarum.pix.core;

import dev.sibarum.pix.core.Messages.PrefsRead;
import dev.sibarum.pix.core.Messages.ReadPrefs;
import dev.vexelray.framework.api.Job;
import dev.vexelray.gui.core.app.Settings;

/**
 * Read the settings, on the offload lane: a job, because the store is a file and a viewer's step may not ask it
 * (docs/settings.md). Asked when the main window opens, beside {@link Begin}, and in no order with it.
 */
@Job
public final class ReadSettings {

    private final Settings settings;

    public ReadSettings(Settings settings) {
        this.settings = settings;
    }

    public PrefsRead run(ReadPrefs r) {
        return new PrefsRead(PrefsStore.read(settings));
    }
}
