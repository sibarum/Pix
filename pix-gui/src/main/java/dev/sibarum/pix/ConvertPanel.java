package dev.sibarum.pix;

import dev.sibarum.pix.core.Messages;
import dev.sibarum.pix.core.Messages.Conversion;
import dev.sibarum.pix.core.Messages.ConvertQueue;
import dev.sibarum.pix.core.Messages.Format;
import dev.sibarum.pix.core.Messages.Stage;
import dev.vexelray.canvas.Color;
import dev.vexelray.gui.core.Gui;
import dev.vexelray.gui.core.Node;
import dev.vexelray.gui.core.NodeEvent;
import dev.vexelray.gui.core.input.CursorShape;
import dev.vexelray.gui.core.input.InteractionState;
import dev.vexelray.gui.core.layout.LayoutEnums.AlignItems;
import dev.vexelray.gui.core.layout.LayoutEnums.Justify;
import dev.vexelray.gui.core.layout.Length;
import dev.vexelray.gui.core.style.Role;
import dev.vexelray.gui.widget.Button;
import dev.vexelray.gui.widget.ColorPicker;
import dev.vexelray.gui.widget.Progress;

/**
 * The format badge at the start of the bar, which is a button, and the Convert panel it opens over the stage's bottom
 * left, just above it (docs/convert.md, docs/convert-queue.md): a tile per format the stack can write, the picture's own
 * marked as what it is, a line on what the one chosen does, and Add to queue; under them, the queue, a row per
 * conversion with its bar, and Pause.
 *
 * <p>Like {@link Ui}, it holds no state but what it shows and where the pointer is on the badge; which formats are
 * offered, which is chosen, and which conversions the rows show is the view's.
 */
final class ConvertPanel {

    /** The panel's width, and the words in it. */
    static final Length WIDTH = Length.rem(22f);

    /** How many conversions the queue shows at once; the rest are counted under them. */
    static final int ROWS = 6;

    private final Gui gui;
    private final Node badge;
    private InteractionState badgeState = InteractionState.NORMAL;
    private boolean open;
    private boolean failed;
    private String format = "";
    private int busy;
    private final Node panel;
    private final Button close;
    private final Node row;
    private final Button[] tiles = new Button[Format.values().length];
    private final Node says;
    private final Node background;
    private final Node swatch;
    private final Button backgroundButton;
    private final ColorPicker picker;
    private boolean pickerOpen;
    private final Node buttons;
    private final Button save;
    private final Node queue;
    private final Node done;
    private final Button pause;
    private final Row[] rows = new Row[ROWS];
    private final Node more;
    private final Node queueButtons;
    private final Button retryFailed;
    private final Button clearDone;

    /** One conversion's row: what it is and where it has got, its bar, why it failed, and what can be done to it. */
    private record Row(Node node, Node label, Progress bar, Node why, Button first, Button remove) {
    }

    ConvertPanel(Gui gui) {
        this.gui = gui;
        badge = gui.text("").role("button").wordWrap(false).textSize(Ui.DETAIL_TEXT).bold()
                .padding(Length.rem(0.125f), Length.rem(0.5f)).corner(Length.rem(0.375f))
                .border(Length.dp(1f), Role.LINE).visible(false);
        gui.cursor(badge, CursorShape.POINTER);
        gui.landmark(Landmarks.FORMAT, badge);
        gui.hear(badge, NodeEvent.STATE, s -> {
            badgeState = s;
            paintBadge();
        });
        paintBadge();

        Node title = gui.text("Convert").wordWrap(false).textSize(TracePanel.TITLE_TEXT).bold()
                .textColor(Role.INK);
        close = new Button(gui, "Close").kind(Button.Kind.GHOST);
        gui.landmark(Landmarks.CONVERT_CLOSE, close.node());
        Node head = gui.row().width(Length.FILL).alignItems(AlignItems.CENTER).scroll(false, false)
                .children(title, gui.row().width(Length.grow(1f)).scroll(false, false), close.node());
        row = gui.row().gap(Length.rem(0.5f)).scroll(false, false);
        for (Format f : Format.values()) {
            tiles[f.ordinal()] = new Button(gui, f.label()).kind(Button.Kind.SECONDARY).toggle(true);
            gui.landmark(Landmarks.convertTo(f), tiles[f.ordinal()].node());
            row.append(tiles[f.ordinal()].node());
        }
        says = gui.text("").textSize(Ui.DETAIL_TEXT).textColor(Role.DIM).width(Length.FILL);

        // What shows through a transparent picture made a video: a swatch and its hex, which opens the picker under it.
        swatch = gui.box().size(Length.rem(1.25f), Length.rem(1.25f)).corner(Length.rem(0.25f))
                .border(Length.dp(1f), Role.LINE).scroll(false, false);
        backgroundButton = new Button(gui, "").kind(Button.Kind.SECONDARY);
        gui.landmark(Landmarks.CONVERT_BACKGROUND, backgroundButton.node());
        Node backgroundLabel = gui.text("Background").wordWrap(false).textSize(Ui.DETAIL_TEXT)
                .textColor(Role.INK);
        background = gui.row().width(Length.FILL).gap(Length.rem(0.5f)).alignItems(AlignItems.CENTER)
                .scroll(false, false).visible(false)
                .children(backgroundLabel, gui.row().width(Length.grow(1f)).scroll(false, false), swatch,
                        backgroundButton.node());
        picker = new ColorPicker(gui, Color.rgb(Messages.BLACK)).alpha(false).undoable(false).name("convert.background");
        picker.node().visible(false);
        gui.landmark(Landmarks.CONVERT_PICKER, picker.node());
        save = new Button(gui, "Add to queue").kind(Button.Kind.PRIMARY);
        gui.landmark(Landmarks.CONVERT_SAVE, save.node());
        buttons = gui.row().width(Length.FILL).justify(Justify.END).scroll(false, false).children(save.node());

        // The queue: how many are done and Pause, a row per conversion shown, how many more, and what to do to them all.
        done = gui.text("").wordWrap(false).textSize(Ui.DETAIL_TEXT).bold().textColor(Role.INK);
        gui.landmark(Landmarks.CONVERT_QUEUE_DONE, done);
        pause = new Button(gui, "Pause").kind(Button.Kind.SECONDARY);
        gui.landmark(Landmarks.CONVERT_PAUSE, pause.node());
        Node queueHead = gui.row().width(Length.FILL).alignItems(AlignItems.CENTER).scroll(false, false)
                .children(done, gui.row().width(Length.grow(1f)).scroll(false, false), pause.node());
        Node list = gui.column().width(Length.FILL).gap(Length.rem(0.5f)).scroll(false, false);
        for (int i = 0; i < ROWS; i++) {
            rows[i] = row(gui, i);
            list.append(rows[i].node());
        }
        more = gui.text("").wordWrap(false).textSize(Ui.DETAIL_TEXT).textColor(Role.DIM).visible(false);
        retryFailed = new Button(gui, "Retry failed").kind(Button.Kind.SECONDARY);
        gui.landmark(Landmarks.CONVERT_RETRY_FAILED, retryFailed.node());
        clearDone = new Button(gui, "Clear done").kind(Button.Kind.SECONDARY);
        gui.landmark(Landmarks.CONVERT_CLEAR_DONE, clearDone.node());
        queueButtons = gui.row().width(Length.FILL).justify(Justify.END).gap(Length.rem(0.5f)).scroll(false, false)
                .children(retryFailed.node(), clearDone.node());
        Node rule = gui.box().width(Length.FILL).height(Length.dp(1f)).background(Role.LINE).scroll(false, false);
        queue = gui.column().width(Length.FILL).gap(Length.rem(0.75f)).scroll(false, false).visible(false)
                .children(rule, queueHead, list, more, queueButtons);
        gui.landmark(Landmarks.CONVERT_QUEUE, queue);

        panel = gui.column().width(WIDTH).padding(Length.rem(1f)).gap(Length.rem(0.75f)).corner(Length.rem(0.5f))
                .background(Role.RAISED).border(Length.dp(1f), Role.LINE)
                .alignItems(AlignItems.START).scroll(false, false)
                .floatAt(Ui.MARGIN, Length.percent(100f)).visible(false)
                .children(head, row, says, background, picker.node(), buttons, queue);
        gui.landmark(Landmarks.CONVERT_PANEL, panel);
    }

    private static Row row(Gui gui, int i) {
        Node label = gui.text("").wordWrap(false).textSize(Ui.DETAIL_TEXT).textColor(Role.INK)
                .width(Length.grow(1f));
        Button first = new Button(gui, "Show").kind(Button.Kind.SECONDARY);
        Button remove = new Button(gui, "Remove").kind(Button.Kind.GHOST);
        gui.landmark(Landmarks.convertRow(i) + ".first", first.node());
        gui.landmark(Landmarks.convertRow(i) + ".remove", remove.node());
        Node top = gui.row().width(Length.FILL).gap(Length.rem(0.5f)).alignItems(AlignItems.CENTER)
                .scroll(false, false).children(label, first.node(), remove.node());
        Progress bar = new Progress(gui);
        bar.node().width(Length.FILL);
        Node why = gui.text("").textSize(Ui.DETAIL_TEXT).textColor(Role.DANGER).width(Length.FILL).visible(false);
        Node node = gui.column().width(Length.FILL).gap(Length.rem(0.25f)).scroll(false, false).visible(false)
                .children(top, bar.node(), why);
        gui.landmark(Landmarks.convertRow(i), node);
        return new Row(node, label, bar, why, first, remove);
    }

    /** The badge, which says the picture's format and opens the panel. */
    Node badge() {
        return badge;
    }

    /** The panel, floated at the stage's bottom left. */
    Node panel() {
        return panel;
    }

    /** What the badge says; empty hides it, for a file that is not a picture or while none is shown. */
    void format(String label) {
        format = label;
        badge.text(busy > 0 ? label + " · " + busy : label).visible(!label.isEmpty());
    }

    /** The panel shown, and the badge marked as what opened it; or neither. */
    void open(boolean open) {
        this.open = open;
        panel.visible(open);
        paintBadge();
    }

    /**
     * The top half, for a picture that can be converted; or, with {@code subject} false, only a line saying there is
     * nothing here to convert, so the queue under it can still be looked after.
     */
    void subject(boolean subject) {
        row.visible(subject);
        buttons.visible(subject);
        if (!subject) {
            says.text("Nothing here to convert.");
            background.visible(false);
            picker.node().visible(false);
            pickerOpen = false;
        }
    }

    /**
     * Format {@code f} offered or not, chosen or not, or the picture's own ({@code current}), which is marked and is
     * nothing to convert to.
     */
    void tile(Format f, boolean offered, boolean chosen, boolean current) {
        Button b = tiles[f.ordinal()];
        b.node().visible(offered || current);
        b.label(current ? f.label() + " · now" : f.label()).enabled(offered && !current).show(chosen);
    }

    /** What the chosen format does to this picture; what Add to queue says, and whether it can be pressed. */
    void says(String text, String saveLabel, boolean enabled) {
        says.text(text);
        save.label(saveLabel).enabled(enabled && !saveLabel.isEmpty());
    }

    /**
     * The queue, from conversion {@code from} on: how many are done, Pause or Resume, a row for each of up to
     * {@link #ROWS}, how many more there are before and after them, and Retry failed and Clear done where there is
     * something for them to do. The badge counts those not done and marks a failure.
     */
    void queue(ConvertQueue q, int from) {
        int size = q.items().size();
        queue.visible(size > 0);
        int finished = q.count(Stage.DONE);
        int open = q.count(Stage.WAITING) + q.count(Stage.RUNNING);
        int failures = q.count(Stage.FAILED);
        done.text("Queue · " + finished + " of " + size + " done" + (q.paused() ? " · paused" : ""));
        // Pause even with nothing waiting, so a batch can be gathered before any of it starts.
        pause.label(q.paused() ? "Resume" : "Pause");
        for (int i = 0; i < ROWS; i++) {
            int at = from + i;
            paintRow(rows[i], at < size ? q.items().get(at) : null, q.paused());
        }
        int before = from;
        int after = Math.max(0, size - from - ROWS);
        more.text((before > 0 ? before + " above" : "") + (before > 0 && after > 0 ? " · " : "")
                + (after > 0 ? after + " more below" : "")).visible(before > 0 || after > 0);
        retryFailed.node().visible(failures > 0);
        clearDone.node().visible(finished > 0);
        queueButtons.visible(failures > 0 || finished > 0);
        failed = failures > 0;
        busy = open;
        format(format);
        paintBadge();
    }

    private static void paintRow(Row r, Conversion c, boolean paused) {
        r.node().visible(c != null);
        if (c == null) {
            return;
        }
        String name = String.valueOf(c.path().getFileName());
        String to = c.file().map(f -> String.valueOf(f.getFileName())).orElse(c.to().label());
        r.label().text(name + " → " + to + " · " + c.stage().word());
        r.why().text(c.why()).visible(c.stage() == Stage.FAILED && !c.why().isEmpty());
        r.first().label(c.stage() == Stage.FAILED ? "Retry" : "Show");
        r.first().node().visible(c.stage() == Stage.DONE || c.stage() == Stage.FAILED);
        r.remove().node().visible(c.stage() == Stage.WAITING || c.stage() == Stage.FAILED);
        Progress bar = r.bar();
        if (c.stage() == Stage.RUNNING) {
            bar.indeterminate().state(Progress.State.RUNNING);
        } else if (c.stage() == Stage.WAITING) {
            bar.show(0.0).state(paused ? Progress.State.PAUSED : Progress.State.IDLE);
        } else {
            bar.show(1.0).state(c.stage() == Stage.FAILED ? Progress.State.FAILED : Progress.State.IDLE);
        }
    }

    /**
     * The background row: shown or not (a transparent picture made a video), the colour {@code rgb} ({@code 0xRRGGBB})
     * in its swatch and said as hex, and the picker under it open or not. The picker is told the colour only as it
     * opens, so a drag in it is never written back over.
     */
    void background(boolean shown, int rgb, boolean picking) {
        background.visible(shown);
        swatch.background(Color.rgb(rgb));
        backgroundButton.label(String.format("#%06X", rgb & 0xFFFFFF));
        boolean open = shown && picking;
        if (open && !pickerOpen) {
            picker.show(Color.rgb(rgb));
        }
        pickerOpen = open;
        picker.node().visible(open);
    }

    /** The colour {@code c} as {@code 0xRRGGBB}. */
    static int rgb(Color c) {
        return channel(c.r()) << 16 | channel(c.g()) << 8 | channel(c.b());
    }

    private static int channel(float v) {
        return Math.round(Math.max(0f, Math.min(1f, v)) * 255f);
    }

    String backgroundAddress() {
        return backgroundButton.address();
    }

    String pickerAddress() {
        return picker.address();
    }

    String tileAddress(Format f) {
        return tiles[f.ordinal()].address();
    }

    String saveAddress() {
        return save.address();
    }

    String closeAddress() {
        return close.address();
    }

    String pauseAddress() {
        return pause.address();
    }

    String retryFailedAddress() {
        return retryFailed.address();
    }

    String clearDoneAddress() {
        return clearDone.address();
    }

    /** Row {@code i}'s Show or Retry. */
    String firstAddress(int i) {
        return rows[i].first().address();
    }

    /** Row {@code i}'s Remove. */
    String removeAddress(int i) {
        return rows[i].remove().address();
    }

    /**
     * The badge's plate: in the accent while the panel is open, lifted under the pointer, pressed at once; its words in
     * the danger colour while a conversion has failed.
     */
    private void paintBadge() {
        Role plate = open ? Role.HIGHLIGHT : Role.WELL;
        badge.background(badgeState == InteractionState.NORMAL ? plate : plate.at(badgeState))
                .textColor(open ? Role.ACCENT : failed ? Role.DANGER : Role.INK);
    }
}
