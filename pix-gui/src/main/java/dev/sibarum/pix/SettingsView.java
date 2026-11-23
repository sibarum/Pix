package dev.sibarum.pix;

import dev.sibarum.pix.core.Decoding;
import dev.sibarum.pix.core.Messages.ChangePrefs;
import dev.sibarum.pix.core.Messages.Prefs;
import dev.sibarum.pix.core.Messages.PrefsSaved;
import dev.vexelray.framework.api.Subscribe;
import dev.vexelray.framework.core.WindowCommand;
import dev.vexelray.gui.core.input.Shortcut;
import dev.vexelray.gui.keymap.Keymap;
import dev.vexelray.gui.widget.Segment;
import sibarum.atchung.Sender;
import sibarum.tactroller.api.Key;
import sibarum.tactroller.api.Modifier;

/**
 * The Settings window's view (docs/settings.md): Ctrl+, declared as the window it opens (Edit → Settings… is
 * {@link View}'s, which declares the title bar's menus), what the viewer says is set shown on the
 * {@link SettingsWindow}, and each touch of a control told back as {@link ChangePrefs}, which the viewer applies,
 * says and saves.
 *
 * <p>It decides nothing: a change is the settings as shown with the one thing touched changed, and the viewer's
 * {@link Prefs} is what the window then shows. A view of its own, keeping to its own widgets by their address, as
 * MainFrame's Settings window's is.
 */
@dev.vexelray.framework.api.View
final class SettingsView {

    /** The keymap's id for Settings…, which the menu's line names so it says the chord the person has for it. */
    static final String SETTINGS = "edit.settings";

    private final SettingsWindow page;
    private final Sender<ChangePrefs> change;

    SettingsView(SettingsWindow page, Keymap keys, Sender<WindowCommand> windows, Sender<ChangePrefs> change) {
        this.page = page;
        this.change = change;
        keys.action(SETTINGS, "Settings…", Shortcut.of(Key.COMMA, Modifier.CONTROL))
                .sends(windows, WindowCommand.show(SettingsWindow.KEY));
    }

    @Subscribe
    public void prefs(Prefs m) {
        page.show(m.prefs());
    }

    @Subscribe
    public void saved(PrefsSaved m) {
        page.problem(m.problem());
    }

    /** Video decoding chosen. */
    @Subscribe
    public void chose(Segment.Changed c) {
        if (c.segment().equals(page.decodingAddress()) && c.value() instanceof Decoding d) {
            change.send(new ChangePrefs(page.prefs().withDecoding(d)));
        }
    }
}
