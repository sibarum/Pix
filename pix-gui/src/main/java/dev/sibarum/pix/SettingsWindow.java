package dev.sibarum.pix;

import dev.sibarum.pix.core.Decoding;
import dev.sibarum.pix.core.Messages.Preferences;
import dev.vexelray.framework.shell.Window;
import dev.vexelray.gui.core.Gui;
import dev.vexelray.gui.core.Node;
import dev.vexelray.gui.core.layout.LayoutEnums.AlignItems;
import dev.vexelray.gui.core.layout.LayoutEnums.Direction;
import dev.vexelray.gui.core.layout.Length;
import dev.vexelray.gui.core.style.Role;
import dev.vexelray.gui.widget.Segment;

/**
 * The Settings window (docs/settings.md): each setting changed as it is touched, with no OK, and closing the window
 * keeps everything. A satellite of the main window, declared by name ({@code Recipes.settingsWindow}), opened by
 * Edit → Settings… or Ctrl+, as a {@code WindowCommand}, as MainFrame's is.
 *
 * <p>Holds no state of its own: every control shows what the viewer last said ({@link #show}, with each widget's
 * {@code show}, which is not the person's change and so says nothing), and the person's touches reach
 * {@link SettingsView} as the widgets' own messages. Nothing is rebuilt, so nothing changes in one frame. Until the
 * viewer has said what is set, which it does once the store is read, the controls are shown and cannot be touched:
 * there is nothing yet to change from.
 */
final class SettingsWindow {

    /** The window's name, in a {@code WindowCommand}, in the settings file where its place is kept, and to a script. */
    static final String KEY = "settings";
    static final String TITLE = "Settings";
    static final int W = 520;
    static final int H = 300;

    /** The labels' column. */
    static final Length LABEL_W = Length.rem(7f);

    private final Gui gui;
    private final Segment<Decoding> decoding;
    private final Node decodingSays;
    private final Node problem;

    /** What was last shown: what a control's change is made from. */
    private Preferences shown = Preferences.DEFAULT;

    SettingsWindow(Window window) {
        gui = window.gui();
        decoding = new Segment<Decoding>(gui);
        for (Decoding d : Decoding.values()) {
            decoding.option(d.label(), d);
        }
        decoding.name(Landmarks.SETTINGS_DECODING);
        decoding.show(shown.decoding());
        decoding.node().disabled(true);
        gui.landmark(Landmarks.SETTINGS_DECODING, decoding.node());
        decodingSays = gui.text(shown.decoding().says()).textSize(Ui.DETAIL_TEXT).textColor(Role.DIM)
                .width(Length.FILL);
        gui.landmark(Landmarks.SETTINGS_DECODING_SAYS, decodingSays);
        problem = gui.text("").textSize(Ui.DETAIL_TEXT).textColor(Role.DANGER).width(Length.FILL).visible(false);
        gui.landmark(Landmarks.SETTINGS_PROBLEM, problem);

        Node body = gui.column().width(Length.FILL).height(Length.grow(1f)).padding(Length.rem(1f))
                .gap(Length.rem(0.75f)).alignItems(AlignItems.START).scroll(false, true)
                .children(row("Video decoding", gui.column().width(Length.grow(1f)).gap(Length.rem(0.35f))
                        .alignItems(AlignItems.START).children(decoding.node(), decodingSays)), problem);
        Node root = gui.root().direction(Direction.COLUMN).background(Role.PAGE);
        if (window.titleBar() != null) {
            root.children(window.titleBar().node(), body);
        } else {
            root.children(body);
        }
    }

    /** A label and its control, side by side, the label at the control's top. */
    private Node row(String label, Node control) {
        Node name = gui.text(label).wordWrap(false).width(LABEL_W).textSize(Ui.NAME_TEXT).textColor(Role.DIM);
        return gui.row().width(Length.FILL).gap(Length.rem(0.75f)).alignItems(AlignItems.START).scroll(false, false)
                .children(name, control);
    }

    /** Show what the viewer says is set, without telling anyone; the controls can be touched from now on. */
    void show(Preferences p) {
        decoding.show(p.decoding());
        decoding.node().disabled(false);
        decodingSays.text(p.decoding().says());
        shown = p;
    }

    /** Show why the last save failed, or nothing when it was saved. */
    void problem(String why) {
        problem.text(why).visible(!why.isBlank());
    }

    /** What is set now, as last shown: what the view makes a change from. */
    Preferences prefs() {
        return shown;
    }

    String decodingAddress() {
        return decoding.address();
    }

    /** This window's tree: for a test. */
    Gui gui() {
        return gui;
    }
}
