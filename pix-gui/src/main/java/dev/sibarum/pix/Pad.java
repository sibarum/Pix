package dev.sibarum.pix;

import dev.vexelray.gui.core.Gui;
import dev.vexelray.gui.core.Node;
import dev.vexelray.gui.core.NodeEvent;
import dev.vexelray.gui.core.input.CursorShape;
import dev.vexelray.gui.core.input.InteractionState;
import dev.vexelray.gui.core.layout.LayoutEnums.AlignItems;
import dev.vexelray.gui.core.layout.LayoutEnums.Justify;
import dev.vexelray.gui.core.layout.Length;
import dev.vexelray.gui.core.style.Role;
import dev.vexelray.gui.icons.Icon;
import dev.vexelray.gui.icons.IconView;
import dev.vexelray.gui.widget.IconButton;

/**
 * The bar's transforms: the zoom's readout as a button, and the pad it opens upward over the picture, laid out as a
 * remote's keys rather than a menu's lines.
 *
 * <h2>The pad</h2>
 *
 * <p>Nine keys in three rows, one rounded square cut by narrow grooves:
 *
 * <pre>
 *   ↺   +   ↻        turn left    zoom in       turn right
 *   ⇆  Fit  ⇅        mirror ↔     fit (how      mirror ↕
 *   ⟲   −   1:1      upright      large it is)  zoom out    actual size
 * </pre>
 *
 * <p>Up and down are the zoom, as a remote's volume. The turns are at the top corners, the mirrors on the sides they
 * flip between, and the two ways back below: as the file is, and its own pixels. The middle is round, the remote's OK,
 * and says how large the picture is going to be; pressed, it fits it.
 *
 * <p><b>The shapes are the clip's, not drawn.</b> The keys are square cells; the pad clips them to its own corner,
 * whose radius is one key, so each corner key is a quarter of a disc about the pad's middle key's corner, and the edge
 * keys keep their straight sides. The grooves are the pad's own fill showing between them. A key's hover fill is
 * clipped the same way, so it lights exactly the key's shape.
 *
 * <p>Built in the {@code TREE} phase with the rest of the window; the view opens and places it ({@link #open},
 * {@link #at}), and hears its keys by their addresses. It holds no state but where the pointer is on the two buttons
 * it paints itself, as {@link Ui} does the name.
 */
final class Pad {

    /** A key's side, the groove between two, and the pad's whole side: three keys and two grooves. */
    static final float KEY_REM = 2.5f;
    static final float GROOVE_REM = 0.125f;
    static final float SIDE_REM = 3 * KEY_REM + 2 * GROOVE_REM;

    /** Between the pad and the button that opened it. */
    static final float LIFT_REM = 0.5f;

    /** A key's icon. */
    static final Length KEY_ICON = Length.rem(1.25f);

    /**
     * A corner key's icon, from its inner sides: the quarter disc is narrow near its corner and its icon sits toward
     * the pad's middle, as far in as keeps the whole icon inside the arc.
     */
    private static final Length CORNER_INSET = Length.rem(0.3f);

    private final Gui gui;
    private final Node node;
    private final IconButton zoomIn;
    private final IconButton zoomOut;
    private final IconButton turnCw;
    private final IconButton turnCcw;
    private final IconButton mirrorH;
    private final IconButton mirrorV;
    private final IconButton upright;
    private final IconButton actual;
    /** The middle key, round, saying how large the picture is going to be; and the words in it. */
    private final Node fit;
    private final Node fitLevel;
    private InteractionState fitState = InteractionState.NORMAL;

    /** The bar's button, the zoom's readout and a chevron, which opens the pad; and its words. */
    private final Node button;
    private final Node level;
    private final IconView chevron;
    private InteractionState buttonState = InteractionState.NORMAL;
    private boolean open;

    Pad(Gui gui) {
        this.gui = gui;
        turnCcw = key(gui, Icon.ROTATE_CCW, "Turn counter-clockwise", "Turn counter-clockwise (Shift+R)");
        zoomIn = key(gui, Icon.ZOOM_IN, "Zoom in", "Zoom in (=)");
        turnCw = key(gui, Icon.ROTATE_CW, "Turn clockwise", "Turn clockwise (R)");
        mirrorH = key(gui, Icon.MIRROR_H, "Mirror left to right", "Mirror left to right (H)");
        mirrorV = key(gui, Icon.MIRROR_V, "Mirror top to bottom", "Mirror top to bottom (V)");
        upright = key(gui, Icon.ORIENTATION_RESET, "Upright", "Upright, as the file is");
        zoomOut = key(gui, Icon.ZOOM_OUT, "Zoom out", "Zoom out (−)");
        actual = key(gui, Icon.SCALE, "Actual size", "Actual size (1)");
        gui.landmark(Landmarks.PAD_TURN_CCW, turnCcw.node());
        gui.landmark(Landmarks.PAD_ZOOM_IN, zoomIn.node());
        gui.landmark(Landmarks.PAD_TURN_CW, turnCw.node());
        gui.landmark(Landmarks.PAD_MIRROR_H, mirrorH.node());
        gui.landmark(Landmarks.PAD_MIRROR_V, mirrorV.node());
        gui.landmark(Landmarks.PAD_UPRIGHT, upright.node());
        gui.landmark(Landmarks.PAD_ZOOM_OUT, zoomOut.node());
        gui.landmark(Landmarks.PAD_ACTUAL, actual.node());

        // The corner keys' icons toward the middle, so they sit in the wide part of their quarter disc.
        corner(turnCcw, Justify.END, AlignItems.END);
        corner(turnCw, Justify.START, AlignItems.END);
        corner(upright, Justify.END, AlignItems.START);
        corner(actual, Justify.START, AlignItems.START);

        fitLevel = gui.text(Ui.FIT).wordWrap(false).textSize(Ui.DETAIL_TEXT).hitInert(true);
        fit = gui.box().role("button").size(Length.rem(KEY_REM), Length.rem(KEY_REM))
                .corner(Length.rem(KEY_REM / 2f)).justify(Justify.CENTER).alignItems(AlignItems.CENTER)
                .scroll(false, false).children(fitLevel);
        gui.landmark(Landmarks.PAD_FIT, fit);
        gui.cursor(fit, CursorShape.POINTER);
        gui.hear(fit, NodeEvent.STATE, s -> {
            fitState = s;
            paintFit();
        });
        paintFit();
        // The round key in a cell of the groove's colour, so the keys around it meet it across a groove too.
        Node middle = gui.box().size(Length.rem(KEY_REM), Length.rem(KEY_REM)).scroll(false, false).children(fit);

        node = gui.column().gap(Length.rem(GROOVE_REM))
                .corner(Length.rem(KEY_REM)).clip(true).background(Role.WELL)
                .border(Length.dp(1f), Role.LINE).elevation(Length.rem(0.75f)).scroll(false, false)
                .floatAt(Length.ZERO, Length.ZERO).visible(false)
                .children(row(gui, cell(gui, turnCcw), cell(gui, zoomIn), cell(gui, turnCw)),
                        row(gui, cell(gui, mirrorH), middle, cell(gui, mirrorV)),
                        row(gui, cell(gui, upright), cell(gui, zoomOut), cell(gui, actual)));
        gui.landmark(Landmarks.PAD, node);

        level = gui.text(Ui.FIT).wordWrap(false).textSize(Ui.DETAIL_TEXT).hitInert(true);
        chevron = IconView.of(gui, Icon.CHEVRON_UP).size(Length.rem(0.75f));
        chevron.node().hitInert(true);
        // As wide as its longest word, so what is beside it stays put as it changes.
        Node words = gui.row().width(Ui.ZOOM_LEVEL_W).justify(Justify.CENTER).alignItems(AlignItems.CENTER)
                .scroll(false, false).hitInert(true).children(level);
        button = gui.row().role("button").height(Ui.TOOL).padding(Length.ZERO, Length.rem(0.375f))
                .gap(Length.rem(0.125f)).alignItems(AlignItems.CENTER).corner(Length.rem(0.35f))
                .scroll(false, false).children(words, chevron.node());
        gui.landmark(Landmarks.TRANSFORM, button);
        gui.landmark(Landmarks.ZOOM, level);
        gui.cursor(button, CursorShape.POINTER);
        gui.hear(button, NodeEvent.STATE, s -> {
            buttonState = s;
            paintButton();
        });
        paintButton();
    }

    /** A key: an icon button as large as its cell, square, so the pad's clip gives it its shape. */
    private static IconButton key(Gui gui, Icon icon, String name, String tip) {
        IconButton b = new IconButton(gui, icon, name).size(Length.rem(KEY_REM), KEY_ICON).tip(tip);
        b.node().corner(Length.ZERO);
        return b;
    }

    /** A corner key's icon toward the pad's middle: {@code across} and {@code down} say which way. */
    private static void corner(IconButton b, Justify across, AlignItems down) {
        b.node().justify(across).alignItems(down).padding(CORNER_INSET);
    }

    /** A key in its cell, which is the key's fill at rest: the button itself is clear until the pointer is on it. */
    private static Node cell(Gui gui, IconButton b) {
        return gui.box().size(Length.rem(KEY_REM), Length.rem(KEY_REM)).background(Role.RAISED).scroll(false, false)
                .children(b.node());
    }

    private static Node row(Gui gui, Node... cells) {
        return gui.row().gap(Length.rem(GROOVE_REM)).scroll(false, false).children(cells);
    }

    /** The pad, floated over the window by the view. */
    Node node() {
        return node;
    }

    /** The bar's button that opens it. */
    Node button() {
        return button;
    }

    /** The round middle key, which fits the picture. */
    Node fit() {
        return fit;
    }

    /** The pad open, its button marked as on; or closed. */
    void open(boolean open) {
        this.open = open;
        node.visible(open);
        chevron.icon(open ? Icon.CHEVRON_DOWN : Icon.CHEVRON_UP);
        paintButton();
    }

    /** The pad's top left corner, in rem from the window's. The layout keeps it inside the window. */
    void at(float xRem, float yRem) {
        node.floatAt(Length.rem(xRem), Length.rem(yRem));
    }

    /** What the zoom says, on the bar's button and in the middle key. */
    void level(String text) {
        level.text(text);
        fitLevel.text(text);
    }

    /**
     * Which keys can do anything to the picture shown: {@code turns}, the quarter turns and upright; {@code mirrors},
     * the mirrors, which a drawing cannot take (FN-45).
     */
    void can(boolean turns, boolean mirrors) {
        turnCw.enabled(turns);
        turnCcw.enabled(turns);
        upright.enabled(turns);
        mirrorH.enabled(turns && mirrors);
        mirrorV.enabled(turns && mirrors);
    }

    String zoomInAddress() {
        return zoomIn.address();
    }

    String zoomOutAddress() {
        return zoomOut.address();
    }

    String turnCwAddress() {
        return turnCw.address();
    }

    String turnCcwAddress() {
        return turnCcw.address();
    }

    String mirrorHAddress() {
        return mirrorH.address();
    }

    String mirrorVAddress() {
        return mirrorV.address();
    }

    String uprightAddress() {
        return upright.address();
    }

    String actualAddress() {
        return actual.address();
    }

    /** The middle key: raised as the others, its words in the accent; lit under the pointer, deeper while pressed. */
    private void paintFit() {
        fit.background(fitState == InteractionState.NORMAL ? Role.RAISED
                : fitState == InteractionState.PRESSED ? Role.SELECTION.at(fitState) : Role.SELECTION);
        fitLevel.textColor(fitState == InteractionState.NORMAL ? Role.ACCENT : Role.INK);
    }

    /**
     * The bar's button as a ghost, as the tools beside it are: no fill at rest, lit under the pointer; open, its words
     * and chevron in the accent, as a toggle that is on.
     */
    private void paintButton() {
        InteractionState s = buttonState;
        button.background(s == InteractionState.NORMAL ? Role.NONE
                : s == InteractionState.PRESSED ? Role.SELECTION.at(s) : Role.SELECTION);
        level.textColor(open ? Role.ACCENT : Role.INK);
        chevron.tint(open ? Role.ACCENT : s == InteractionState.NORMAL ? Role.DIM : Role.INK);
    }
}
