package dev.sibarum.pix;

import dev.sibarum.pix.Keys.ArrowKey;
import dev.sibarum.pix.Keys.EscKey;
import dev.sibarum.pix.Keys.FitKey;
import dev.sibarum.pix.Keys.FrameKey;
import dev.sibarum.pix.Keys.LensKey;
import dev.sibarum.pix.Keys.MuteKey;
import dev.sibarum.pix.Keys.ShuffleKey;
import dev.sibarum.pix.Keys.TurnKey;
import dev.sibarum.pix.core.Messages.Shuffle;
import dev.sibarum.pix.Keys.PlayKey;
import dev.sibarum.pix.Keys.VolumeKey;
import dev.sibarum.pix.Keys.ConvertKey;
import dev.sibarum.pix.Keys.DetailsKey;
import dev.sibarum.pix.Keys.LayersKey;
import dev.sibarum.pix.Keys.TraceKey;
import dev.sibarum.pix.Keys.ZoomKey;
import dev.sibarum.pix.core.Messages.Caption;
import dev.sibarum.pix.core.Messages.Clear;
import dev.sibarum.pix.core.Messages.Edge;
import dev.sibarum.pix.core.Messages.Filmstrip;
import dev.sibarum.pix.core.Messages.Go;
import dev.sibarum.pix.core.Messages.Hold;
import dev.sibarum.pix.core.Messages.HoldThumb;
import dev.sibarum.pix.core.Messages.Open;
import dev.sibarum.pix.core.Messages.Pictured;
import dev.sibarum.pix.core.Messages.Plays;
import dev.sibarum.pix.core.Messages.Release;
import dev.sibarum.pix.core.Messages.ReleaseThumb;
import dev.sibarum.pix.core.Messages.Show;
import dev.sibarum.pix.core.Messages.Span;
import dev.sibarum.pix.core.Messages.Step;
import dev.sibarum.pix.core.Messages.Thumb;
import dev.sibarum.pix.core.Messages.Convert;
import dev.sibarum.pix.core.Messages.Act;
import dev.sibarum.pix.core.Messages.ConvertQueue;
import dev.sibarum.pix.core.Messages.QueueAct;
import dev.sibarum.pix.core.Messages.Format;
import dev.sibarum.pix.core.Messages.SaveRoles;
import dev.sibarum.pix.core.Messages.SaveTrace;
import dev.sibarum.pix.core.Messages.TraceSettings;
import dev.sibarum.pix.core.Messages.Written;
import dev.sibarum.pix.core.Messages.Traced;
import dev.sibarum.pix.core.Messages.Tracing;
import dev.vexelray.codec.image.Motion;
import dev.vexelray.codec.image.Stamp;
import dev.vexelray.codec.audio.Sounds;
import dev.vexelray.codec.audio.Track;
import dev.vexelray.codec.image.gui.Player;
import dev.vexelray.codec.video.Footage;
import dev.vexelray.framework.api.Draw;
import dev.vexelray.framework.api.Subscribe;
import dev.vexelray.framework.core.CloseRequested;
import dev.vexelray.framework.core.ThemeShifted;
import dev.vexelray.framework.core.Timer;
import dev.vexelray.framework.core.WindowCommand;
import dev.vexelray.framework.core.WindowFullScreen;
import dev.vexelray.gui.core.Drawn;
import dev.vexelray.gui.core.Feed;
import dev.vexelray.gui.core.Feeds;
import dev.vexelray.gui.core.Frame;
import dev.vexelray.gui.core.Gui;
import dev.vexelray.gui.core.ImageSdg;
import dev.vexelray.gui.core.style.SdgRoles;
import dev.vexelray.fields.sdg.Sdg;
import dev.vexelray.gui.core.Node;
import dev.vexelray.gui.core.NodeEvent;
import dev.vexelray.gui.core.input.CursorShape;
import dev.vexelray.gui.core.input.ClickEvent;
import dev.vexelray.gui.core.input.DragEvent;
import dev.vexelray.gui.core.layout.SemanticSnapshot;
import sibarum.tactroller.api.MouseButton;
import dev.vexelray.gui.core.input.Menu;
import dev.vexelray.gui.core.input.PinchEvent;
import dev.vexelray.gui.core.input.Shortcut;
import dev.vexelray.gui.keymap.Keymap;
import dev.vexelray.gui.core.layout.NodeLayout;
import dev.vexelray.gui.widget.Button;
import dev.sibarum.pix.core.Messages;
import dev.vexelray.gui.widget.ColorPicker;
import dev.vexelray.gui.widget.Segment;
import dev.vexelray.gui.widget.Slider;
import sibarum.atchung.Sender;
import sibarum.atchung.Topic;
import sibarum.probe.Log;
import sibarum.tactroller.api.Key;
import sibarum.tactroller.api.Modifier;

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The view: the picture the viewer chose, fitted to the window and looked at closely, and the keys that step through
 * the folder. A {@code @View}, so it runs on the GUI thread, in each frame's widget tick.
 *
 * <h2>It decides nothing about the folder</h2>
 *
 * <p>Which picture is wanted, which are read and which kept is the {@code Viewer}'s. This shows what it is told
 * ({@link Show}, {@link Caption}) and turns keys into messages ({@link Step}, {@link Edge}, {@link Open}), declared
 * once as chords: nothing of the application runs at a key press. Even a dialog is the viewer's to ask for.
 *
 * <h2>It holds the pictures</h2>
 *
 * <p>A picture arrives as a feed a job wrote, which is a handle to pixels on their way to the screen and so cannot sit
 * in the viewer's state. The view keeps each one it is told to {@link Hold}, shows one when told to, and closes it when
 * told to {@link Release} it, which is what lets the renderer give back its texture. The viewer never releases the one
 * shown.
 *
 * <h2>It is how the picture is looked at</h2>
 *
 * <p>The wheel zooms about the pointer, a drag moves the picture, 0 fits it again: a {@link Lens}, which is the view's
 * own, since nothing else needs to know. Told and asked halves (vexelray-gui's frame-contract.md): each gesture
 * replaces the lens in {@link #state}, and {@link #draw} reads it at every frame's moment and sets the picture's scale
 * and offset, due again while a gesture eases. Nothing is laid out again for a zoom: the picture keeps its fitted box,
 * drawn larger and elsewhere.
 *
 * <h2>It keeps the bar's words fitting</h2>
 *
 * <p>The name is cut in the middle by the layout itself ({@code Ellipsis}). The details go whole when they do not fit
 * ({@link Details}), which needs their widths: each is heard as it is laid out, and kept while it is hidden, so a bar
 * that widens again knows what fits without showing anything to find out. New words are all shown at once and given
 * way a frame later, once they have been measured.
 *
 * <h2>It fills the filmstrip</h2>
 *
 * <p>How many cells fit is the view's to know ({@link Strip}), so it tells the viewer how far either side that reaches
 * ({@code Span}), and shows what the viewer says is there ({@code Filmstrip}) from the thumbnails it is told to hold,
 * each a feed of its own. A click on one asks for that picture by its path ({@code Go}).
 *
 * <h2>It fades the controls</h2>
 *
 * <p>The bar and the arrows fade once the pointer has rested, and come back when it moves or a step shows another name
 * ({@link Fade}). The root hears the pointer anywhere in the window and that it left; each control, that the pointer is
 * on it, which holds them. Drawn by the asked half beside the lens, so nothing runs while the pointer rests until the
 * moment the fade starts. Keep shown holds them and moves the bar off the picture.
 */
@dev.vexelray.framework.api.View
final class View {

    /**
     * Layout px of wheel per notch: the framework's scroll step, three em at the 16 px em. The wheel reaches a view as
     * a distance, not as notches (framework-notes FN-6).
     */
    static final float NOTCH_PX = 48f;

    /**
     * What the asked half draws: the layer in front and how its picture is looked at, the other layer and how a step
     * threw the one picture in and the other out, the controls and how far they are shown, and the filmstrip's cells
     * and how far along a step glides them, and the shades of what comes and goes; and the trace compared with the
     * picture, drawn as it is. {@code playing} is the picture shown when it plays (an animated GIF, WebP or APNG, or a
     * video), whose frame due the asked half shows, and its place on the seek track; null when it is still.
     */
    record Drawing(Node picture, Node leaving, Lens lens, Toss toss, List<Node> faded, Fade fade, List<Node> cells,
                   Glide glide, List<Shade> shades, Compare compare, Peel peel, Playing playing) {
    }

    /**
     * A picture that plays, as the asked half draws it: its feed, whose frame due it shows; one pass in ms; and the seek
     * track's fill ({@code head}), {@code range} px wide, the track's width, moved on from all to the left over a pass.
     * Its player keeps the feed's time, so this holds no clock. {@code poster} is the still of its first frame and
     * {@code frames} the node its feed is drawn on, over it: the poster is shown until the player has handed a frame
     * over, then the frames alone, for good once the view has seen one landed ({@code landed}). So a seek, after which
     * the feed has no frame due until the new place's first lands, leaves the last frame up rather than the first frame
     * (black, in a film that fades in) cut in for a moment.
     *
     * <p>A sound file has no feed ({@code feed}, {@code poster} and {@code frames} null), and its track's time is not
     * the asked half's to read, so the view reads it a few times a second ({@link PlayTick}) and hands it over as where
     * it was ({@code atMillis}), when ({@code atNanos}, by {@code System.nanoTime}) and whether it was running: the
     * asked half moves the playhead on from there, and the next reading corrects it. {@code passMillis} is then its
     * length.
     */
    record Playing(Feed feed, long passMillis, Node head, float range, Node poster, Node frames, boolean landed,
                   long atMillis, long atNanos, boolean running) {

        /** A picture that plays, kept in time by its feed. */
        Playing(Feed feed, long passMillis, Node head, float range, Node poster, Node frames, boolean landed) {
            this(feed, passMillis, head, range, poster, frames, landed, 0L, 0L, false);
        }
    }

    /**
     * While a sound file or a picture that plays is shown, a few times a second: a sound file's time read again, the seek
     * track shown once its length is known; and whether either has failed, which is then said in the stage's note. A
     * message rather than the player's {@code changed} callback or a clock's, so nothing of Rasterware's runs off its
     * lane.
     */
    record PlayTick() {
        static final Topic<PlayTick> TOPIC = Topic.edge(PlayTick.class);
    }

    /**
     * How often a sound file's time is read again, its playhead running on by the frame's clock between; and so how soon
     * a player that failed is said to have.
     */
    private static final Duration PLAY_TICK = Duration.ofMillis(250);

    /**
     * A drawing's layers, one node each, back first: {@code count} of them drawn at the picture's zoom and offset, each
     * {@code step} px further down and right than the one behind it, at {@code shrink} of the picture's size so the fan
     * fits the stage, faint but for {@code picked} (-1: none picked,
     * all whole). None drawn, the picture is; any, the picture is not, since they are it.
     */
    /** How much of a layer not picked is drawn while one is: enough to see where it lies. */
    static final float FAINT = 0.45f;

    record Peel(List<Node> nodes, int count, float step, float shrink, int picked) {
    }

    /**
     * The trace, drawn at the picture's zoom and offset, and moved {@code shift} px across and {@code drop} px down from the
     * top left of the box right of the split, where it is laid out, to where the picture is ({@link TracePanel}); and the line, {@code lineShift} px left, so its
     * middle is on the split.
     */
    record Compare(Node traced, float shift, float drop, Node line, float lineShift) {
    }

    /**
     * Which way round the picture in front is shown: upright for each picture shown, and upright again while the Trace or
     * Layers panel is open, which draw the file's own way round over it.
     */
    private Turn turn = Turn.UPRIGHT;

    /** The Trace panel's settings, the trace shown, where the split is (0 to 1 of the stage), and what is out. */
    private boolean tracing;
    private TraceSettings settings = TraceSettings.FIRST;
    private Traced traced;
    private float split = 0.5f;
    private boolean splitting;
    private boolean saving;
    private final Sender<Tracing> tracingOut;
    private final Sender<SaveTrace> saveTrace;

    /** The Convert panel: open or not, the format chosen in it, and the sender its Save asks with. */
    private boolean converting;
    private Format chosen = Format.PNG;
    private final Sender<Convert> convertOut;
    /** The queue as the viewer last said it, the first of it the panel shows, and the sender a press in it asks with. */
    private ConvertQueue queue = ConvertQueue.EMPTY;
    private int queueFrom;
    private final Sender<QueueAct> queueAct;
    /** What a transparent picture made a video is laid on, {@code 0xRRGGBB}, kept between pictures; its picker open. */
    private int background = Messages.BLACK;
    private boolean picking;

    /**
     * The Layers panel: open or not, the drawing it shows, each layer's role as set and as saved, the layer picked (-1
     * none), the peel and how far apart, the light page, a drawing a layer as drawn, and the sender Save roles asks with.
     */
    private boolean layering;
    private Sdg drawingShown;
    private List<String> roles = new ArrayList<>();
    private List<String> rolesSaved = List.of();
    private int picked = -1;
    private boolean peeled = true;
    private float apart = 1f;
    private boolean lightPage;
    private final ImageSdg[] images = new ImageSdg[LayersPanel.MOST_DRAWN];
    private final Sender<SaveRoles> saveRolesOut;

    /** Whether the Details panel is open. */
    private boolean informing;

    private final Gui gui;
    private final Ui ui;
    private final Sender<Step> step;
    private final Sender<Shuffle> shuffle;
    private final Sender<Span> span;
    private final Sender<Open> open;
    private final Sender<WindowCommand> window;

    /** Whether the main window is full screen, as the framework last said. */
    private boolean full;

    /** What each detail says, its width as last laid out, and which are drawn; the dot's width; the room. */
    private final String[] said = {"", "", ""};
    private final float[] widths = new float[Details.COUNT];
    private boolean[] drawn = new boolean[Details.COUNT];
    private float dotW;
    private float room;

    /** The view's drawn state, replaced at each gesture, read by {@link #draw} on every frame. */
    Drawing state;

    /** The pictures held, by path. */
    private final Map<Path, Pictured> held = new HashMap<>();

    /** The thumbnails held, by path; what the filmstrip shows; how many cells it has, and the radius last told. */
    private final Map<Path, Thumb> thumbs = new HashMap<>();
    private Filmstrip strip = new Filmstrip(List.of(), 0);
    private int cells;
    private int radius;

    /** The bar's content width and a rem, in px, as last laid out: what the strip is sized from. */
    private float barW;
    private float remPx;
    /** The bar's zoom's width, px, as last laid out, which the strip leaves it. */
    private float zoomW;

    /** The picture shown; null before the first. */
    private Pictured shown;
    /** How far Shift with , or . goes, and an arrow on a video, in ms: 0.1's. */
    private static final long SECOND_MS = 1_000L;
    private static final long SKIP_MS = 5_000L;
    /** How long a skip's place is gone on from by the next, rather than the feed's time (FN-39). */
    private static final long AIM_NANOS = 500_000_000L;
    /** Where the last skip sent the picture playing, in ms into a pass, or -1; and when, by {@code System.nanoTime}. */
    private long aimed = -1;
    private long aimedNanos;
    /**
     * What the log is told about a picture playing, to tell a seek that stalls it from one that does not: the arrows heard
     * since the last {@link PlayTick} (more than a hand presses in a tick is a key repeating that should not), and where
     * the player was at the last tick and for how many it has not moved while it says it plays.
     */
    private int arrowsThisTick;
    private long tickPosition = -1;
    private int stillTicks;
    private static final int ARROWS_A_TICK = 4;
    private static final int STALLED_TICKS = 8;
    /**
     * How many ticks a player that says it plays may hand over no frame, with none ahead, before it is taken for hung
     * ({@link #watchHung}): 8 s. The newest stamp at the last tick and the ticks it has stood; and whether the picture
     * shown has been played again once already for it, which a second hang in the same showing fails.
     */
    private static final int HUNG_TICKS = 32;
    private int hungTicks;
    private long hungStamp = Long.MIN_VALUE;
    private boolean replayed;
    private static final Log LOG = Log.of("pix.play");

    /** Playing the picture shown into its feed, when it is one that plays; null otherwise. */
    private Player player;
    /** Playing the sound file shown, cued when it was shown; null otherwise. Closed when it stops being shown. */
    private Track track;
    /**
     * Its length, -1 until its file is open and says; where its time was last read, when, and whether it was running
     * ({@link Playing}); and the ticks that read it again while it is shown.
     */
    private long heardLength = -1;
    private long heardAt;
    private long heardNanos;
    private boolean heardRunning;
    private final Timer timer;
    private Timer.Scheduled ticking;
    /**
     * How loud a video is heard, 0 to 1, and whether it is muted: carried from one video to the next, as 0.1's were.
     * Not kept between runs until Rasterware has settings. And whether the one playing has sound, which shows them.
     */
    private float volume = 1f;
    private boolean muted;
    private boolean sounding;
    /** How far ↑ and ↓ turn a video's sound up or down: 0.1's 5%. */
    private static final float VOLUME_STEP = 0.05f;
    /** The seek track's left edge and width in client px: measured. */
    private float seekX;
    private float seekW;
    /**
     * Whether the view has seen a frame of the picture playing landed on its feed, read at a {@link PlayTick}; from then
     * its poster is never shown again ({@link Playing}), so a seek leaves the last frame up. Forgotten with the player.
     */
    private boolean landed;

    /** Which of the two layers is in front, and the picture each draws, null for none. */
    private int front;
    private final Pictured[] onLayer = new Pictured[2];

    /** Pictures let go while a layer still drew them, closed once none does ({@link #letGo}). */
    private final List<Pictured> closing = new ArrayList<>();

    /**
     * The feeds a player has played into and let go, by identity: never played into again. A feed keeps the stamps, the
     * stale floor and the time its last player left in it, and the worker it was played from may write on for a moment
     * after its close; a new player begins as if the feed showed only its first frame, at stamp 0. So its frames were
     * not due until the feed's time reached where the last one stopped, or never, below an old seek's floor: the picture
     * froze. A picture shown again is given a new empty feed instead ({@link #renewed}).
     */
    private final Set<Feed> spent = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
    /** Spent feeds no picture holds any more, closed once no layer draws them ({@link #closeLetGo}). */
    private final List<Feed> retired = new ArrayList<>();
    /** Where a picture that plays is given a new feed: the window's device; none in a tree no window shows. */
    private final Feeds feeds;

    /** The stage's size in layout px, as last laid out. */
    private float stageW;
    private float stageH;

    /** Where the pointer last was over the stage, from its centre, layout px: what the wheel zooms about. */
    private float pointerX;
    private float pointerY;

    /** Whether a pinch is in flight on the stage, which the wheel then leaves alone. */
    private boolean pinching;

    /**
     * How far each thing Rasterware shows and hides itself is shown ({@link Shade}): each cell, then each cell's thumbnail,
     * and the note. The thumbnails drawn at the last painting, so one read since fades up. The words are left to the
     * framework, whose own motion already carries a change of them.
     */
    private static final int THUMBS = Strip.MOST;
    private static final int NOTE = 2 * Strip.MOST;
    private final Shade[] shades = new Shade[NOTE + 1];
    private Set<Path> thumbsDrawn = Set.of();

    /** Whether the pointer is on each of {@link Ui#controls}, and whether Keep shown is on. */
    private final boolean[] over = new boolean[4];
    private boolean kept;

    /**
     * The pad of transforms open over the bar; its button's left edge and width, and the bar's top, px, as last laid
     * out: the pad opens centred over the one and clear of the other.
     */
    private boolean transforming;
    private float padButtonX;
    private float padButtonW;
    private float barY;

    View(Gui gui, Keymap keys, Ui ui, Sender<Step> step, Sender<Edge> edge, Sender<Go> go, Sender<Span> span,
         Sender<Open> open, Sender<WindowCommand> window, Sender<FitKey> fitKey, Sender<ZoomKey> zoomKey,
         Sender<EscKey> escKey, Sender<TraceKey> traceKey, Sender<Tracing> tracingOut, Sender<SaveTrace> saveTrace,
         Sender<ConvertKey> convertKey, Sender<Convert> convertOut, Sender<QueueAct> queueAct, Sender<LayersKey> layersKey,
         Sender<SaveRoles> saveRolesOut, Sender<DetailsKey> detailsKey, Sender<PlayKey> playKey,
         Sender<LensKey> lensKey, Sender<FrameKey> frameKey, Sender<ArrowKey> arrowKey, Sender<VolumeKey> volumeKey,
         Sender<MuteKey> muteKey, Sender<TurnKey> turnKey, Sender<ShuffleKey> shuffleKey, Sender<Shuffle> shuffle,
         Timer timer, Feeds feeds) {
        this.feeds = feeds;
        this.shuffle = shuffle;
        this.timer = timer;
        this.saveRolesOut = saveRolesOut;
        this.convertOut = convertOut;
        this.queueAct = queueAct;
        this.gui = gui;
        this.ui = ui;
        this.tracingOut = tracingOut;
        this.saveTrace = saveTrace;
        this.window = window;
        this.step = step;
        this.span = span;
        this.open = open;
        gui.hear(ui.bar(), NodeEvent.RESIZE, layout -> {
            barW = layout.content().w();
            barY = layout.rect().y();
            if (transforming) {
                placePad();
            }
            sizeStrip();
        });
        gui.hear(ui.zoomNode(), NodeEvent.RESIZE, layout -> {
            zoomW = layout.rect().w();
            sizeStrip();
        });
        gui.hear(ui.keepNode(), NodeEvent.RESIZE, layout -> {
            if (measured(layout)) {
                remPx = layout.rect().w() / Ui.TOOL_REM;
                sizeStrip();
                if (transforming) {
                    placePad();
                }
            }
        });
        // The pad of transforms: its button opens and closes it, it follows its button as the bar moves, its round
        // middle key fits the picture, and a click anywhere else closes it. The tree's clicks are read for that, in a
        // mailbox of the widgets' tick as MainFrame reads them, since a click away is a click on something else.
        gui.hear(ui.pad().button(), NodeEvent.CLICK, c -> transform(!transforming));
        gui.hear(ui.pad().button(), NodeEvent.RESIZE, layout -> {
            if (measured(layout)) {
                padButtonX = layout.rect().x();
                padButtonW = layout.rect().w();
                if (transforming) {
                    placePad();
                }
            }
        });
        gui.hear(ui.pad().fit(), NodeEvent.CLICK, c -> fitKey(new FitKey()));
        gui.mailbox(gui.clicks(), this::clicked, 64);
        for (int i = 0; i < Strip.MOST; i++) {
            int at = i;
            gui.hear(ui.cell(i), NodeEvent.CLICK, c -> {
                int p = Strip.path(at, cells, strip.at(), strip.paths().size());
                if (p >= 0) {
                    go.send(new Go(strip.paths().get(p)));
                }
            });
        }
        for (int i = 0; i < Strip.MOST; i++) {
            shades[i] = Shade.at(ui.cell(i), 0f);
            shades[THUMBS + i] = Shade.at(ui.thumb(i), 1f);
        }
        shades[NOTE] = Shade.at(ui.noteNode(), 0f);
        this.state = new Drawing(ui.layer(0), ui.layer(1), Lens.fitted(0f, 0f, 0f, 0f), Toss.NONE,
                ui.faded(), Fade.shown(System.nanoTime()), ui.cells(), Glide.NONE, List.of(shades),
                new Compare(ui.tracePanel().traced(), 0f, 0f, ui.tracePanel().line(), 0f),
                new Peel(ui.layersPanel().drawnNodes(), 0, 0f, 1f, -1), null);
        // The window's root hears the pointer anywhere in it, and that it left; each control, that it rests there.
        gui.hear(gui.root(), NodeEvent.POINTER, p -> {
            if (p.over()) {
                wake();
            } else {
                fade(kept || transforming ? state.fade().held(System.nanoTime()) : state.fade().gone(System.nanoTime()));
            }
        });
        Node[] controls = ui.controls();
        for (int i = 0; i < controls.length; i++) {
            int at = i;
            gui.hear(controls[i], NodeEvent.POINTER, p -> {
                over[at] = p.over();
                wake();
            });
        }
        gui.hear(ui.stage(), NodeEvent.RESIZE, layout -> {
            stageW = layout.rect().w();
            stageH = layout.rect().h();
            refit();
            compare();
            if (layering) {
                drawLayers();
                peel();
            }
        });
        gui.hear(ui.stage(), NodeEvent.POINTER, p -> {
            pointerX = p.localX() - p.nodeW() / 2f;
            pointerY = p.localY() - p.nodeH() / 2f;
            gui.cursor(ui.stage(), splitting || nearLine(p.localX()) ? CursorShape.RESIZE_HORIZONTAL
                    : CursorShape.DEFAULT);
        });
        gui.hear(ui.stage(), NodeEvent.WHEEL, w -> {
            // Windows may hand a pinch to the window as Ctrl+wheel as well: while one is in flight, it zooms once.
            if (!pinching) {
                look(state.lens().wheel(-w.dy() / NOTCH_PX, pointerX, pointerY, System.nanoTime()));
            }
        });
        gui.hear(ui.stage(), NodeEvent.PINCH, p -> {
            pinching = p.phase() != PinchEvent.Phase.END;
            look(state.lens().pinched(p.scale(), pointerX, pointerY, System.nanoTime()));
        });
        // A drag that starts on the trace's line moves the line; any other moves the picture.
        gui.hear(ui.stage(), NodeEvent.DRAG, d -> {
            if (d.phase() == DragEvent.Phase.START) {
                splitting = nearLine(d.x() - d.nodeX());
            } else if (d.phase() == DragEvent.Phase.MOVE && splitting) {
                split(split + d.dx() / Math.max(1f, stageW));
            } else if (d.phase() == DragEvent.Phase.MOVE) {
                look(state.lens().moved(d.dx(), d.dy()));
            } else {
                splitting = false;
            }
        });
        // Every window-wide command is the keymap's, so Key bindings… lists it and the person can change its chords.
        // The id is what their changes are stored under, so it is the part to keep stable.
        // The arrows are a video's while one is shown (5 s on and back) and step the folder otherwise; PgUp and PgDn
        // always step it. Next and Previous keep their ids, so a chord the person gave them stays theirs.
        keys.action("view.next", "Next picture", Shortcut.of(Key.PAGE_DOWN)).sends(step, new Step(1));
        keys.action("view.previous", "Previous picture", Shortcut.of(Key.PAGE_UP)).sends(step, new Step(-1));
        keys.action("view.forward", "Next picture, or a video 5 s on", Shortcut.of(Key.RIGHT))
                .sends(arrowKey, new ArrowKey(1));
        keys.action("view.back", "Previous picture, or a video 5 s back", Shortcut.of(Key.LEFT))
                .sends(arrowKey, new ArrowKey(-1));
        keys.action("view.first", "First picture", Shortcut.of(Key.HOME)).sends(edge, new Edge(false));
        keys.action("view.last", "Last picture", Shortcut.of(Key.END)).sends(edge, new Edge(true));
        keys.action("file.open", "Open a picture", Shortcut.of(Key.O, Modifier.CONTROL)).sends(open, new Open(false));
        keys.action("file.open-folder", "Open a folder", Shortcut.of(Key.O, Modifier.CONTROL, Modifier.SHIFT))
                .sends(open, new Open(true));
        gui.hear(ui.nameNode(), NodeEvent.CLICK, c -> open.send(new Open(false)));
        keys.action("window.full-screen", "Full screen", Shortcut.of(Key.F11))
                .sends(window, WindowCommand.toggleFullScreen(CloseRequested.MAIN));
        keys.action("window.leave", "Leave full screen, or close", Shortcut.of(Key.ESCAPE)).sends(escKey, new EscKey());
        // The stage's own: Previous and Next take their double clicks, so pressing one twice quickly only steps twice.
        gui.hear(ui.stage(), NodeEvent.DOUBLE_CLICK,
                c -> window.send(WindowCommand.toggleFullScreen(CloseRequested.MAIN)));
        keys.action("view.fit", "Fit the picture", Shortcut.of(Key.DIGIT_0)).sends(fitKey, new FitKey());
        keys.action("view.play", "Pause, or play on", Shortcut.of(Key.SPACE)).sends(playKey, new PlayKey());
        keys.action("view.frame-back", "A frame back", Shortcut.of(Key.COMMA)).sends(frameKey, new FrameKey(-1, false));
        keys.action("view.frame-on", "A frame on", Shortcut.of(Key.PERIOD)).sends(frameKey, new FrameKey(1, false));
        keys.action("view.second-back", "A second back", Shortcut.of(Key.COMMA, Modifier.SHIFT))
                .sends(frameKey, new FrameKey(-1, true));
        keys.action("view.second-on", "A second on", Shortcut.of(Key.PERIOD, Modifier.SHIFT))
                .sends(frameKey, new FrameKey(1, true));
        keys.action("view.louder", "A video louder", Shortcut.of(Key.UP)).sends(volumeKey, new VolumeKey(1));
        keys.action("view.quieter", "A video quieter", Shortcut.of(Key.DOWN)).sends(volumeKey, new VolumeKey(-1));
        keys.action("view.mute", "Mute, or unmute", Shortcut.of(Key.M)).sends(muteKey, new MuteKey());
        gui.hear(ui.seek(), NodeEvent.RESIZE, layout -> {
            if (measured(layout)) {
                seekX = layout.rect().x();
                seekW = layout.rect().w();
                retimeSeek();
            }
        });
        gui.hear(ui.seek(), NodeEvent.CLICK, c -> seekAt(c.x()));
        keys.action("view.trace", "Trace to SDG", Shortcut.of(Key.T)).sends(traceKey, new TraceKey());
        keys.action("view.convert", "Convert to another format", Shortcut.of(Key.C))
                .sends(convertKey, new ConvertKey());
        gui.hear(ui.convertPanel().badge(), NodeEvent.CLICK, c -> convertKey.send(new ConvertKey()));
        keys.action("view.layers", "Layers of a drawing", Shortcut.of(Key.L)).sends(layersKey, new LayersKey());
        keys.action("view.details", "Details of the picture", Shortcut.of(Key.I)).sends(detailsKey, new DetailsKey());
        for (int r = 0; r < LayersPanel.MOST_LISTED; r++) {
            int row = r;
            gui.hear(ui.layersPanel().row(r), NodeEvent.CLICK, c -> pickRow(row));
        }
        keys.action("view.zoom-in", "Larger controls",
                Shortcut.of(Key.EQUAL, Modifier.CONTROL), Shortcut.of(Key.NUMPAD_ADD, Modifier.CONTROL))
                .sends(zoomKey, new ZoomKey(1));
        keys.action("view.zoom-out", "Smaller controls",
                Shortcut.of(Key.MINUS, Modifier.CONTROL), Shortcut.of(Key.NUMPAD_SUBTRACT, Modifier.CONTROL))
                .sends(zoomKey, new ZoomKey(-1));
        keys.action("view.zoom-reset", "Controls as they started",
                Shortcut.of(Key.DIGIT_0, Modifier.CONTROL), Shortcut.of(Key.NUMPAD_0, Modifier.CONTROL))
                .sends(zoomKey, new ZoomKey(0));
        keys.action("view.picture-in", "Zoom the picture in", Shortcut.of(Key.EQUAL), Shortcut.of(Key.NUMPAD_ADD))
                .sends(lensKey, new LensKey(1));
        keys.action("view.picture-out", "Zoom the picture out", Shortcut.of(Key.MINUS),
                Shortcut.of(Key.NUMPAD_SUBTRACT)).sends(lensKey, new LensKey(-1));
        keys.action("view.actual-size", "The picture at its own pixels", Shortcut.of(Key.DIGIT_1))
                .sends(lensKey, new LensKey(0));
        keys.action("view.shuffle", "Shuffle the folder, or put it back in name order", Shortcut.of(Key.S))
                .sends(shuffleKey, new ShuffleKey());
        keys.action("view.turn-cw", "Turn the picture clockwise", Shortcut.of(Key.R))
                .sends(turnKey, TurnKey.CLOCKWISE);
        keys.action("view.turn-ccw", "Turn the picture counter-clockwise", Shortcut.of(Key.R, Modifier.SHIFT))
                .sends(turnKey, TurnKey.COUNTER_CLOCKWISE);
        keys.action("view.mirror-h", "Mirror the picture left to right", Shortcut.of(Key.H))
                .sends(turnKey, TurnKey.MIRROR_H);
        keys.action("view.mirror-v", "Mirror the picture top to bottom", Shortcut.of(Key.V))
                .sends(turnKey, TurnKey.MIRROR_V);

        // The title bar's menus: each line sends what its chord does, and says the chord the person has for it.
        WindowCommand newSdg = WindowCommand.show(NewSdgWindow.KEY);
        ui.menus(
                Menu.builder()
                        .submenu("New", Menu.builder().item("SDG…", window, newSdg).command(NewSdgView.NEW_SDG).build())
                        .item("Open…", open, new Open(false)).command("file.open")
                        .build(),
                Menu.builder()
                        .item("Convert to…", convertKey, new ConvertKey()).command("view.convert")
                        .separator()
                        .item("Settings…", window, WindowCommand.show(SettingsWindow.KEY))
                        .command(SettingsView.SETTINGS)
                        .build(),
                Menu.builder()
                        .item("Zoom In", lensKey, new LensKey(1)).command("view.picture-in")
                        .item("Zoom Out", lensKey, new LensKey(-1)).command("view.picture-out")
                        .item("Actual Size", lensKey, new LensKey(0)).command("view.actual-size")
                        .item("Fill Window", fitKey, new FitKey()).command("view.fit")
                        .item("Shuffle", shuffleKey, new ShuffleKey()).command("view.shuffle")
                        .item("Rotate Clockwise", turnKey, TurnKey.CLOCKWISE).command("view.turn-cw")
                        .item("Rotate Counter-Clockwise", turnKey, TurnKey.COUNTER_CLOCKWISE).command("view.turn-ccw")
                        .item("Mirror Horizontally", turnKey, TurnKey.MIRROR_H).command("view.mirror-h")
                        .item("Mirror Vertically", turnKey, TurnKey.MIRROR_V).command("view.mirror-v")
                        .build());

        gui.hear(ui.details(), NodeEvent.RESIZE, layout -> {
            room = layout.content().w();
            giveWay();
        });
        for (int i = 0; i < Details.COUNT; i++) {
            int at = i;
            gui.hear(ui.item(i), NodeEvent.RESIZE, layout -> {
                if (measured(layout)) {
                    widths[at] = layout.rect().w();
                    giveWay();
                }
            });
        }
        gui.hear(ui.dot(Details.BYTES), NodeEvent.RESIZE, layout -> {
            if (measured(layout)) {
                dotW = layout.rect().w();
                giveWay();
            }
        });
    }

    @Subscribe
    public void hold(Hold m) {
        // A picture held again in its own place (read again after Rasterware wrote over it) lets the old one go even
        // while it is shown: letGo keeps its feed until no layer draws it, and the viewer shows the new one next.
        Pictured was = held.put(m.picture().path(), m.picture());
        if (was != null && was != m.picture()) {
            letGo(was);
        }
    }

    /**
     * A picture shown is fitted, in the middle, whatever the one before was zoomed to. From a side, and with a picture
     * before it, it is thrown in on the other layer while that one is flung out from wherever it is drawn now, mid-throw
     * as well. Otherwise, a picture after another fades up over it while that one fades where it is, and over nothing
     * from nothing: nothing is swapped in one frame.
     */
    @Subscribe
    public void show(Show m) {
        Pictured asked = held.get(m.path());
        if (asked == null) {
            return;
        }
        Pictured p = renewed(asked);
        long now = System.nanoTime();
        Feed feed = p.feed().orElse(null);
        Pictured before = onLayer[front];
        Toss toss = Toss.NONE;
        Toss was = state.toss();
        Lens.Pose from = drawnAt(now);
        if (m.side() != 0 && feed != null && before != null && before != asked) {
            toss = Toss.thrown(m.side(), now, stageW, from, was.inOpacity(now));
            if (asked == onLayer[1 - front] && was.moving(now)) {
                // The picture going out, wanted back: from where it has got to, as far as it is still shown.
                toss = new Toss(m.side(), now, stageW, was.out(now), was.outOpacity(now), from, was.inOpacity(now));
            }
            front = 1 - front;
        } else if (before != asked) {
            toss = Toss.crossfade(now, from, was.inOpacity(now));
            front = 1 - front;
        } else {
            ui.layer(1 - front, null, null, null, 0f, 0f, Turn.UPRIGHT);
            onLayer[1 - front] = null;
        }
        turn = Turn.UPRIGHT;
        Fit fit = fitted(p, stageW, stageH);
        ui.layer(front, feed, p.drawing().orElse(null), p.poster().orElse(null), fit.widthPercent(),
                fit.heightPercent(), turn);
        ui.front(front);
        ui.note(feed == null ? p.identity() : null);
        shades[NOTE] = shades[NOTE].toward(feed == null ? 1f : 0f, now);
        onLayer[front] = feed == null ? null : p;
        shown = p;
        // Settings' Video decoding, as the viewer said it with this picture: the codec reads it when the player opens.
        Player.gpuDecoding(m.decoding().gpuAllowed());
        replayed = false;
        play(p);
        state = new Drawing(ui.layer(front), ui.layer(1 - front), Lens.fitted(acrossPx(fit), downPx(fit), stageW, stageH),
                toss, state.faded(), state.fade(), state.cells(), state.glide(), List.of(shades), state.compare(), state.peel(),
                playing());
        closeLetGo();
        sayZoom();
        if (tracing) {
            retrace();
            compare();
        }
        ui.convertPanel().format(badge(p));
        if (converting) {
            // The panel stays open through the folder: its top half follows the picture shown, the queue stays.
            picking = false;
            chosen = firstChoice();
            paintConvert();
        }
        ui.kind(traceable(p), p.drawing().isPresent());
        if (transforming) {
            paintPad();
        }
        if (informing) {
            paintDetails();
        }
        if (layering && p.drawing().isPresent()) {
            loadLayers();
        } else {
            closeLayers();
        }
        say(Details.KIND, p.identity());
        say(Details.BYTES, Details.bytes(p.bytes()));
        showSaid();
    }

    /**
     * Nothing shown: a folder opened with no pictures. The picture from before fades where it is, and stays held until
     * it is released.
     */
    @Subscribe
    public void clear(Clear m) {
        long now = System.nanoTime();
        shown = null;
        play(null);
        Toss toss = Toss.crossfade(now, drawnAt(now), state.toss().inOpacity(now));
        front = 1 - front;
        ui.layer(front, null, null, null, 0f, 0f, Turn.UPRIGHT);
        onLayer[front] = null;
        shades[NOTE] = shades[NOTE].toward(0f, now);
        state = new Drawing(ui.layer(front), ui.layer(1 - front), state.lens(), toss, state.faded(), state.fade(),
                state.cells(), state.glide(), List.of(shades), state.compare(), state.peel(), null);
        closeLetGo();
        closeTrace();
        ui.convertPanel().format("");
        if (converting) {
            paintConvert();
        }
        closeLayers();
        ui.kind(false, false);
        closeDetails();
        say(Details.KIND, "");
        say(Details.BYTES, "");
        showSaid();
    }

    @Subscribe
    public void release(Release m) {
        Pictured p = held.get(m.path());
        if (p != null && p != shown) {
            held.remove(m.path());
            letGo(p);
        }
    }

    /**
     * The name wanted and its place. The details are the picture shown's, so a name wanted before its picture is read
     * has none until it is.
     */
    @Subscribe
    public void caption(Caption m) {
        ui.name(m.name(), m.title());
        ui.splash(m.name().isEmpty());
        if (m.name().isEmpty()) {
            transform(false);   // its button goes with the splash, so nothing is left to close it
        }
        if (shown == null || !m.name().equals(String.valueOf(shown.path().getFileName()))) {
            say(Details.KIND, "");
            say(Details.BYTES, "");
        }
        say(Details.PLACE, m.place());
        showSaid();
        wake();
    }

    /**
     * What the filmstrip shows. A step moves the pictures along, so the cells take their new thumbnails and glide them
     * from where they were drawn ({@link Glide}); the cells themselves stay where layout puts them.
     */
    @Subscribe
    public void filmstrip(Filmstrip m) {
        int shift = Strip.shift(strip.paths(), strip.at(), m.paths(), m.at());
        strip = m;
        paintStrip(shift != 0);
        float slot = (Strip.CELL_W + Strip.GAP) * remPx;
        Glide glide = state.glide().shifted(shift, slot, slot * (cells / 2), System.nanoTime());
        state = new Drawing(state.picture(), state.leaving(), state.lens(), state.toss(), state.faded(), state.fade(),
                state.cells(), glide, state.shades(), state.compare(), state.peel(), state.playing());
    }

    /** A thumbnail to keep; one held already for that picture is put back, and closed once nothing draws it. */
    @Subscribe
    public void holdThumb(HoldThumb m) {
        Thumb was = thumbs.put(m.thumb().path(), m.thumb());
        paintStrip();
        if (was != null && was != m.thumb()) {
            close(was);
        }
    }

    @Subscribe
    public void releaseThumb(ReleaseThumb m) {
        Thumb t = thumbs.remove(m.path());
        if (t != null) {
            paintStrip();
            close(t);
        }
    }

    /** The main window full screen, or back: the title bar goes with it, and comes back. */
    @Subscribe
    public void fullScreen(WindowFullScreen m) {
        if (m.main()) {
            full = m.on();
            ui.fullScreen(full);
        }
    }

    /** Esc leaves full screen; in the window, it closes Rasterware, by the route the close button takes. */
    @Subscribe
    public void escKey(EscKey k) {
        if (transforming) {
            transform(false);
            return;
        }
        if (informing) {
            closeDetails();
            return;
        }
        if (layering) {
            closeLayers();
            return;
        }
        if (converting) {
            closeConvert();
            return;
        }
        if (tracing) {
            closeTrace();
            return;
        }
        window.send(full ? WindowCommand.windowed(CloseRequested.MAIN) : WindowCommand.close(CloseRequested.MAIN));
    }

    @Subscribe
    public void fitKey(FitKey k) {
        look(state.lens().fit(System.nanoTime()));
    }

    /** S: the viewer asked to shuffle the folder by a seed drawn now, or to put it back in name order. */
    @Subscribe
    public void shuffleKey(ShuffleKey k) {
        shuffle.send(new Shuffle(System.nanoTime()));
    }

    /**
     * R and Shift+R, a quarter turn; H and V, mirrored across the screen. Nothing while the Trace or Layers panel is
     * open, whose drawing lies over the picture the file's own way round.
     */
    @Subscribe
    public void turnKey(TurnKey k) {
        if (tracing || layering) {
            return;
        }
        if (k.quarters() == 0 && shown != null && shown.drawing().isPresent()) {
            return; // a drawing has no region to read the other way, so its mirror would be a wrong turn (FN-45)
        }
        Turn to = k.quarters() > 0 ? turn.clockwise()
                : k.quarters() < 0 ? turn.counterClockwise()
                : k.horizontal() ? turn.acrossH() : turn.acrossV();
        turnTo(to);
    }

    /** View → Zoom In and Zoom Out, a stop as the bar's + and − go, or Actual Size. */
    @Subscribe
    public void lensKey(LensKey k) {
        long now = System.nanoTime();
        look(k.direction() == 0 ? state.lens().actual(own(), now) : state.lens().stepped(k.direction(), own(), now));
    }

    @Subscribe
    public void zoomKey(ZoomKey k) {
        if (k.direction() > 0) {
            gui.zoomIn();
        } else if (k.direction() < 0) {
            gui.zoomOut();
        } else {
            gui.resetZoom();
        }
    }

    /** Previous and Next, as ← and →; the bar's − and +; Keep shown, on or off; the splash's button, as Ctrl+O. */
    @Subscribe
    public void pressed(Button.Pressed p) {
        if (p.button().equals(ui.splashOpenAddress())) {
            open.send(new Open(false));
        } else if (p.button().equals(ui.previousAddress())) {
            step.send(new Step(-1));
        } else if (p.button().equals(ui.nextAddress())) {
            step.send(new Step(1));
        } else if (padKey(p.button())) {
            return;
        } else if (p.button().equals(ui.keepAddress())) {
            kept = !kept;
            ui.keep(kept);
            wake();
        } else if (p.button().equals(ui.muteAddress())) {
            muteKey(new MuteKey());
        } else if (p.button().equals(ui.detailsAddress())) {
            detailsKey(new DetailsKey());
        } else if (p.button().equals(ui.detailsPanel().closeAddress())) {
            closeDetails();
        } else if (p.button().equals(ui.layersAddress())) {
            layersKey(new LayersKey());
        } else if (p.button().equals(ui.layersPanel().closeAddress())) {
            closeLayers();
        } else if (p.button().equals(ui.layersPanel().peelAddress()) && layering) {
            peeled = !peeled;
            paintLayers();
            peel();
        } else if (p.button().equals(ui.layersPanel().lightAddress()) && layering) {
            lightPage = !lightPage;
            drawLayers();
            paintLayers();
        } else if (p.button().equals(ui.layersPanel().saveAddress()) && layering && !saving) {
            saving = true;
            ui.layersPanel().status("");
            paintLayers();
            saveRolesOut.send(new SaveRoles(shown.path(), roles));
        } else if (p.button().equals(ui.convertPanel().saveAddress())) {
            convertSave();
        } else if (p.button().equals(ui.convertPanel().closeAddress())) {
            closeConvert();
        } else if (p.button().equals(ui.convertPanel().pauseAddress())) {
            queueAct.send(new QueueAct(queue.paused() ? Act.RESUME : Act.PAUSE));
        } else if (p.button().equals(ui.convertPanel().retryFailedAddress())) {
            queueAct.send(new QueueAct(Act.RETRY_FAILED));
        } else if (p.button().equals(ui.convertPanel().clearDoneAddress())) {
            queueAct.send(new QueueAct(Act.CLEAR_DONE));
        } else if (queueRow(p.button())) {
            return;
        } else if (p.button().equals(ui.convertPanel().backgroundAddress()) && converting) {
            picking = !picking;
            paintConvert();
        } else if (p.button().equals(ui.traceAddress())) {
            traceKey(new TraceKey());
        } else if (p.button().equals(ui.tracePanel().closeAddress())
                || p.button().equals(ui.tracePanel().cancelAddress())) {
            closeTrace();
        } else if (p.button().equals(ui.tracePanel().saveAddress()) && tracing && !saving) {
            saving = true;
            ui.tracePanel().save(drawingName(), true);
            ui.tracePanel().status("");
            saveTrace.send(new SaveTrace());
        }
    }

    // ------------------------------------------------------------------ the pad of transforms

    /**
     * A key of the pad, pressed: what its chord does, the pad left open so the next press is one click. False for a
     * button that is not one of its keys.
     */
    private boolean padKey(String button) {
        Pad pad = ui.pad();
        long now = System.nanoTime();
        if (button.equals(pad.zoomInAddress())) {
            look(state.lens().stepped(1, own(), now));
        } else if (button.equals(pad.zoomOutAddress())) {
            look(state.lens().stepped(-1, own(), now));
        } else if (button.equals(pad.actualAddress())) {
            lensKey(new LensKey(0));
        } else if (button.equals(pad.turnCwAddress())) {
            turnKey(TurnKey.CLOCKWISE);
        } else if (button.equals(pad.turnCcwAddress())) {
            turnKey(TurnKey.COUNTER_CLOCKWISE);
        } else if (button.equals(pad.mirrorHAddress())) {
            turnKey(TurnKey.MIRROR_H);
        } else if (button.equals(pad.mirrorVAddress())) {
            turnKey(TurnKey.MIRROR_V);
        } else if (button.equals(pad.uprightAddress())) {
            if (!tracing && !layering) {
                turnTo(Turn.UPRIGHT);
            }
        } else {
            return false;
        }
        return true;
    }

    /** The pad opened above its button, or closed: its button's click, a click away from both, and Esc. */
    private void transform(boolean open) {
        if (open == transforming) {
            return;
        }
        transforming = open;
        if (open) {
            paintPad();
            placePad();
        }
        ui.pad().open(open);
        wake();
    }

    /** Which keys can do anything now: no turn while Trace or Layers lies over the picture, no mirror for a drawing. */
    private void paintPad() {
        ui.pad().can(!tracing && !layering, shown == null || shown.drawing().isEmpty());
    }

    /**
     * The pad centred over its button and a little above the bar, in rem from the window's corner; the layout keeps it
     * inside the window, so near the right edge it slides in.
     */
    private void placePad() {
        if (!(remPx > 0f) || !(padButtonW > 0f)) {
            return;
        }
        float x = (padButtonX + padButtonW / 2f) / remPx - Pad.SIDE_REM / 2f;
        float y = barY / remPx - Pad.SIDE_REM - Pad.LIFT_REM;
        ui.pad().at(Math.max(0f, x), Math.max(0f, y));
    }

    /**
     * Any click in the window, while the pad is open: one on neither the pad nor its button closes it, and still does
     * what it does (the button's own click toggles it). Left clicks only, as the framework's menus go.
     */
    private void clicked(ClickEvent e) {
        if (!transforming || e.button() != MouseButton.LEFT) {
            return;
        }
        if (!within(e.nodeId(), ui.pad().node().id()) && !within(e.nodeId(), ui.pad().button().id())) {
            transform(false);
        }
    }

    /** Whether {@code nodeId} is {@code ancestorId} or under it, walking up the parents the read-model publishes. */
    private boolean within(long nodeId, long ancestorId) {
        SemanticSnapshot snapshot = gui.semanticSnapshot();
        long at = nodeId;
        while (at >= 0) {
            if (at == ancestorId) {
                return true;
            }
            long parent = snapshot.node(at).parentId();
            if (parent == at) {
                return false;   // a node its own parent is a broken snapshot, not a loop to follow (as Select has it)
            }
            at = parent;
        }
        return false;
    }

    // ------------------------------------------------------------------ tracing (docs/trace.md)

    /** T, or Trace in the bar: the panel opened on the picture shown, if it is one made of pixels, or closed. */
    @Subscribe
    public void traceKey(TraceKey k) {
        if (tracing) {
            closeTrace();
        } else if (traceable(shown)) {
            closeConvert();
            closeLayers();
            closeDetails();
            turnTo(Turn.UPRIGHT);
            tracing = true;
            ui.tracing(true);
            if (transforming) {
                paintPad();
            }
            ui.tracePanel().split(split * 100f);
            compare();
            retrace();
        }
    }

    /** The colours slider moved: traced again with that many, as it moves. The volume's: heard so, and unmuted. */
    @Subscribe
    public void slid(Slider.Changed c) {
        apartSlid(c);
        if (sounding && c.slider().equals(ui.volumeAddress())) {
            heard((float) c.value(), false);
        }
        if (c.slider().equals(ui.tracePanel().colourAddress())) {
            int n = TracePanel.colours(c.value());
            if (n != settings.colours()) {
                settings(new TraceSettings(n, settings.texture()));
            }
        }
    }

    /** Gradients flattened or kept. */
    @Subscribe
    public void chose(Segment.Changed c) {
        roleChosen(c);
        if (c.segment().equals(ui.tracePanel().gradientsAddress()) && c.value() instanceof Boolean texture
                && texture != settings.texture()) {
            settings(new TraceSettings(settings.colours(), texture));
        }
    }

    /**
     * A trace landed. Shown if it is of the picture shown and the panel is open, whatever settings it was traced with:
     * the latest the viewer has, until a newer one lands, marked as tracing while the settings shown are not its own.
     */
    @Subscribe
    public void traced(Traced m) {
        if (!tracing || shown == null || !m.path().equals(shown.path())) {
            return;
        }
        boolean current = m.settings().equals(settings);
        if (m.drawing().isEmpty()) {
            ui.tracePanel().status(m.why());
            return;
        }
        traced = m;
        Fit fit = fitted(shown, stageW, stageH);
        ui.tracePanel().drawing(m.drawing().get(), fit.widthPercent(), fit.heightPercent());
        ui.tracePanel().result(m.palette(), Details.bytes(m.bytes()), String.valueOf(m.layers()));
        ui.tracePanel().tags(shown.identity(), "SDG · " + m.layers() + (m.layers() == 1 ? " layer" : " layers"));
        ui.tracePanel().status(current ? "" : TracePanel.TRACING);
        compare();
    }

    /** The save answered: written, the viewer shows the drawing, which closes the panel; not, the panel says why. */
    @Subscribe
    public void written(Written m) {
        saving = false;
        if (tracing) {
            ui.tracePanel().save(drawingName(), false);
            if (m.file().isEmpty()) {
                ui.tracePanel().status(m.why());
            }
        }
        if (layering) {
            paintLayers();
            if (m.file().isEmpty()) {
                ui.layersPanel().status(m.why());
            }
        }
    }

    // ------------------------------------------------------------------ details (docs/details.md)

    /** I, or Details in the bar: the Details panel opened on the picture shown, or closed. */
    @Subscribe
    public void detailsKey(DetailsKey k) {
        if (informing) {
            closeDetails();
            return;
        }
        if (shown == null || shown.feed().isEmpty()) {
            return;
        }
        closeTrace();
        closeLayers();
        closeConvert();
        informing = true;
        ui.informing(true);
        paintDetails();
    }

    /** What the picture shown is, row by row, and its palette; a file that is not a picture closes the panel. */
    private void paintDetails() {
        if (shown == null || shown.feed().isEmpty()) {
            closeDetails();
            return;
        }
        ui.detailsPanel().show(String.valueOf(shown.path().getFileName()),
                Facts.of(shown, java.time.ZoneId.systemDefault(), home()));
        ui.detailsPanel().palette(shown.palette());
    }

    private static Path home() {
        String h = System.getProperty("user.home");
        return h == null ? null : Path.of(h).toAbsolutePath();
    }

    private void closeDetails() {
        if (informing) {
            informing = false;
            ui.informing(false);
        }
    }

    // ------------------------------------------------------------------ a drawing's layers (docs/layers.md)

    /** L, or Layers in the bar: the Layers panel opened on the drawing shown, or closed. */
    @Subscribe
    public void layersKey(LayersKey k) {
        if (layering) {
            closeLayers();
            return;
        }
        if (shown == null || shown.drawing().isEmpty()) {
            return;
        }
        closeTrace();
        closeConvert();
        closeDetails();
        turnTo(Turn.UPRIGHT);
        layering = true;
        picked = -1;
        ui.layering(true);
        if (transforming) {
            paintPad();
        }
        loadLayers();
    }

    /**
     * The drawing shown, its layers read again: as it is on disk, its roles as saved, the one picked kept if it is still
     * there. A drawing re-read after Save roles comes here, and so does one stepped to with the panel open.
     */
    private void loadLayers() {
        drawingShown = shown.drawing().get().source();
        roles = new ArrayList<>();
        for (Sdg.Layer l : drawingShown.layers()) {
            roles.add(!l.isGroup() && l.paint() instanceof Sdg.Paint.Solid s ? s.role() : "");
        }
        rolesSaved = List.copyOf(roles);
        if (picked >= drawingShown.layers().size()) {
            picked = -1;
        }
        int n = drawingShown.layers().size();
        ui.layersPanel().size(Math.round(drawingShown.width()) + " × " + Math.round(drawingShown.height())
                + " units · " + n + (n == 1 ? " layer" : " layers") + " · front at the top");
        ui.layersPanel().status(n > LayersPanel.MOST_DRAWN
                ? "Drawn whole: picking and peeling take " + LayersPanel.MOST_DRAWN + " layers at most." : "");
        drawLayers();
        paintLayers();
        peel();
    }

    /** A node a layer, each its own drawing with the roles as set, laid out as the picture is; none past the most. */
    private void drawLayers() {
        int n = drawnCount();
        Fit fit = fitted(shown, stageW, stageH);
        for (int i = 0; i < LayersPanel.MOST_DRAWN; i++) {
            images[i] = i < n ? layerImage(i) : null;
            ui.layersPanel().drawn(i, images[i], fit.widthPercent(), fit.heightPercent());
        }
    }

    /** How many layers are drawn one a node: all of them, or none when there are more than the panel draws. */
    private int drawnCount() {
        int n = drawingShown == null ? 0 : drawingShown.layers().size();
        return n > LayersPanel.MOST_DRAWN ? 0 : n;
    }

    /**
     * Layer {@code i} alone, as a drawing: its solid paint following the role set for it, or, on the light page, the
     * colour that role takes in Rasterware's own light look, whichever look the window is in.
     */
    private ImageSdg layerImage(int i) {
        Sdg.Layer l = drawingShown.layers().get(i);
        if (!l.isGroup() && l.paint() instanceof Sdg.Paint.Solid s) {
            String role = roles.get(i);
            Sdg.Paint.Solid paint = lightPage
                    ? new Sdg.Paint.Solid(SdgRoles.rgba(Look.LIGHT, role, s.rgba()))
                    : s.as(role);
            l = new Sdg.Layer(l.name(), l.stencil(), paint, l.opacity());
        }
        return ImageSdg.of(new Sdg(drawingShown.width(), drawingShown.height(), drawingShown.pages(), List.of(l)));
    }

    /** The rows front first, the picked layer's card, the tools and Save roles, as they now are. */
    private void paintLayers() {
        LayersPanel panel = ui.layersPanel();
        int n = drawingShown.layers().size();
        int listed = Math.min(n, LayersPanel.MOST_LISTED);
        for (int r = 0; r < listed; r++) {
            int i = n - 1 - r;
            panel.row(r, swatch(i), layerName(i), kind(i), i == picked);
        }
        panel.rows(listed, n - listed);
        if (picked >= 0) {
            Sdg.Layer l = drawingShown.layers().get(picked);
            boolean solid = !l.isGroup() && l.paint() instanceof Sdg.Paint.Solid;
            String detail = solid
                    ? String.format("#%06x · %s", ((Sdg.Paint.Solid) l.paint()).rgba() >>> 8, l.stencil().kind())
                            .toUpperCase(java.util.Locale.ROOT)
                    : kind(picked);
            panel.picked(swatch(picked), layerName(picked), detail, solid, roles.get(picked));
        } else {
            panel.picked(null, "No layer picked", "Pick one to see it alone, and to give a solid one a theme colour.",
                    false, "");
        }
        panel.tools(peeled, apart, lightPage);
        panel.save(!roles.equals(rolesSaved), saving);
    }

    private String layerName(int i) {
        String name = drawingShown.layers().get(i).name();
        return name == null || name.isBlank() ? "Layer " + (i + 1) : name;
    }

    /** What a layer is: its stencil's kind (or a group), its paint, and its role if it follows one. */
    private String kind(int i) {
        Sdg.Layer l = drawingShown.layers().get(i);
        if (l.isGroup()) {
            return "group";
        }
        String paint = l.paint() instanceof Sdg.Paint.Solid ? "solid"
                : l.paint() instanceof Sdg.Paint.Sampled ? "sampled" : "unknown";
        String role = roles.get(i);
        return l.stencil().kind().toUpperCase(java.util.Locale.ROOT) + " · " + paint
                + (role.isEmpty() ? "" : " · " + role);
    }

    /** A solid layer's colour as it is drawn now, its role followed in the theme shown; none for any other. */
    private Integer swatch(int i) {
        Sdg.Layer l = drawingShown.layers().get(i);
        if (l.isGroup() || !(l.paint() instanceof Sdg.Paint.Solid s)) {
            return null;
        }
        return SdgRoles.rgba(lightPage ? Look.LIGHT : gui.theme(), roles.get(i), s.rgba());
    }

    /**
     * The person chose the other look. Everything else follows by its role, but a layer's swatch is a colour worked out
     * from the theme in force ({@link #swatch}: the panel shows a layer's colour as a number, and its hex in the card), so
     * the rows and the card are painted again in the new one.
     */
    @Subscribe
    public void shifted(ThemeShifted look) {
        if (layering && drawingShown != null) {
            paintLayers();
            wake();
        }
    }

    /** Row {@code r} (front first) clicked: that layer picked, or, picked already, none. */
    private void pickRow(int r) {
        if (!layering || r >= drawingShown.layers().size()) {
            return;
        }
        int i = drawingShown.layers().size() - 1 - r;
        picked = picked == i ? -1 : i;
        paintLayers();
        peel();
    }

    /** The layers fanned as far apart as the slider says while the peel is on; together while it is off. */
    private void peel() {
        int count = layering ? drawnCount() : 0;
        boolean fanned = peeled && count > 1 && apart > 0f;
        // Smaller as they spread, so the fan stays on the stage: across, what the shrunk picture leaves; down, half that.
        float shrink = fanned ? 1f - 0.45f * apart : 1f;
        Lens l = state.lens();
        float room = Math.min(stageW - shrink * l.fitW(), 2f * (stageH - shrink * l.fitH())) * 0.9f;
        float step = fanned ? Math.max(0f, room) / (count - 1) : 0f;
        ui.layersPanel().frames(layering && fanned, picked);
        state = new Drawing(state.picture(), state.leaving(), state.lens(), state.toss(), state.faded(), state.fade(),
                state.cells(), state.glide(), state.shades(), state.compare(),
                new Peel(state.peel().nodes(), count, step, shrink, picked < count ? picked : -1), state.playing());
    }

    private void closeLayers() {
        if (!layering) {
            return;
        }
        layering = false;
        drawingShown = null;
        java.util.Arrays.fill(images, null);
        ui.layering(false);
        if (transforming) {
            paintPad();
        }
        peel();
    }

    /** The picked layer's theme colour chosen: drawn so at once, and Save roles offered. */
    private void roleChosen(Segment.Changed c) {
        if (layering && picked >= 0 && c.segment().equals(ui.layersPanel().roleAddress())
                && c.value() instanceof String role && !role.equals(roles.get(picked))) {
            roles.set(picked, role);
            if (picked < drawnCount()) {
                Fit fit = fitted(shown, stageW, stageH);
                images[picked] = layerImage(picked);
                ui.layersPanel().drawn(picked, images[picked], fit.widthPercent(), fit.heightPercent());
            }
            paintLayers();
        }
    }

    /** How far apart the peel fans the layers. */
    private void apartSlid(Slider.Changed c) {
        if (layering && c.slider().equals(ui.layersPanel().apartAddress())) {
            apart = (float) c.value();
            peel();
        }
    }

    // ------------------------------------------------------------------ converting (docs/convert.md, convert-queue.md)

    /**
     * C, or the format badge: the Convert panel opened on the picture shown, or closed. With a queue it opens on any
     * picture, or none, so the queue can be looked after.
     */
    @Subscribe
    public void convertKey(ConvertKey k) {
        if (converting) {
            closeConvert();
            return;
        }
        if (!convertible() && queue.items().isEmpty()) {
            return;
        }
        closeLayers();
        closeTrace();
        closeDetails();
        converting = true;
        picking = false;
        chosen = firstChoice();
        ui.converting(true);
        paintConvert();
    }

    /**
     * The queue changed: shown from the first conversion not done, as far as the rows allow, so the one under way is
     * always among them.
     */
    @Subscribe
    public void convertQueue(ConvertQueue q) {
        queue = q;
        int first = 0;
        while (first < q.items().size() && q.items().get(first).stage() == Messages.Stage.DONE) {
            first++;
        }
        queueFrom = Math.max(0, Math.min(first, q.items().size() - ConvertPanel.ROWS));
        ui.convertPanel().queue(q, queueFrom);
        if (converting) {
            paintConvert();
        }
    }

    /** A row's Show, Retry or Remove: said to the viewer for the conversion that row shows. False for any other button. */
    private boolean queueRow(String button) {
        for (int i = 0; i < ConvertPanel.ROWS; i++) {
            int at = queueFrom + i;
            if (at >= queue.items().size()) {
                return false;
            }
            Messages.Conversion c = queue.items().get(at);
            if (button.equals(ui.convertPanel().firstAddress(i))) {
                queueAct.send(new QueueAct(c.stage() == Messages.Stage.FAILED ? Act.RETRY : Act.SHOW, c.id()));
                return true;
            }
            if (button.equals(ui.convertPanel().removeAddress(i))) {
                queueAct.send(new QueueAct(Act.REMOVE, c.id()));
                return true;
            }
        }
        return false;
    }

    /** Whether the picture shown is one the panel can convert. */
    private boolean convertible() {
        return shown != null && shown.feed().isPresent() && !badge(shown).isEmpty();
    }

    /** The format chosen as the panel opens on a picture: a video for one that plays, else PNG, else SDG. */
    private Format firstChoice() {
        return offered(Format.WEBM) ? Format.WEBM : offered(Format.PNG) ? Format.PNG : Format.SDG;
    }

    /** A format's tile pressed: that one chosen. Pressing the one chosen leaves it chosen. */
    @Subscribe
    public void toggled(Button.Toggled t) {
        for (Format f : Format.values()) {
            if (t.button().equals(ui.convertPanel().tileAddress(f)) && offered(f)) {
                chosen = f;
                paintConvert();
            }
        }
    }

    /** A colour chosen in the Convert panel's picker: what a transparent picture made a video is laid on. */
    @Subscribe
    public void backgroundChosen(ColorPicker.Committed c) {
        if (c.picker().equals(ui.convertPanel().pickerAddress())) {
            background = ConvertPanel.rgb(c.color());
            if (converting) {
                paintConvert();
            }
        }
    }

    /**
     * The panel's Add to queue: the picture queued to be written beside itself in the format chosen, and the panel left
     * open for the next. A picture made of pixels becomes a drawing by Trace, which has the settings a trace needs, so
     * SDG for one closes this panel and opens that.
     */
    private void convertSave() {
        if (!converting || !convertible() || !offered(chosen)) {
            return;
        }
        if (chosen == Format.SDG && !Format.svg(shown.path())) {
            closeConvert();
            traceKey(new TraceKey());
            return;
        }
        if (queue.queued(shown.path(), chosen, background)) {
            return;
        }
        convertOut.send(new Convert(shown.path(), chosen, background));
    }

    private void closeConvert() {
        if (converting) {
            converting = false;
            picking = false;
            ui.converting(false);
        }
    }

    /**
     * Whether the picture shown can be written as {@code f}: anything Rasterware reads as PNG, an SVG or raster as SDG,
     * an animated GIF, WebP or APNG as a video.
     */
    private boolean offered(Format f) {
        if (shown == null || shown.feed().isEmpty() || current(f)) {
            return false;
        }
        return f != Format.WEBM || shown.plays().filter(m -> !m.video()).isPresent();
    }

    /** Whether the chosen format will lay the picture shown on a background: a transparent one made a video. */
    private boolean onBackground() {
        return chosen == Format.WEBM && shown.plays().filter(Plays::transparent).isPresent();
    }

    /** Whether the picture shown is in {@code f} already. */
    private boolean current(Format f) {
        return f == Format.SDG ? shown.drawing().isPresent()
                : shown.drawing().isEmpty() && Format.of(shown.path()).filter(g -> g == f).isPresent();
    }

    /**
     * The tiles, the line on what the chosen format does to this picture, and Add to queue, which says Queued while that
     * conversion is waiting or under way; or, with no picture to convert, a line saying so.
     */
    private void paintConvert() {
        ui.convertPanel().subject(convertible());
        if (!convertible()) {
            return;
        }
        for (Format f : Format.values()) {
            ui.convertPanel().tile(f, offered(f), f == chosen, current(f));
        }
        boolean svg = Format.svg(shown.path());
        boolean drawing = shown.drawing().isPresent();
        String says;
        String save;
        if (chosen == Format.SDG && !svg) {
            says = "Traced into layers of colour, sharp at any size. Trace has the settings.";
            save = "Trace…";
        } else {
            says = chosen == Format.SDG ? "Its paths and colours, exactly, sharp at any size."
                    : drawing || svg ? "Drawn at its own size, as pixels."
                    : chosen.says();
            save = queue.queued(shown.path(), chosen, background) ? "Queued"
                    : "Add " + stem(shown.path()) + "." + chosen.extension() + " to queue";
        }
        ui.convertPanel().says(says, save, offered(chosen) && !save.equals("Queued"));
        ui.convertPanel().background(onBackground(), background, picking);
    }

    /** What the badge says of {@code p}: SDG for a drawing, its format by its name, nothing for a file that is none. */
    private static String badge(Pictured p) {
        if (p.feed().isEmpty()) {
            return "";
        }
        if (p.drawing().isPresent()) {
            return Format.SDG.label();
        }
        String name = String.valueOf(p.path().getFileName());
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(dot + 1).toUpperCase(java.util.Locale.ROOT) : "";
    }

    private static String stem(Path path) {
        String name = String.valueOf(path.getFileName());
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }

    /** Whether {@code p} can be traced: a picture shown from its pixels, not a drawing already, nor a file that is none. */
    private static boolean traceable(Pictured p) {
        return p != null && p.feed().isPresent() && p.drawing().isEmpty();
    }

    /** The settings changed: shown, and traced again. */
    private void settings(TraceSettings next) {
        settings = next;
        retrace();
    }

    /**
     * Ask for the picture shown to be traced with the settings shown; a picture that cannot be closes the panel. The
     * trace shown stays until the new one lands, unless it is of another picture.
     */
    private void retrace() {
        if (!traceable(shown)) {
            closeTrace();
            return;
        }
        if (traced != null && !traced.path().equals(shown.path())) {
            traced = null;
            ui.tracePanel().drawing(null, 0f, 0f);
            ui.tracePanel().result(List.of(), "", "");
        }
        ui.tracePanel().settings(settings);
        ui.tracePanel().before(Details.bytes(shown.bytes()));
        ui.tracePanel().save(drawingName(), saving);
        ui.tracePanel().status(TracePanel.TRACING);
        tracingOut.send(new Tracing(Optional.of(shown.path()), settings));
    }

    /** The panel closed, the stage whole, the trace let go, and the viewer told nothing is wanted traced. */
    private void closeTrace() {
        if (!tracing) {
            return;
        }
        tracing = false;
        traced = null;
        splitting = false;
        ui.tracing(false);
        if (transforming) {
            paintPad();
        }
        tracingOut.send(new Tracing(Optional.empty(), settings));
    }

    /** What Save writes, as the panel names it: the picture's name with {@code .sdg}. */
    private String drawingName() {
        if (shown == null) {
            return "";
        }
        String name = String.valueOf(shown.path().getFileName());
        int dot = name.lastIndexOf('.');
        return (dot > 0 ? name.substring(0, dot) : name) + ".sdg";
    }

    /** Whether {@code x}, px from the stage's left, is on the trace's line, which is there while a trace is shown. */
    private boolean nearLine(float x) {
        return tracing && traced != null && Math.abs(x - split * stageW) <= TracePanel.GRAB_REM * remPx;
    }

    /** The split moved to {@code value}, kept a little in from either edge so the line can be taken again. */
    private void split(float value) {
        split = Math.clamp(value, 0.02f, 0.98f);
        ui.tracePanel().split(split * 100f);
        compare();
    }

    /** The trace and the line drawn where the split and the stage put them. */
    private void compare() {
        Compare c = state.compare();
        Lens l = state.lens();
        float lineW = TracePanel.GRIP_REM * remPx;
        state = new Drawing(state.picture(), state.leaving(), state.lens(), state.toss(), state.faded(), state.fade(),
                state.cells(), state.glide(), state.shades(),
                new Compare(c.traced(), (stageW - l.fitW()) / 2f - split * stageW, (stageH - l.fitH()) / 2f,
                        c.line(), -lineW / 2f), state.peel(), state.playing());
    }

    /**
     * The asked half: the picture drawn at the lens's zoom, about its box's centre, and moved by its offset, and the
     * controls as far as they are shown, at the frame's moment. Due again while a gesture eases or the controls fade,
     * and when the pointer has rested long enough for them to start; with motion reduced, drawn where each is going.
     */
    @Draw
    public static long draw(Drawing s, Frame frame, Drawn out) {
        Lens l = s.lens();
        Fade f = s.fade();
        long t = frame.monoNanos();
        boolean reduced = frame.reducedMotion();
        float shown = reduced ? f.opacityReduced(t) : f.opacity(t);
        for (Node n : s.faded()) {
            out.opacity(n, shown);
        }
        long wait = f.next(t, reduced);
        long fadeDue = wait == Fade.STILL ? Frame.NEVER : frame.presentNanos() + wait;
        Toss k = s.toss();
        Glide g = s.glide();
        float along = reduced ? 0f : g.offset(t);
        for (Node c : s.cells()) {
            out.offset(c, along, 0f);
        }
        boolean shading = false;
        for (Shade d : s.shades()) {
            out.opacity(d.node(), reduced ? d.to() : d.opacity(t));
            shading |= !reduced && d.moving(t);
        }
        if (reduced) {
            // Nothing thrown, glided or shaded: the new picture, the thumbnails and the words are simply there.
            out.scale(s.picture(), l.to().zoom());
            out.offset(s.picture(), l.to().x(), l.to().y());
            out.opacity(s.picture(), 1f);
            out.opacity(s.leaving(), 0f);
            drawCompare(s.compare(), l.to().zoom(), l.to().x(), l.to().y(), out);
            drawPeel(s.peel(), l.to().zoom(), l.to().x(), l.to().y(), s.picture(), out);
            // A picture that plays is the picture, not the window moving: it plays with motion reduced too.
            return Math.min(fadeDue, drawPlaying(s.playing(), frame, out));
        }
        out.scale(s.picture(), l.zoom(t));
        out.offset(s.picture(), l.x(t) + k.in(t), l.y(t));
        out.opacity(s.picture(), k.inOpacity(t));
        drawCompare(s.compare(), l.zoom(t), l.x(t) + k.in(t), l.y(t), out);
        drawPeel(s.peel(), l.zoom(t), l.x(t) + k.in(t), l.y(t), s.picture(), out);
        out.scale(s.leaving(), k.from().zoom());
        out.offset(s.leaving(), k.out(t), k.from().y());
        out.opacity(s.leaving(), k.outOpacity(t));
        long playDue = drawPlaying(s.playing(), frame, out);
        return l.moving(t) || k.moving(t) || g.moving(t) || shading ? frame.presentNanos() : Math.min(fadeDue, playDue);
    }

    /**
     * The frame of the picture playing that is due at the frame's moment, by the feed's own time, which its player keeps;
     * the playhead where that time is in a pass; and when the next frame is, when both move again. Nothing for a still
     * picture.
     */
    private static long drawPlaying(Playing p, Frame frame, Drawn out) {
        if (p == null) {
            return Frame.NEVER;
        }
        if (p.feed() == null) {
            return drawHeard(p, frame, out);
        }
        Feed feed = p.feed();
        int slot = feed.due(frame);
        if (slot >= 0) {
            out.show(feed, slot);
        }
        // Until the player has handed a frame over, the feed has nothing to draw and the poster stands in; once it has,
        // the poster goes, so a later frame's transparent pixels show what is behind the picture and not the first frame.
        // The same frame either way, so the change is not seen. Gone for good once seen gone: a seek leaves no slot newer
        // than the new place, and the frame on screen stays drawn until the new place's first is due.
        boolean landed = p.landed() || feed.newest() >= 0;
        out.opacity(p.poster(), landed ? 0f : 1f);
        out.opacity(p.frames(), landed ? 1f : 0f);
        out.offset(p.head(), (Player.positionOf(feed, frame, p.passMillis()) - 1f) * p.range(), 0f);
        return feed.next(frame);
    }

    /**
     * A sound file's playhead, run on from where its time was last read by the frame's clock while it was running, to
     * its end at most; due again when it has moved a pixel, or never while it stands.
     */
    private static long drawHeard(Playing p, Frame frame, Drawn out) {
        long length = Math.max(1L, p.passMillis());
        long ran = p.running() ? Math.max(0L, frame.monoNanos() - p.atNanos()) / 1_000_000L : 0L;
        long at = Math.clamp(p.atMillis() + ran, 0L, length);
        out.offset(p.head(), ((float) at / length - 1f) * p.range(), 0f);
        if (!p.running() || at >= length || !(p.range() > 0f)) {
            return Frame.NEVER;
        }
        long pixelNanos = Math.max(1L, (long) (length * 1_000_000.0 / p.range()));
        return frame.presentNanos() + pixelNanos;
    }

    /** The trace at the picture's zoom and offset, moved left as {@link Compare} says, and the line on the split. */
    /** The layers at the picture's zoom and offset, fanned by the peel and faint but for the one picked; the picture not. */
    private static void drawPeel(Peel p, float zoom, float x, float y, Node picture, Drawn out) {
        if (p.count() == 0) {
            return;
        }
        out.opacity(picture, 0f);
        float middle = (p.count() - 1) / 2f;
        for (int k = 0; k < p.count(); k++) {
            Node n = p.nodes().get(k);
            float along = (k - middle) * p.step();
            out.scale(n, zoom * p.shrink());
            out.offset(n, x * p.shrink() + along, y * p.shrink() + along * 0.5f);
            out.opacity(n, p.picked() < 0 || p.picked() == k ? 1f : FAINT);
        }
    }

    private static void drawCompare(Compare c, float zoom, float x, float y, Drawn out) {
        out.scale(c.traced(), zoom);
        out.offset(c.traced(), x + c.shift(), y + c.drop());
        out.offset(c.line(), c.lineShift(), 0f);
    }

    /**
     * The controls back: kept while Keep shown is on or the pointer is on one, else fading again once it has rested.
     * A step wakes them too, so the new name is seen for a rest.
     */
    private void wake() {
        long now = System.nanoTime();
        boolean onOne = over[0] || over[1] || over[2] || over[3];
        fade(kept || transforming || onOne ? state.fade().held(now) : state.fade().woken(now));
    }

    private void fade(Fade fade) {
        state = new Drawing(state.picture(), state.leaving(), state.lens(), state.toss(), state.faded(), fade,
                state.cells(), state.glide(), state.shades(), state.compare(), state.peel(), state.playing());
    }

    private void say(int detail, String text) {
        said[detail] = text;
        ui.detail(detail, text);
    }

    /** Every detail that says something drawn, to be measured; {@link #giveWay} takes away what does not fit. */
    private void showSaid() {
        for (int i = 0; i < Details.COUNT; i++) {
            drawn[i] = !said[i].isEmpty();
        }
        ui.shown(drawn);
        shade();
    }

    private void giveWay() {
        boolean[] says = new boolean[Details.COUNT];
        for (int i = 0; i < says.length; i++) {
            says[i] = !said[i].isEmpty();
        }
        boolean[] next = Details.shown(widths, says, dotW, room);
        if (!java.util.Arrays.equals(next, drawn)) {
            drawn = next;
            ui.shown(drawn);
        }
    }

    /** Whether {@code layout} is of a node drawn: a hidden one is laid out at nothing, which is not its width. */
    private static boolean measured(NodeLayout layout) {
        return layout.present() && layout.rect().w() > 0f;
    }

    /** The shades as they now are, for the asked half. */
    private void shade() {
        state = new Drawing(state.picture(), state.leaving(), state.lens(), state.toss(), state.faded(), state.fade(),
                state.cells(), state.glide(), List.of(shades), state.compare(), state.peel(), state.playing());
    }

    /** Where the picture in front is drawn at {@code now}: its zoom, and its offset from the stage's centre. */
    private Lens.Pose drawnAt(long now) {
        Lens l = state.lens();
        return new Lens.Pose(l.zoom(now), l.x(now) + state.toss().in(now), l.y(now));
    }

    private void look(Lens lens) {
        state = new Drawing(state.picture(), state.leaving(), lens, state.toss(), state.faded(), state.fade(),
                state.cells(), state.glide(), state.shades(), state.compare(), state.peel(), state.playing());
        sayZoom();
    }

    /** The bar's zoom, saying where the lens is going: fitted, or a percent of the picture's own pixels. */
    private void sayZoom() {
        Lens l = state.lens();
        ui.zoomLevel(l.fitted() ? Ui.FIT : l.percent(own()) + "%");
    }

    /** The zoom at which the picture shown is at its own pixels, one to a layout px; none while nothing is shown. */
    private float own() {
        float fitW = state.lens().fitW();
        // The lens holds the picture as it looks, so turned on its side, its height runs across.
        return shown == null || !(fitW > 0f) ? 0f : (turn.sideways() ? shown.height() : shown.width()) / fitW;
    }

    /**
     * Play {@code p} if it is a picture that plays, and stop whatever played before: one picture plays at a time, the one
     * shown. The player makes its frames, the first too, on its own thread into the empty device feed the job made (a video's
     * with its sound, through the codec's {@code Footage}), so this returns at once; the frame due is the asked half's
     * to show ({@link #draw}). The seek track is up while one plays. A sound file is cued and played the same way, with
     * nothing to see: its track opens on a thread of its own ({@code Sounds.cue}), and nothing here waits for it. Null
     * stops the one playing.
     */
    private void play(Pictured p) {
        Feed feed = p == null ? null : p.feed().orElse(null);
        if (player != null && player.feed() == feed) {
            return;
        }
        if (track != null && p != null && p.sound() && track.file().equals(p.path())) {
            return;
        }
        if (ticking != null) {
            ticking.cancel();
            ticking = null;
        }
        if (track != null) {
            track.close();
            track = null;
            heardLength = -1;
        }
        aimed = -1;
        landed = false;
        // A new player's stillness is its own: counted from its first tick, not from the last one's.
        tickPosition = -1;
        stillTicks = 0;
        hungTicks = 0;
        hungStamp = Long.MIN_VALUE;
        if (player != null) {
            // The layer it played in may still be drawn, flung out: its frames stay, and the poster under them goes, as
            // the asked half had it.
            for (int i = 0; i < onLayer.length; i++) {
                if (onLayer[i] != null && onLayer[i].feed().orElse(null) == player.feed()) {
                    ui.poster(i).visible(false);
                }
            }
            closePlayer();
        }
        if (feed != null && p.plays().isPresent() && feed.slots() >= Player.SLOTS) {
            Plays m = p.plays().get();
            Stamp stamp = new Stamp(p.path(), m.size(), m.modified());
            Motion motion = m.video()
                    ? new Motion(stamp, m.frames(), m.durationMillis(), m.loops(), Footage.SOURCE, true)
                    : new Motion(stamp, m.frames(), m.durationMillis(), m.loops());
            player = Player.play(feed, motion);
            player.volume(volume);
            player.muted(muted);
        }
        if (p != null && p.sound()) {
            track = Sounds.cue(p.path());
            track.volume(muted ? 0f : volume);
            track.play();
        }
        if (player != null || track != null) {
            ticking = timer.every(PLAY_TICK, PlayTick.TOPIC, new PlayTick());
        }
        sounding = track != null || player != null && p.plays().get().sound();
        ui.seek().visible(player != null);
        ui.sound(sounding);
        ui.volume(volume, muted);
    }

    /**
     * ↑ and ↓: a video with sound turned up, which unmutes it, or down, which leaves a mute as it was. On a whole number
     * of steps, so twenty from the top reach silence exactly, whatever the slider left it at.
     */
    @Subscribe
    public void volumeKey(VolumeKey k) {
        if (sounding) {
            heard(Math.round(volume / VOLUME_STEP + k.direction()) * VOLUME_STEP, k.direction() < 0 && muted);
        }
    }

    /** M, or Mute: a video's sound silenced, or heard again at its volume. */
    @Subscribe
    public void muteKey(MuteKey k) {
        if (sounding) {
            heard(volume, !muted);
        }
    }

    /**
     * The video or sound file playing heard at {@code level} or muted, and the bar showing it; the next plays so too. A
     * track has no mute of its own, so muted it is heard at nothing, and its time runs on all the same.
     */
    private void heard(float level, boolean mute) {
        volume = Math.clamp(level, 0f, 1f);
        muted = mute;
        if (player != null) {
            player.volume(volume);
            player.muted(muted);
        }
        if (track != null) {
            track.volume(muted ? 0f : volume);
        }
        ui.volume(volume, muted);
    }

    /**
     * A picture that plays and whose player failed (it would not open, its frames could not be staged, or it stopped
     * part way): said as a file that is not a picture is, in the stage's note in the picture's place, the picture fading
     * out as {@link #clear} fades it. Said there because the note is drawn under a picture, not over it, so said over the
     * frame it stopped on it would not be seen. The failed player is closed, so the picture shown again (left and come
     * back to) is played again, and plays if what stopped it has gone. Then a sound file's time read again
     * ({@link #rehear}), and, once its file is open, a file that never opened said in the stage's note.
     */
    @Subscribe
    public void playTick(PlayTick t) {
        if (arrowsThisTick > ARROWS_A_TICK) {
            LOG.warn("{} arrows heard in {} ms: a key is repeating faster than a hand presses", arrowsThisTick,
                    PLAY_TICK.toMillis());
        }
        arrowsThisTick = 0;
        if (player != null && player.failure() != null) {
            LOG.warn("{} stopped playing: {}", shown == null ? "a picture" : shown.identity(), player.failure());
            failedPlaying(player.failure());
        }
        watchStall();
        watchHung();
        if (player != null && !landed && player.feed().newest() >= 0) {
            landed = true;
            retimeSeek();
        }
        if (track == null) {
            return;
        }
        if (!track.failure().isEmpty()) {
            ui.note(shown.identity() + Ui.DOT + track.failure());
        }
        rehear();
    }

    /**
     * Said once to the log when the picture playing has not moved for {@link #STALLED_TICKS} ticks while its player says
     * it plays: where it is, where it was last sent, and whether its feed has a frame and a running time. Said again only
     * after it has moved.
     */
    private void watchStall() {
        if (player == null || !player.playing() || player.ended()) {
            tickPosition = -1;
            stillTicks = 0;
            return;
        }
        long at = player.position();
        stillTicks = at == tickPosition ? stillTicks + 1 : 0;
        tickPosition = at;
        if (stillTicks == STALLED_TICKS) {
            Feed f = player.feed();
            LOG.warn("{} has not moved from {} ms for {} ms while playing: last sent to {}, frame {}, held {}, feed "
                    + "newest {}, running {}", shown == null ? "a picture" : shown.identity(), at,
                    STALLED_TICKS * PLAY_TICK.toMillis(), aimed, player.frame(), player.held(), f.newest(), f.running());
        }
    }

    /**
     * A player that has stopped answering, told apart from one that is only slow: while it says it plays, its feed has
     * been handed no new frame and holds none ahead of its time for {@link #HUNG_TICKS} ticks. A slow decoder still hands
     * frames over, late; a frame held long (a still stretch of a screen recording) has the next one waiting ahead of it.
     * Its decoder worker has not died, so the codec starts no other (it does only on a death, FN-47), and its time may
     * even run on with no frame landing. The first time, the player is started again from where it was, in a new feed;
     * the second time in one showing, it is taken as failed and says so, as a decoder that crashes twice does (FN-52).
     */
    private void watchHung() {
        if (player == null || !player.playing() || player.ended() || player.failure() != null) {
            hungTicks = 0;
            hungStamp = Long.MIN_VALUE;
            return;
        }
        Feed f = player.feed();
        int newest = f.newest();
        long stamp = newest < 0 ? Long.MIN_VALUE : f.stamp(newest);
        boolean ahead = f.nextAfter(f.now(System.nanoTime())) != Frame.NEVER;
        hungTicks = stamp == hungStamp && !ahead ? hungTicks + 1 : 0;
        hungStamp = stamp;
        if (hungTicks < HUNG_TICKS) {
            return;
        }
        hungTicks = 0;
        // From the frame on screen, not the feed's time, which may have run on past it with nothing landing.
        long shownAt = player.shown();
        long at = shownAt >= 0 ? shownAt : played(System.nanoTime());
        if (replayed) {
            LOG.warn("{} handed over no frame for {} ms again, at {} ms: stopped", shown.identity(),
                    HUNG_TICKS * PLAY_TICK.toMillis(), at);
            failedPlaying("the decoder stopped answering");
            return;
        }
        LOG.warn("{} handed over no frame for {} ms while playing, at {} ms ({}): played again from there",
                shown.identity(), HUNG_TICKS * PLAY_TICK.toMillis(), at, player);
        replayed = true;
        replay(at);
    }

    /**
     * The picture shown played again from {@code at} ms by a new player into a new feed, turned as it is: its player
     * closed, which ends its worker if it does not shut by itself. The poster stands in until the new first frame lands.
     */
    private void replay(long at) {
        Pictured p = shown;
        if (p == null || onLayer[front] != p) {
            return;
        }
        closePlayer();
        Pictured q = renewed(p);
        shown = q;
        onLayer[front] = q;
        Fit fit = fittedTurned(q);
        ui.layer(front, q.feed().orElse(null), null, q.poster().orElse(null), fit.widthPercent(), fit.heightPercent(),
                turn);
        play(q);
        if (player != null && at > 0) {
            player.seek(at);
        }
        closeLetGo();
        state = new Drawing(state.picture(), state.leaving(), state.lens(), state.toss(), state.faded(), state.fade(),
                state.cells(), state.glide(), state.shades(), state.compare(), state.peel(), playing());
    }

    /** The player closed, and its feed never played into again ({@link #spent}). */
    private void closePlayer() {
        player.close();
        spent.add(player.feed());
        player = null;
    }

    /**
     * The picture playing stopped, for {@code why}: the player closed, its seek track and sound controls gone, the picture
     * faded out and {@code why} faded in where it was.
     */
    private void failedPlaying(String why) {
        long now = System.nanoTime();
        closePlayer();
        if (track == null && ticking != null) {
            // Nothing left to read: a sound file's tick runs on for its own sake.
            ticking.cancel();
            ticking = null;
        }
        sounding = track != null;
        ui.seek().visible(track != null && heardLength > 0);
        ui.sound(sounding);
        ui.note(shown.identity() + Ui.DOT + why);
        Toss toss = Toss.crossfade(now, drawnAt(now), state.toss().inOpacity(now));
        front = 1 - front;
        ui.layer(front, null, null, null, 0f, 0f, Turn.UPRIGHT);
        onLayer[front] = null;
        shades[NOTE] = shades[NOTE].toward(1f, now);
        state = new Drawing(ui.layer(front), ui.layer(1 - front), state.lens(), toss, state.faded(), state.fade(),
                state.cells(), state.glide(), List.of(shades), state.compare(), state.peel(), playing());
    }

    /**
     * Where the sound file playing is, read now, handed to the asked half to run on from; and its seek track shown
     * once its length is known. After every key that moves or stops it too, so the playhead answers at once rather
     * than at the next tick.
     */
    private void rehear() {
        if (track == null) {
            return;
        }
        heardLength = track.duration();
        heardAt = track.position();
        heardNanos = System.nanoTime();
        heardRunning = track.playing() && track.opened() && !track.ended();
        ui.seek().visible(heardLength > 0);
        state = new Drawing(state.picture(), state.leaving(), state.lens(), state.toss(), state.faded(), state.fade(),
                state.cells(), state.glide(), state.shades(), state.compare(), state.peel(), playing());
    }

    /** What the asked half draws of the picture or sound playing, or null: its feed or its time, its length and the playhead's room. */
    private Playing playing() {
        if (track != null && heardLength > 0) {
            return new Playing(null, heardLength, ui.head(), seekW, null, null, false, heardAt, heardNanos,
                    heardRunning);
        }
        if (player == null) {
            return null;
        }
        return new Playing(player.feed(), Math.max(1, player.motion().durationMillis()), ui.head(), seekW,
                ui.poster(front), ui.frames(front), landed);
    }

    /** The seek track or its playhead has a new size: the playhead's room with it. */
    private void retimeSeek() {
        if (state.playing() == null) {
            return;
        }
        state = new Drawing(state.picture(), state.leaving(), state.lens(), state.toss(), state.faded(), state.fade(),
                state.cells(), state.glide(), state.shades(), state.compare(), state.peel(), playing());
    }

    /** A click on the seek track at client x {@code x}: the picture playing goes there. */
    private void seekAt(float x) {
        if (!(seekW > 0f)) {
            return;
        }
        float through = Math.clamp((x - seekX) / seekW, 0f, 1f);
        if (track != null && heardLength > 0) {
            track.seek(Math.round(through * heardLength));
            rehear();
            return;
        }
        if (player == null) {
            return;
        }
        aimed = -1;
        player.seek(Math.round(through * player.duration()));
    }

    /** Space: the picture or sound file playing paused, or played on; a sound heard to its end, played again from the start. */
    @Subscribe
    public void playKey(PlayKey k) {
        if (player != null) {
            player.toggle();
        } else if (track != null) {
            if (track.opened() && track.ended()) {
                track.seek(0);
                track.play();
            } else if (track.playing()) {
                track.pause();
            } else {
                track.play();
            }
            rehear();
        }
    }

    /**
     * , and . (with Shift, a second): the picture playing paused a frame back or on, round from the last to the first
     * and back, as it loops. A second is a seek from where it is, paused too, so it stays where it was sent.
     */
    @Subscribe
    public void frameKey(FrameKey k) {
        if (track != null && k.seconds()) {
            track.pause();
            hop(k.direction() * SECOND_MS);
            return;
        }
        if (player == null) {
            return;
        }
        if (k.seconds()) {
            player.pause();
            skip(k.direction() * SECOND_MS);
        } else {
            aimed = -1;
            player.step(k.direction());
        }
    }

    /**
     * ← and →: a video or a sound file shown 5 s back or on, playing as it was; anything else, the previous or next
     * picture.
     */
    @Subscribe
    public void arrowKey(ArrowKey k) {
        arrowsThisTick++;
        if (player != null && player.motion().source() != Motion.ANIMATION) {
            skip(k.direction() * SKIP_MS);
        } else if (track != null) {
            hop(k.direction() * SKIP_MS);
        } else {
            step.send(new Step(k.direction()));
        }
    }

    /**
     * The picture playing sent {@code ms} on from where it is, or back. Where it is is the feed's time, which stays where
     * it was until a seek's first frame lands, so a key pressed again before that (a held arrow on a large video) goes on
     * from where the last one sent it rather than from the old place, if it came within {@link #AIM_NANOS} (FN-39).
     */
    private void skip(long ms) {
        long now = System.nanoTime();
        long from = aimed >= 0 && now - aimedNanos < AIM_NANOS ? aimed : played(now);
        aimed = Math.clamp(from + ms, 0L, player.duration());
        aimedNanos = now;
        LOG.debug("skip {} ms from {} to {} (shown {}, playing {})", ms, from, aimed, player.position(),
                player.playing());
        player.seek(aimed);
    }

    /**
     * How far into a pass the picture playing is at {@code nanos}, in ms, from its feed's time alone, as its seek track
     * reads it ({@link Player#positionOf}): exact, since a pass starts on a whole number of passes. Not
     * {@link Player#position}, which subtracts the pass its worker last reported from the feed's time, and so reads the
     * whole length for the moment between a seek's new pass reaching the feed and the report of it: a skip from there
     * went to the end and stopped the picture on its last frame (FN-48).
     */
    private long played(long nanos) {
        long at = player.feed().now(nanos);
        long pass = player.duration() * MILLI;
        if (at >= Long.MAX_VALUE / 2 || pass <= 0L) {
            return 0L;
        }
        return Math.floorMod(at, pass) / MILLI;
    }

    private static final long MILLI = 1_000_000L;

    /**
     * The sound file playing sent {@code ms} on from where it is, or back, not before its start. A track's position is
     * where a seek sent it as soon as it is asked, so a second key goes on from there, as {@link #skip} has to arrange.
     * Not past its end, once its length is known.
     */
    private void hop(long ms) {
        long to = Math.max(0L, track.position() + ms);
        track.seek(heardLength > 0 ? Math.min(to, heardLength) : to);
        rehear();
    }

    /** Where {@code p} sits on the stage: whole, at its aspect; never larger than its pixels, unless it is a video. */
    private static Fit fitted(Pictured p, float stageW, float stageH) {
        return Fit.of(p.width(), p.height(), stageW, stageH, p.plays().map(Plays::video).orElse(false));
    }

    /**
     * Close {@code p}'s feed, or, while a layer still draws it (the picture flung out by a step), once neither does: a
     * feed closed under a node that draws it is a texture given back mid-frame.
     */
    private void letGo(Pictured p) {
        p.feed().ifPresent(spent::remove);
        if (p == onLayer[0] || p == onLayer[1]) {
            closing.add(p);
        } else {
            close(p);
        }
    }

    /** Close what was let go while a layer drew it, now that none does. */
    private void closeLetGo() {
        closing.removeIf(p -> {
            boolean drawn = p == onLayer[0] || p == onLayer[1];
            if (!drawn) {
                close(p);
            }
            return !drawn;
        });
        retired.removeIf(f -> {
            boolean drawn = drawsFeed(0, f) || drawsFeed(1, f);
            if (!drawn) {
                f.close();
            }
            return !drawn;
        });
    }

    private boolean drawsFeed(int layer, Feed f) {
        return onLayer[layer] != null && onLayer[layer].feed().orElse(null) == f;
    }

    /**
     * {@code p}, or, when a player has played into its feed and let it go, {@code p} with a new empty feed of the same
     * size, held in its place: a feed is played into by one player only ({@link #spent}). The old feed is closed once no
     * layer draws it; the poster stays, shown until the new player's first frame lands.
     */
    private Pictured renewed(Pictured p) {
        Feed f = p.feed().orElse(null);
        if (f == null || !spent.remove(f)) {
            return p;
        }
        Pictured q = new Pictured(p.path(), Optional.of(Player.feed(feeds, f.width(), f.height())), p.width(),
                p.height(), p.identity(), p.bytes(), p.thumb(), p.drawing(), p.modified(), p.palette(), p.plays(),
                p.poster(), p.sound());
        held.put(p.path(), q);
        retired.add(f);
        LOG.debug("{}: shown again, so played into a new feed", p.path().getFileName());
        return q;
    }

    private static void close(Pictured p) {
        p.feed().ifPresent(Feed::close);
        p.poster().ifPresent(Feed::close);
    }

    private static void close(Thumb t) {
        t.feed().ifPresent(Feed::close);
    }

    /**
     * As many cells as half the bar holds ({@link Strip}), once the bar and a rem have both been measured; and the
     * viewer told how far either side that reaches, so it reads those thumbnails and no others.
     */
    private void sizeStrip() {
        // Trace or Layers, Details and Keep shown, the zoom, and the five gaps between the bar's six parts.
        float room = barW - zoomW - remPx * (3 * Ui.TOOL_REM + 5 * Ui.MARGIN_REM);
        int n = Strip.cells(room, remPx);
        ui.strip(n, barW > 0f ? Strip.width(n, remPx) / barW * 100f : 0f);
        cells = n;
        paintStrip();
        if (n / 2 != radius) {
            radius = n / 2;
            span.send(new Span(radius));
        }
    }

    /**
     * Each cell from the filmstrip and the thumbnails held: the picture wanted in the middle, a gap past an end. A cell
     * that comes or goes, and a thumbnail read since the last painting, fade; but not at a step ({@code glided}), whose
     * glide already carries each picture from the cell it was in.
     */
    private void paintStrip(boolean glided) {
        long now = System.nanoTime();
        float cellW = Strip.CELL_W * remPx;
        float cellH = Strip.CELL_H * remPx;
        Set<Path> drawnNow = new HashSet<>();
        for (int i = 0; i < cells; i++) {
            int p = Strip.path(i, cells, strip.at(), strip.paths().size());
            float there = p < 0 ? 0f : 1f;
            shades[i] = glided ? Shade.at(ui.cell(i), there) : shades[i].toward(there, now);
            if (p < 0) {
                ui.cell(i, null, null, "", false);
                continue;
            }
            Path path = strip.paths().get(p);
            Thumb t = thumbs.get(path);
            Feed feed = t == null ? null : t.feed().orElse(null);
            Fit fit = feed == null ? null : Fit.of(t.width(), t.height(), cellW, cellH);
            ui.cell(i, feed, fit, String.valueOf(path.getFileName()), p == strip.at());
            if (feed != null) {
                drawnNow.add(path);
                if (!thumbsDrawn.contains(path)) {
                    shades[THUMBS + i] = shades[THUMBS + i].from(0f, 1f, now);
                } else if (glided) {
                    shades[THUMBS + i] = Shade.at(ui.thumb(i), 1f);
                }
            }
        }
        thumbsDrawn = drawnNow;
        shade();
    }

    private void paintStrip() {
        paintStrip(false);
    }

    private float fitW(Fit fit) {
        return fit.widthPercent() / 100f * stageW;
    }

    private float fitH(Fit fit) {
        return fit.heightPercent() / 100f * stageH;
    }

    /** How wide the picture in front looks fitted, turned as it is: what its {@link Lens} holds on the stage. */
    private float acrossPx(Fit fit) {
        return fit.acrossPx(stageW, stageH, turn.sideways());
    }

    /** How tall it looks fitted, turned as it is. */
    private float downPx(Fit fit) {
        return fit.downPx(stageW, stageH, turn.sideways());
    }

    /** Where the picture in front sits on the stage, fitted the way round it is turned. */
    private Fit fittedTurned(Pictured p) {
        return Fit.of(p.width(), p.height(), stageW, stageH, p.plays().map(Plays::video).orElse(false),
                turn.sideways());
    }

    /**
     * The picture in front shown {@code to}: turned and mirrored at once, and fitted again the new way round, keeping its
     * zoom and held where it can be seen. At once because a node's turn is a property of the tree, not a moment of the
     * frame: {@code Drawn} has no turn to ease (TODO, *Look closely*).
     */
    private void turnTo(Turn to) {
        Pictured p = onLayer[front];
        if (to.equals(turn) || p == null || shown != p) {
            return;
        }
        turn = to;
        Fit fit = fittedTurned(p);
        ui.layer(front, p.feed().orElse(null), p.drawing().orElse(null), p.poster().orElse(null),
                fit.widthPercent(), fit.heightPercent(), turn);
        look(state.lens().measured(acrossPx(fit), downPx(fit), stageW, stageH));
    }

    private void refit() {
        for (int i = 0; i < onLayer.length; i++) {
            Pictured p = onLayer[i];
            if (p != null) {
                // The picture going out keeps whichever way it was turned as it goes, fitted upright: it is gone
                // before a resize could show the difference.
                Fit fit = i == front ? fittedTurned(p) : fitted(p, stageW, stageH);
                ui.fit(i, fit.widthPercent(), fit.heightPercent());
                if (i == front) {
                    look(state.lens().measured(acrossPx(fit), downPx(fit), stageW, stageH));
                    ui.tracePanel().fit(fit.widthPercent(), fit.heightPercent());
                }
            }
        }
    }
}
