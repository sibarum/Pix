# Framework notes

Findings about VexelRay, vexelray-gui, Kronometer, tactroller and atchung that came out of building
**Rasterware** — things the framework does not have, does not document, or does in a way that cost time to
discover.

**Why this file exists.** An application built on a framework is the only place its gaps are visible, and they
are visible exactly once: at the moment they are worked around. A workaround with no note beside it becomes a
piece of application code nobody can tell from a design decision, and the framework never hears about it. So
the rule is to write the note *when the workaround is written*, not in a retrospective, and to write down what
was measured rather than what was assumed.

**Before writing a workaround, ask whether it is a component.** If the answer is "every project on this
framework will write these same four calls" — that is a finding, and the fix belongs upstream. Say so here
with that framing, so the [retrospective](retrospective.md) at the end of the milestone has a candidate rather than a
complaint.

## How to write one

    ## FN-1 · One line saying what is missing 🔬
    
    What was wanted, what the framework offers instead, and what was done about it.
    Then: what it costs, and what the framework could do about it.

The markers are a filter, not decoration:

| | |
| --- | --- |
| 🔬 | a framework gap — something upstream could fix |
| 💡 | an idea, not yet a finding |
| 📋 | carried over: needs re-verifying against a newer build before it is repeated |

## Findings

## FN-1 · A decoded picture had no way to the screen 🔬

*Resolved upstream, 2026-10-31.* Rasterware's whole job is a picture decoded off the GUI thread and drawn on it, and 0.2
had no form for that. A job's reply could not carry the codec's `Picture` (a `byte[]`, refused by the processor as
an array anyone holding can change), and a view could not show one: `Node.image` takes a device texture only
`GuiApp` can make, the codec's `Textures` hands one back through a `Consumer` (the callback form 0.2 removes), and
`Pixels`, the one device-free handle, is kept until the device goes, which is right for an icon atlas and a leak for
a folder of photographs. The answer was already planned (vexelray-gui's `frame-contract.md` D, the feed) and not
built, so it was built: `Feed` in vexelray-gui-core, `Node.image(Feed)`, `Drawn.show`, and the processor accepting a
feed as a handle (frame-contract.md step 4 has the shape and why it is device-free). `ReadPicture` now answers with
the feed it wrote; nothing in Rasterware works around anything. **What would have saved the time:** a port's first question
is how its pixels, sound and files reach the screen in 0.2, and nothing asked it until the viewer was being written.

## FN-2 · An exception that ends the application under automation is not in its log 🔬

The first live run stopped during `settle`, and `ottermate` said only that the application closed the connection.
`pix.log`, at trace level, ended with the automation sockets switching off and no error. Run again without
automation, the console said why at once: an `IllegalArgumentException` from `StreamTexture` on the main thread
("a stream needs a slot to show and one to write: 1"), a bug in the feed's first draft. So under automation an
uncaught exception on the main thread reaches neither the log file nor the driver. It cost one run here; for an agent
driving an application it is the difference between a finding and a mystery. The framework could log it before the
shutdown it starts, and `ottermate` could print the application's last error with "closed the connection".

## FN-3 · The template is an editor, so a port starts by deleting it 🔬

Generated, the project is a tabbed Markdown editor: of its 50 files, 30 were the editor's (`Editor`, `Doc`,
`TextFile`, `Markdown`, eight jobs, `Workspace`, `Buffer`, `Navigator`, their tests), deleted before Rasterware's first
line. What was kept (`Recipes`, `PixApp`, `Pix`, `Look`, the poms, `native-build.cmd`, the icon) is the part every
application needs, and some of it still described the editor: `Pix.java`'s usage, `PixApp`'s and `Recipes`' javadoc
(which also called the `View` a `@Component` with a lane of its own, a 0.1 description), and `Look.EMPHASIS`, a
Markdown colour. The generator has no slot for the project's version either, so it started at `0.1.0-SNAPSHOT`.
A `--shape blank` (one window, one view, one component, one job, no editor), and a `--version`, would make
"regenerate and rebuild" the short path it should be for every port still to come.

## FN-4 · Fitting a picture is a size heard and a percentage set 💡

The layout has no aspect-ratio length, so a picture fitted to its stage needs the stage's size (`NodeEvent.RESIZE`,
heard by the view) and its own, and sets its node's width and height as percentages of the stage on every resize
(`Fit`). The codec's `ImageView` said the same in 0.1. Every application that shows a picture writes this; a length
that keeps an aspect inside what it is given would remove it.

## FN-5 · Every run in the spike opens with a wall of "the stack is not the one it was built against" 🔬

With the spike's `v0.2` checkouts installed beside 0.1's in one `~/.m2`, `framework.stack` warns on every start, in one
line some 4,000 characters long, listing every pair of modules whose build ids differ. Each pair is true and none
was the cause of anything here, so the warning is read once and then skipped, which is when it will be missed. It
could name only the repository furthest upstream that differs, which is what its own advice ("reinstall from the
first repository behind these") needs.

## FN-6 · The wheel reaches a view as a scroll distance, with no notches, no pointer and no modifiers 🔬

Zooming about the pointer needs three things from a wheel turn: how many notches, where the pointer was, and whether
Shift was held (0.1 turned the picture with Shift and the wheel). `NodeEvent.WHEEL`'s `WheelEvent(dx, dy)` carries
only the distance a scroller would move, three em per notch at the turning node's em. So Rasterware divides by 48 px
(`View.NOTCH_PX`, three em at 16 px), which zooms more or less per notch as the window's UI zoom changes the em; it
hears `NodeEvent.POINTER` on the stage to know where the pointer last was; and it cannot tell Shift from none, so the
fine turn waits. A wheel event that also carried the notches (fractional, for a touchpad), the pointer in client
space and the node's box as `DragEvent` does, and the modifiers, would serve every view that is not a scroller: a
picture, a map, a 3D camera, a timeline.

## FN-7 · Text cannot follow the system's text size, and the zoom sizes text and controls together 🔬

Rasterware wants its controls sizeable (Ctrl+= / Ctrl+-) without its words getting too small to read. The stack's one size
knob is the window's zoom, which scales the root em, and `Metrics.ROOT_EM_PX` is a constant 16, so nothing reads the
system's text size (Windows' *Accessibility → Text size*). Rasterware sizes its controls in rem and its text in `dp`, which
honours display density and not zoom ([layout.md](layout.md)); that keeps text readable, but at one size for everyone.
A root em read from the system, and a text size that follows it and not the zoom, would serve every application whose
controls and words want different knobs.

## FN-8 · A one-line label could only be cut at its edge, through a glyph 🔬

The bar's name has to fit whatever room is left, and a file's name says most at its start and its extension. A label
kept to a line (`wordWrap(false)`) was cut where its box ended, through whatever glyph was there, and an application
cannot cut it better itself: the glyph advances are the layout's, and a view reads them only a frame late
(`Node.layout()`), from a resize that does not fire when only the text changes. **Added upstream** (vexelray-gui):
`Node.ellipsis(Ellipsis.END | MIDDLE)`. The layout cuts what is drawn, between characters, at the width it settles
on; the node's text, which is the accessible name and what a script awaits, stays whole. A cut label is drawn plain,
since its spans index the whole text.

## FN-9 · The window grew and shrank with the zoom, with no way to keep its size 🔬

Rasterware's Ctrl+- is meant to make the controls smaller so the picture has more room. `GuiWindow` scaled the window's
client area by every zoom step (`ZoomSizing`), so Ctrl+- three times took a 1180×720 window to 604×369: the controls
were smaller and the picture had less room than before. Right for a window sized to its content; wrong for one whose
content is the room left over. **Added upstream**: `Gui.zoomSizesWindow(false)`, which Rasterware's `Ui` sets.

## FN-10 · An asked half could move a node but not fade it, and a faded node was still under the pointer 🔬

The bar fades when the pointer rests, which is a value of time: drawn by the view's asked half (`@Draw`) at each
frame's moment, as the picture's zoom is. `Drawn` could set an offset, a stretch and a scale, not an opacity, and
`Node.opacity` is the told half's, set at a message, not at a frame. And a node faded to nothing still took the click
on what looks like the picture under it, unless it said `hitInert`, which an asked half cannot. **Added upstream**:
`Drawn.opacity(node, opacity)`, multiplied with the node's own, and a node drawn at nothing by it is passed over by the
hit test, subtree and all, so the pointer reaches what is behind it, and an ancestor still hears it move.

## FN-11 · A row cannot say "this child gives way first", and a view cannot ask what a rem is 🔬

The filmstrip and the name share the bar, and the strip is to give way first (layout.md). Flex here has grow, but no
shrink below a basis, no minimum or maximum width, so two children that both want room split it by their grow factors,
whatever the window. So Rasterware's view sizes the strip itself: it hears the bar's width, works out the cells that fit in
half, and sets the strip's width as a percentage of the bar. For that it needs a rem in px, and `Gui` keeps the zoom and
the density in `Seams`, where an application should not reach; so the view measures the Keep shown button, which is
two rem wide, and divides. It works, a frame late after a zoom. **Not fixed**: a `minWidth` /
`maxWidth` (or a shrink factor) would let the layout do it, and a public `Gui.remPx()` would retire the measuring.

## FN-12 · A pinch reached an application only as the whole window's raw gestures 🔬

The wheel reaches the node under the pointer (`NodeEvent.WHEEL`); a pinch reached nothing but the tree's gesture topic
(`Gui.gestures()`), tactroller's `GestureEvent` for the whole window, pans and taps among it, in millimetres and with
the pointer in window coordinates. A view would have subscribed to that topic through `Gui.mailbox`, which says it is
for the framework's widgets, filtered it for pinches, and hit-tested the pointer itself to know whether the pinch was
over its stage. **Added upstream** (vexelray-gui): `NodeEvent.PINCH` with `PinchEvent(phase, scale)`, given whole to
the nearest node under the pointer that asked, chosen when the pinch starts and kept until it ends. The twist and the
drift stay on the gesture topic.

## FN-13 · Every picture was drawn a gamma curve too dark, and a large one's fine detail darker still 🔬

*Fixed upstream, 2026-10-31.* "The gamma looks wrong in some pictures" was two faults, measured with grey bars written at
known sRGB values and read back from `ottermate shot`:

- **Every picture, every format** (vexelray-gui). A picture feed is uploaded `R8G8B8A8_SRGB`, so sampling it gives linear
  light, and the canvas must encode it again for the `B8G8R8A8_UNORM` swapchain. `TreeRenderer` asked for that encode only
  when the node's image *was* a linear `SampledImage`; since frame contract step 4 a node holds the `Feed`, which
  `DeviceImages` turns into its texture only later, so the test never matched and the encode was skipped. Bars at
  16, 48, 80, 112, 144, 176, 208, 240 showed as 1, 8, 20, 41, 71, 111, 160, 222. Dark pictures suffered most, which is
  why it read as "some". The renderer now also takes a feed that is a `picture()` as linear; the same bars now show
  exactly as written, from 8-bit, 16-bit and greyscale PNGs, a JPEG and an Adobe CMYK JPEG alike.
- **Pictures over 2560 px, and every filmstrip thumbnail** (vexelray-codec). `Picture.fit` shrank them by averaging
  the stored sRGB bytes, where `Resample` and the GPU's mips average light. One-pixel black and white lines in a
  5120 px file showed as 128 grey (bytes averaged) rather than 188 (light averaged); a 2560 px file, shrunk only by the
  mips, already showed 188. `fit` now averages in linear light, with `Resample`'s tables. Fine bright detail on dark
  ground (stars, lit windows, text) is where a photograph shows it.

**Not fixed, and not a gamma fault in Rasterware:** imagelib (imagelib-wrapper, the `image` crate) ignores a PNG's gAMA and
iCCP and a JPEG's ICC profile, and hands back the stored values as sRGB. A PNG written linear with gAMA 1.0 or a
linear ICC profile shows dark (1 … 222 for the bars above); a photograph tagged Adobe RGB or Display P3 shows a
little dull rather than with a wrong curve. Colour management belongs there, in the decoder, so every caller of the
codec has it: reading gAMA/cHRM/sRGB/iCCP from the `png` crate and the ICC from the JPEG, and converting to sRGB.

## FN-14 · A part could open, hide and close a window, but not put it full screen 🔬

*Fixed upstream, 2026-10-31* (vexelray-framework). `NativeWindow.fullscreen(boolean)` is there, borderless and keeping
the placement to go back to, and 0.1 reached it through `app.window()`. In v0.2 a part reaches a window only by sending
a `WindowCommand`, whose commands were show, hide, toggle and close, so there was no way to it at all. Added
`WindowCommand.fullScreen`, `windowed` and `toggleFullScreen`, carried out on the main thread between frames, and
`WindowFullScreen(window, on)`, a state topic said after each, so Esc can know whether to leave full screen or close.
It reports what the commands did; a window the OS takes out of full screen by itself is not reported.

## FN-15 · Two quick presses of a button were also a double click on what it sits in 🔬

*Fixed upstream, 2026-10-31* (vexelray-gui-widget). Clicks and double clicks bubble separately, on purpose (a row that
opens on a double click inside a list that selects on a click). But a `Button` or `IconButton` takes only clicks, so
pressing Next twice quickly stepped twice and then handed the double click to the stage, which puts Rasterware full screen.
Both buttons now take their own double clicks and do nothing with them; held by `ButtonTest`, which fails without it.

## FN-16 · An icon button pressed looked the same as one hovered 🔬

*Fixed upstream, 2026-11-01* (vexelray-gui-widget). `IconButton` filled hovered and pressed alike, so a click on Previous,
Next or Keep shown showed nothing of its own before what it did. Pressed is now the hover fill a press step deeper
(`Role.at(PRESSED)`), which the framework's colour fade carries in; held by `ButtonTest`, which fails without it.

## FN-17 · The title bar's buttons lit up in one frame 🔬

*Fixed upstream, 2026-11-01* (vexelray-gui, docs/plans/motion-by-default.md). The framework fades every colour a node
is given, but the title bar drew its plate and glyph into the button's picture (`TitleBar.Caption`), and a picture's
colours are not faded. The plate is now a node with a role background, and the glyph is drawn once per state and shown
by an opacity, which the framework now fades. The same plan made words, images, opacities and `visible()` fade, and
anything clickable shade itself, by default; Rasterware's picture layers, thumbnails and cell names say `paintCuts`, since
the view times those itself (`Toss`, `Glide`, `Shade`).

## FN-18 · A stage resized is drawn a frame out of step with its picture 🧭

*Not fixed.* The picture's layers are sized as a share of the stage, and the view's lens zooms them in its asked half.
When the stage changes size (a window resized, Keep shown, full screen), layout and the lens take the change a frame
apart, so for that frame the picture is drawn at the wrong size: on Keep shown, 1023 px wide, then 1083, then 963. So
Keep shown cannot be eased into yet; an ease made it pop larger before shrinking. What would let it: a node that fits
an image's aspect inside its box itself, or a size change the told half makes and the asked half sees in the same frame.

## FN-19 · A node taken out cannot be put back, so a thing that comes and goes cannot fade 🔬

The splash and the controls it stands in for (Previous, Next, the zoom) were written to be removed and inserted
again, so the framework's presence motion would fade them in and out. `Node.remove()` posts a `Remove`, and the
reconciler releases the node and its subtree on it, so the later `insert` of the same handle finds nothing and does
nothing, with no error. The splash went away with the first picture and nothing came back with the last; the first
check drove only the one direction. They are shown and hidden now (`Node.visible`, which keeps identity), and so come
and go in a frame. The framework's own context menu met the same wall in the same week and fades its opacity by hand
before hiding. What would stop it: a `remove` that refuses a handle used again (a startup error rather than a silent
no-op), and a way to take a node out of view with the presence motion and keep it, `visible(false)` eased as an
add and a removal are.

## FN-20 · The title bar hands the wordmark a paint, and a raster cannot hold one 🔬

`TitleBar.Wordmark.ink` takes a `Paint` (`Role.INK` at rest, `Role.ACCENT` in the pointer's state under it) since
2026-11-05, so a theme swapped later reaches the bar's own text wordmark at draw time. Rasterware's wordmark is a
raster lit in a colour, and a `Feed` has no tint a paint could feed: `Wordmark.bar` resolves the paint against
`gui.theme()` when the bar hands it over and keeps one raster per colour. So after a theme swap the mark stays in the
old theme's ink until the pointer next crosses the lockup.

What the framework could do: a paint-valued image tint on `Node` (`imageTint(Paint)`, multiplied in the shader), so a
mark drawn white once is lit in whatever the theme says, every frame. Then `bar` would hold one white raster and pass
the paint straight through, as the framework's own text wordmark does.

**Fixed upstream 2026-11-08** (SDG plan, slice 5), not as asked but to the same end: the wordmark is a drawing now,
`/wordmark.sdgb`, its face in the SDG role `tint`, and a drawing with no tint of its own takes its node's text colour,
a paint resolved in each frame's theme. So `Wordmark.bar` sets `textColor(ink)` as the text wordmark does, holds one
drawing, and follows a theme swap and the pointer.

## FN-21 · An SDG drawing could not cross the bus, because it holds arrays 🔬

Rasterware opened `.sdg` drawings from the first day codec-image read them, but drew the poster: `ReadPicture`
answered with a `Feed` of the CPU-rendered raster, which is soft at any zoom past its size. Showing the drawing itself
meant answering with codec-image's `Picture.drawing()`, an `ImageSdg`, and the processor refused the reply (T2.4):
`SdgDrawing.pageWidths` is an `int[]`, and the look's values and the pages' `Pixels` are arrays too. A `Feed` crosses
only because `Shareable` names it as a handle.

Fixed upstream on 2026-11-08 rather than worked round: `Shareable` names `ImageSdg` beside `Feed`, as the same kind of
handle, built once by a job and only read by the GUI thread (`anSdgDrawingMayCrossInAPayloadThoughItHoldsArrays`). The
cost is the same trust a feed already has, that its maker never changes it after. What would remove the trust: the
copier T2.4 rules for, or a drawing whose pages are feeds.

## FN-22 · The tracer cannot fit sharp corners 🔬

The canvas's Trace board offers **Corners**: *round, as the pixels are*, or *fit sharp corners*. vexelray-fields'
`Trace.Options` has colours, texels, spread, under, oversample and flatness, and nothing that finds a corner: an edge is
cut on the fine grid and comes out as round as the pixels made it. So the panel has no Corners control (docs/trace.md).
What the stack could do: a corner fit in `Trace` (a region's boundary fitted to lines and arcs where it turns sharply, as
an MSDF keeps its corners), as an option, with its own case in the conversions bench.

**Prototyped (2026-11-10)** in `-core` from parts the stack already has: `CornerFit` (geometry) and `CornerTrace` (each
traced layer's own SDF contoured, fitted, then stored as an MSDF), measured by `CornerTraceBench`
(`mvn -pl pix-core test -Dtest=CornerTraceBench -Dbench=<dir> -Dbench.pictures=<a;b>`). Nothing in the app uses it.

- **No edge detector is needed, and no transform.** The tracer's regions are the edges, and each layer's stencil already
  places its edge between the pixels: contour it at 127.5 (marching squares), a sample at the texel's *centre*
  (measured: half a texel off otherwise). Fourier smoothing would round the very corners this is for.
- **The pipeline:** contour → corners (a turn over ±3 units that stays put at ±6, so a small circle is not one) → the
  two sides extended to meet → each run between corners smoothed (¼ ½ ¼, four passes: the cut grid leaves a ~0.5 px
  stair) and fitted with cubics by least squares (Schneider), 0.2 px tolerance → a `Shape` → `shapeToMsdf` →
  `fieldToSdg(MSDF, …)`, the layers' fields packed on one page.
- **Results**, 6 colours, Save's quality: drawn shapes 16.5 KB traced → 14.1 KB fitted at 0.5 texel a unit, every
  corner of a star and triangle sharp at 4×; the VexelRay logo 252 → 184 KB, its wordmark crisper than traced; fitting
  costs 0.1–1.4 s on top of the trace. **A 512 px screenshot's text does not survive 0.5 texel a unit** (1 px strokes);
  at 1 texel a unit it reads as the trace does but is 877 KB against 369 KB and takes 43 s.
- **What the stack lacks for it, each a gap of its own:**
  1. *`SvgToSdg` writes plain SDF stencils*, though the format has `msdf`: a path drawing's corners stay sharp only down
     to its texels, so a 240-unit drawing took 1024 texels (68 KB) to look sharp. Building MSDF layers by hand meant
     re-packing pages, which `Assembly` (package-private) already does.
  2. *`shapeToMsdf` is brute force over every edge for every texel*: 43 s for the screenshot's 43 k pieces. A spatial
     index (or msdfgen's per-edge bounds) would make it linear-ish.
  3. *`maskToShape` gives few straight lines* (20 for a disc and a triangle), and `sdgToMask`'s per-layer masks did not
     read as one layer each, so neither could be the contour step.
  4. *`svgToSdg` threw `NegativeArraySizeException` in `Cover`* on an SVG with a far-off control point (a fit bug of
     mine, since fixed): a bad path should be a refused path, not an overflow.
- **Still wrong in the prototype:** layers are fitted apart, so at an acute corner the layer below can show a fringe
  past the one above; acute ends of thin strokes still spike a little; rings under 24 units are left exactly as cut, and
  mid-size glyphs are softened by the smoothing. The density should follow the picture's smallest features, not be fixed.
  In `Trace` itself, with the regions' shared boundaries in hand, both edges of a boundary could be one fitted curve,
  which would end the fringes.

## FN-23 · A node's box is reported where it is drawn, so a view that measures what it moves chases itself 🔬

The trace is compared with its picture by drawing it, at the picture's zoom and offset, in a box right of the line
(`TracePanel`). The first way: centre it in that box as the picture is centred in the stage, measure where layout put it
(`NodeEvent.RESIZE`), and move it by the difference. Two things the framework does made that fail:

1. **A child wider than a centring parent is laid out from its start**, not centred about the parent's middle as CSS
   does, so where it lands was not where the arithmetic said, and the trace was drawn 149 px off.
2. **The box a `RESIZE` (and `tree`) reports includes the node's `Drawn.offset`.** Measuring the trace after moving it
   gave the moved box, the next move was computed from that, and it swung between two places every frame; `settle`
   timed out ("frame still owed").

Done instead: the trace is laid out at its box's top left, and moved by what the picture's fit says, measuring nothing.
What the framework could do: report the laid-out box apart from where it is drawn (`NodeLayout.rect()` the layout's, a
`drawn()` beside it), and centre an overflowing child as CSS's `justify-content: center` does.

## FN-24 · A segment stretched to its row leaves its options at the start and the rest dead 🔬

`Segment`'s node in a column that stretches its children is as wide as the column, its options packed at its start and
the rest an empty track that looks pressable and is not: `click trace.gradients` landed in the middle and changed
nothing. It is wrapped in a row so it keeps its own width. What vexelray-gui could do: a segment given a width shares
it among its options, as a tab strip does, or keeps its own width whatever its parent asks.

## FN-25 · Drawing one node as another is drawn is the view's own arithmetic 💡

The trace must move and zoom with the picture exactly, wherever the lens and a step's throw put it. `View.draw` repeats
the picture's scale and offset on the trace's node every frame, plus a fixed shift. Any compare, a before/after, an
onion skin (the Frames board) will want the same. What the framework could do: a `Drawn.follow(node, leader)` that draws
a node with another's transform, so a second view of a picture is one line and cannot fall a frame behind.

## FN-26 · The stack decodes every format a picture comes in and writes two 🔬

The Convert board offers PNG, JPEG, WebP, GIF, SVG and SDG, each with its knobs (quality, chroma, colours, dither).
imagelib decodes all of them and encodes none; the recorder encodes AV1 video only; vexelray-fields writes PNG
(`Png.write`, pure Java, no quality to choose) and SDG. A GUI may not touch AWT (`NoAwtGuardTest`), and a job could
but would drag `java.desktop` into the native image, so ImageIO is no way round it. The panel offers PNG and SDG and
leaves the four out (docs/convert.md), with their knobs.
What the stack could do: an `encode(Frames, Format, Options)` beside imagelib's `decode`, over the same Rust crates
(`image` writes JPEG, GIF and lossless WebP; `libwebp` lossy), returning bytes; and an SDG → SVG conversion in
`Convert` for the vector one, a layer per path where its stencil came from one.

## FN-27 · A focused button hidden hands the focus ring to the window's first control 🔬

Convert's Save is pressed with the pointer, the panel closes (its column `visible(false)`), and the next frame
draws the focus ring on Previous, at the stage's left, which nothing touched. Focus seems to go to the first focusable
node when the focused one is hidden, and to show its ring as if the keyboard had moved it. Not worked round. What
the framework could do: a focus that leaves a node hidden by a pointer press goes nowhere visible (or to the node that
opened the panel, the badge here), and a ring only follows the keyboard.

## FN-28 · No turn and no perspective, so a peel can only fan flat 🔬

The Layers board peels a drawing's layers apart in 3D: the stack tilted back and turned, each layer lifted along the
depth. `Drawn` has a scale, an offset and an opacity, and nothing that turns a node or sets it in perspective (the TODO
already waits on a `Drawn.turn` for R / Shift+R). So the peel fans the layers flat, down and right, smaller as they
spread, each framed as a sheet (`View.peel`, `LayersPanel.frames`). It reads, but it is not the board.
What the framework could do: `Drawn.turn(node, radians)` first, then a node transform with a perspective (a 4×4, or a
tilt about x and a depth), drawn by the canvas as a quad with its corners where the transform puts them.

## FN-29 · A layer's distance field cannot be shown as itself 💡

The board's *Show distance fields* draws each layer's field as bands about its edge. A node draws an SDG as the
drawing it is (`Node.sdg`); nothing draws the field under a stencil (its distance as colour, or isolines). Left out.
What the stack could do: a look for an SDG layer that paints its distance, `Look.distanceBands(spacing)`, as the
effects on SDG already take a look per layer.

## FN-30 · `-gui` compiled alone against an older `-core` crashes the processor 🔬 (fixed upstream)

Fixed upstream 2026-11-10: each signature the wiring reads that names a type that does not resolve is said once, with
"build that module first", and nothing else is checked or written (vexelray-framework's `Unresolved`). What was found:

`mvn -pl pix-gui compile`, after `-core` gained a message but before it was installed, failed with
`NullPointerException: ... "element" is null` from the compiler, naming no file, no class and no message. Built from
the parent with `-am` it compiled. What the framework's processor could do: when a class `Core` lists is not on the
class path as compiled, or lacks what a `@Hears` names, say which and that the module before it needs building.

## FN-31 · `exec:exec` without `compile` runs `-gui` against a stale `-core`, and the window quits in silence 🔬 (fixed upstream)

Fixed upstream 2026-11-10: a module the application was built against from its own commit, loaded from another, is an
error naming it and saying to run with `compile`, and the process exits 3 (vexelray-framework's `StackCheck.own`). Why
the window then quit with nothing logged: the error reached the log only after the automation socket had closed, and
`ottermate`, seeing the connection drop, stopped the process first. The framework now logs what stops a run, and flushes,
before it closes anything. What was found:

`mvn -q exec:exec` from the parent, with no `compile` goal, resolved `pix-core` from the local repository (an install
from `df22435`, days old) rather than from the reactor, against the `pix-gui` built from today's sources. The
application logged the stack-mismatch warning (FN-5's: `pix-core is df22435…, but pix-gui was built against
88e695b…`), reached `phase RUN`, and closed 150 ms later with nothing logged as why; `ottermate` only said that the
application closed the connection part-way through the reply to its first `await`. It happened twice before the cause
was looked for, and once looked like a playback fault. With `compile exec:exec` it runs. What was done: every launch
here goes through `compile exec:exec`, as CLAUDE.md's lines already show. What the framework could do: when the
mismatch is between modules of the application itself rather than of the stack, refuse to start and say which module
is stale and that `compile` (or an install) fixes it, rather than warn and then exit without a reason.

## FN-32 · A feed's node drawn at nothing may never hear the hand-over that would show it 🔬

An empty feed draws a white placeholder (`AtlasTexture.placeholder`, 1x1 white), so a picture that plays has its feed's
node drawn at nothing by its asked half until a frame is due. But a feed learns whom to wake when its renderer first
draws it (`Feed.wake`), and a node drawn at nothing may never be drawn, so the first hand-over wakes nobody and the
asked half, answering `Frame.NEVER` (no time, no later slot), is never asked again. The codec's `ImageView` and
`VideoView` look again every 16 ms while a first frame is coming instead. What it costs: a frame a widget asks for
with nothing to show, for the moment a file is opening. What the framework could do: register the wake when a node
first names a feed (`Node.image(Feed)`), or draw an empty feed as nothing rather than as the placeholder, and either
removes the look.

## FN-33 · `Node.image(Feed)` takes no region, so a picture that plays cannot be mirrored 🔬

`ImageView`'s pose mirrors a picture by reading its texture the other way (`ImageRegion` reversed). A feed is shown
with `Node.image(Feed)`, which clears the region, so a picture that plays is shown unmirrored when its pose is
mirrored, where 0.1's stream was mirrored like a still. Rasterware has no mirror yet (TODO, *Look closely*), so it does
not show here; vex-suite-common's viewer does. What the framework could do: `Node.image(Feed, ImageRegion)`, as for a
texture.

## FN-34 · The widget library's seam was there, and nothing said a widget outside vexelray-gui could use it 🔬 (fixed upstream)

Fixed upstream 2026-11-10: the processor refuses a `@View` that names `spi`, imported or spelt out (vexelray-framework's
`SpiBoundary`), and vexelray-gui's `SeamsMapTest` holds `seams.md`'s table to every public method of `Seams` (it found
`resizing` missing). What was found:

Step 5 of vexelray-gui's frame contract needed vexelray-codec's `ImageView` and `VideoView` to answer each frame with an
asked half. `Asked` said it was "registered by the host, never by an application", `Seams.ask` said "the host's", and
frame-contract.md said widgets are parts without saying how one registers its half. So the question put to the author
was whether to build "a door for widgets", which would have restated T7.6 and its checks. The author remembered that
this had come up before with an easy answer: `Seams` is, by its own class Javadoc, the widget library's seam as well
as the host's, and vex-suite-common's `TerminalScreen` (a widget library in another repo) already registers through it.
`ask` was on it all along. What was done: `Asked`, `Seams.ask` and threading.md T7.6 were corrected, and vexelray-gui
gained `docs/reference/seams.md`: which seam is whose, what an application uses instead, how the boundary is held, and
how a widget writes and tests its asked half. Writing it found one more thing: `Seams`'s Javadoc said the processor
refuses a `@View` that imports `spi`, and it does not yet (owed with phase 4's `@View` checks), so `Seams.of` is a
public static an application could call. What it cost: a round of questions to the author, and a proposed change to
the threading model that was not needed. What the framework could do: keep the map current as seams are added (a
test that every public method of `Seams` appears in seams.md's table would hold it), and build the `spi` refusal.

## FN-35 · `await window/landmark` is refused, though the guide says a target may name its window 🔬

The New SDG check had to wait for a control in the dialog that the New menu opens. ottermate's guide (*An application
with more than one window*) says a target may name its window as `window/landmark` for every verb that takes one,
`await` among them. `await new-sdg/new.create` answered `err ... 'new-sdg/new.create' is in window 'new-sdg', and this
driver is window 'main'`: the reply finds the landmark in the other window and then refuses it. What was done: the
script chooses the window first (`window new-sdg`, after a `settle` so the window is open), then awaits the bare
landmark. What it cost: one run. What the stack could do: let `await` go to the named window as `click` does, or say in
the guide that `await` acts on the chosen window only.

## FN-36 · A segment's options have no landmarks, so a script clicks them by position 💡

The New SDG window's Size in, Starts and Mode are `Segment`s. A script can reach the segment by its landmark, but its
options are children with no landmark, and a click on the segment lands between two of them. The check clicks options
at coordinates read from `tree`, which holds only while the window keeps its declared size and its zoom. What the stack
could do: name each option after its segment and value (`new.mode.mask`), as `ListView` rows are reachable, or a verb
that chooses an option by its label (`choose new.mode Mask`).

## FN-37 · A part that is not the renderer cannot be handed pixels to read 🔬

Slice 3's snapping brush reads the colour of the picture traced over at each texel it paints, on the `sketch` lane. The
picture is decoded by a job (disk is a job's), and a reply can carry pixels only as a `Feed` or an `ImageSdg`, the two
handles `Shareable` admits; a `byte[]` is refused, rightly. `Feed` is documented as shared between a producer and the
GUI thread (T7.3), and `chain(slot)` as the renderer's. What was done: `ReadBackdropPicture` answers with a still feed,
and the `Sketcher` reads `chain(newest())[0]` once and copies it. That is sound for a still, whose one slot is handed
over (an atomic write) before the reply is sent and never written again, but it reaches past the feed's contract.
What it costs: a copy of up to 26 MB, and a dependency on a method marked as someone else's. What the framework could
do: an immutable pixel handle a job may answer with and any part may read (`Pixels`, admitted by `Shareable` as
`ImageSdg` is, with its maker's promise not to change it), or a `Feed.read()` for a still that says it is safe from any
thread.

## FN-38 · A raster cannot be painted in a role, so the splash's scanlines are 24 boxes 🔬

Rasterware gained a light look (2026-11-13), and everything it paints had to follow the person's choice. The splash's
scanlines were a raster, a `Feed` of one texel column with every third row black at 45%: on the dark page a line all
but vanishes and shows only across the mark, but on the light page the same black drew a grey band over the whole
lockup, gaps and all. A `Feed` has no tint a paint could feed (FN-20 asked for `imageTint(Paint)`; it was answered for
SDG drawings, which take their node's text colour, and not for rasters). What was done: the raster became 24 boxes a dp
tall, each painted in `Look.SCANLINE`, a role of the app's own (black at 45% dark, the light page's own colour at 45%
light). What it costs: 24 nodes where one image did, and a layout that draws them a dp to the line rather than a
filtered texel. What the framework could do: a paint-valued tint for an image (`imageTint(Paint)`, multiplied in the
shader, resolved in each frame's theme as text colour is), so a mask drawn once in white is lit in whatever the look says.

## FN-39 · A player cannot be sent so far on from where it is, and does not say where a seek is going 🔬

The arrows seek a video 5 s back and on, and Shift with `,` or `.` a second (2026-11-13), each relative to where it is.
`Player` offers `seek(ms)`, absolute, and `position()`, which is the feed's time: that stays where it was until the
seek's first frame is made, which for a 1080p MSMPEG4 file is several hundred ms. So two presses inside that each went
on from the old place, and the second was lost: twelve → presses sent quickly put Big Buck Bunny 41 s in, not 60. A held
arrow, auto-repeating, would barely move. What was done: `View.skip` remembers where it last sent the picture and when,
and a press within 500 ms goes on from there instead of from `position()`; a click on the track, a frame step, or
another picture playing forgets it. What it costs: a guess at how long a seek takes, and a few fields of the view's
that only shadow the player's own `seekTo`. What the framework could do: `Player.seekBy(ms)`, relative to a seek still
waiting if there is one, under the lock that already holds `seekTo`; or `position()` answering a waiting seek's target.
Every player with a skip key (0.1's, the video-player demo's) writes this.

## FN-40 · The processor's technique check attributes records too early, and no application with one compiles 🔬 (fixed upstream)

Fixed upstream 2026-11-15 (vexelray-framework `6027ca8`): `TechniqueCalls` is a `TaskListener` on `ANALYZE`, as
`StepCheck` is, and `TechniqueCallsTest` compiles a record with a compact constructor, which failed with Rasterware's
error before the fix.

Found 2026-11-15, putting Rasterware's video on the device feed. With vexelray-framework at `5708ead` or later installed,
`pix-core` stops compiling, its last commit as well: every record with a compact constructor (`Filmstrip`, `Pictured`,
`Viewer.State`, nine in all) is refused with "invalid canonical constructor ... must not contain explicit constructor
invocation". The cause, read from the code: `TechniqueCalls.check` runs on every root element while the processor's
round runs, and calls `Trees.getElement` on each class and call in it. On a tree not yet attributed that makes javac
attribute the class there and then, which adds the compact constructor's implicit field assignments and `super()`
to its tree; when javac attributes the class again in its own phase, it finds a constructor call it did not write and
refuses the record. `TechniqueCallsTest` passed because none of its sources has a compact constructor. Nothing was
done about it in Rasterware: no application can, short of an older processor. What the framework could do: run the check after
attribution (a `TaskListener` on `ANALYZE`, which `StepCheck.install` already shows how to install), where
`getElement` reads what javac already decided, and add a record with a compact constructor to the test's sources.

## FN-41 · A view is never told the window went to the back, so a video cannot be held while it is 🔬

Wanted (2026-11-15, a video's sound): a picture that plays is held while Rasterware is not in front, as 0.1's was, so
a video started and then left behind another window is not heard over it. `Player.hold(boolean)` is there for it. What
the framework offers: `InputDispatcher` sees tactroller's `FocusChanged` and keeps `windowActive`, readable as
`gui.focusState().windowActive()`, and it asks for a frame when that changes; nothing is published. A `@View` hears
only messages, and its asked half is static and pure, so neither can notice the change without polling the `Gui` from
somewhere that runs each frame, which is the reaching around CLAUDE.md forbids. Nothing was done: the hold waits on
this, and stays in TODO. What it costs: a video plays on, heard, behind other windows. What the framework could do:
publish the window's own focus as a message on the window's topic (`WindowFocus(window, focused)`, a state topic so
a view made later hears where it stands), which any media application, and any that pauses a game or an animation in
the background, would subscribe to. Note that a background run under automation is never focused, so a hold keyed
on it alone would leave every scripted video paused: the message wants to say whether the window is cloaked too, or
the hold a way to be overridden for a script.

## FN-42 · A sound file cannot be opened anywhere Rasterware may hold it, and does not say how long it is 🔬

*The open, resolved upstream 2026-11-15* (vexelray-codec, the first of the two below): `Sounds.cue` returns a `Track` at
once and opens it on a thread of its own, keeping what is asked of it meanwhile, and `Sounds.probe` says what a file
is as values a job can send. Rasterware's read probes, and the view cues the track of the sound shown. *The length,
resolved upstream the same day*: ffmpeg-wrapper's `ffw_audio_duration_us` and `Audio.durationMicros`, and
`Track.duration()`. Windows' natives have it; Linux's do not until its next decoding build, and the lookup is optional,
so there the length is -1 and no seek track shows. One gap remains, and it is the framework's: the asked half cannot
read a track's time as it reads a feed's, so the view reads it on a `Timer` tick and hands it over as an anchor the
playhead runs on from. A `Feed`-like clock handle a track could expose (its time and whether it runs, readable in a
`@Draw`) would make a sound's playhead exactly what is heard, as a video's is.

Wanted (2026-11-15): an audio file in the folder plays like a video's sound, with Space, the seek track, ↑ ↓ and M.
vexelray-codec-audio's `Sounds.open` gives a `Track`, and says to run it in a `@Job` because it blocks: it reads the
file's streams and opens the device. But a job's reply cannot carry the `Track`: the processor lets only deeply
immutable values cross a lane (`Shareable`, T2.4), and the handles it admits are vexelray-gui's `Feed` and `ImageSdg`.
The view, which could hold the track, runs on the GUI thread and may not block; a component on the logic lane may not
either. A video does not meet this because the codec's `Player.play` returns at once and opens the file on its own
thread, and the view holds the player; there is no such open for a `Track`, and `Footage` refuses a file with only
sound ("not a video"). Nothing was done: audio files wait on this, in TODO. A thread of Rasterware's own to open it
would be the reaching around CLAUDE.md forbids.

Second, `Track` has no duration (codec-audio's README lists it as not yet), so a seek track cannot be drawn for one.

What the framework could do, either of:
- **codec-audio**: an open that returns at once, as `Player.play` does: the track made at once, the file and device
  opened on its own thread, every call before that kept and given to it once open (as `Player` keeps its volume while a
  video is still opening), and `failure()` saying why it never played. Then the view holds it as it holds a player.
  With `duration()` beside `position()`.
- **the processor**: `Track` admitted as a handle as `Feed` is, so a job opens it and answers with it, and the view
  closes it when it stops showing it.

The first matches how video already works, and what any music player on the stack will want.

## FN-43 · A player that failed while staging its feed said nothing, and its thread died 🔬 (fixed upstream)

*Fixed in vexelray-codec, 2026-11-17.* Rasterware's Linux native image was built without the FFM registration for
`vkCmdBlitImage`, so a video's player failed as it staged its feed (`FeedSlots.<init>`, from `Feed.stageLent`). The
poster stayed up, the timeline never moved, and nothing was said: `Player.open()` caught a file that would not open,
and `run()` caught a frame that failed, but the staging between them was in neither, so the throw left both, `failure`
was never set, the owner was never told, the opened `Playable` (decoder, file and sound device) was never closed, and
the thread died. The only trace was atchung-probe's uncaught-exception line in the log. Fixed: the staging is caught
as opening is (`PlayerTest.framesThatCannotBeStagedAreRefusedWithAReasonAndTheFileClosed`, and the same for an
`Error`). Rasterware's side was its own gap: `View` read a sound file's failure and never a video's; it now reads
`player.failure()` on the tick it already ran for sound files (`PlayTick`, was `SoundTick`). **What it showed:** an
exception that kills a thread the framework does not own reaches the log and nobody else. vexelray-framework's
`docs/plans/problems.md` plans a `Problem` message, with a remedy chosen by whoever caught the failure, and the
uncaught-exception handler as its backstop.

## FN-44 · A text node later in the tree than a picture's image is drawn under it, not over it 🔬

Wanted (2026-11-17): a video that will not play says why over the frame it stopped on, in the stage's note. The note
is appended to the stage after the picture's layers, and `TreeRenderer` says submission order is paint order, so it
should be drawn over them. It is not: `ottermate tree` shows the note laid out in the middle of the stage, with its
text and its shade at 1, and the screenshot shows only the picture; hiding the picture's layer shows the note where
the tree says it is. What covered it was the poster, an ordinary image on the layer (the failed player never handed
a frame over, so the feed was empty), so images are drawn after the tree's text, whatever their order; whether a feed
is too was not measured. What was done: the failure is said as a file that is not a picture is, in the note in the
picture's place, the picture faded out as `clear` fades it (`View.failedPlaying`). What it costs: the frame a video stopped on cannot be shown with the reason over it, and
anything Rasterware would lay over a picture (a caption, a badge) is under it instead. What the framework could do:
draw images in tree order, as `TreeRenderer`'s javadoc says, or document that they come after text and give a way
to put a node over them.

## FN-45 · A drawing cannot be mirrored: a node draws an SDG with no region to read the other way 🔬

Wanted (2026-11-18): H and V mirror the picture shown. Turning is `Node.rotate`, for anything a node draws. Mirroring
has no transform of its own: `Node.scale` and `Drawn.scale` take a positive factor only, and `Drawn.stretch` is
positive too and stretches the node's own picture, not its children. What does mirror is `Node.image(feed, region)`
with the region's corners swapped, which `Node.image`'s javadoc names for it; so a still picture, an animation's frames
and a video's are mirrored that way (`Turn.region`, `Ui.layer`). A drawing is drawn by `Node.sdg`, which takes no
region, so H and V do nothing on a drawing, since its layer would only be turned: H on a drawing turned a quarter would be a
half turn of it, not a mirror. What it costs: a drawing cannot be mirrored, and every viewer on the stack wanting a flip writes the
same region swap and finds the same hole. What the framework could do: a signed scale, or `Node.mirror(boolean x,
boolean y)` in the visual-transform layer beside `rotate` and `scale`, applied to the subtree whatever it draws.

## FN-46 · Reading an AV1 video's poster again and again corrupts the native heap, and the process dies 🔬

Found 2026-11-20 checking the convert queue (docs/convert-queue.md) live: with two videos made one after the other, the
run died with no Java trace and no `hs_err` file, three times in seven runs. Windows logged `java.exe` stopped by
`0xc0000374` (heap corruption) in `ntdll.dll`. After each video is written, the folder is listed again, so the new
`.webm` gets its thumbnail and its filmstrip cell read. That is what the queue adds; the encoder is not the cause.

Measured, headless in `pix-core`'s tests, with no window and nothing else running:

| Loop, on one thread unless said | Result |
| --- | --- |
| `ConvertPicture` to WebM, `cube.gif` then `sphere.gif`, 12 encodes | survives |
| An encode while another thread decodes a GIF (`ReadPicture` of `cube.gif`) | survives |
| An encode while another thread reads a `.webm`'s thumbnail (`ReadThumbnail`) | survives |
| `ReadPicture` (null `Feeds`) of the AV1 `.webm` Rasterware wrote, again and again | dies on the second read |
| `Videos.poster(webm, 0, true)` and `Videos.poster(webm, 192)`, again and again | dies after about 55 rounds |
| The same two calls on `big_buck_bunny_1080p_stereo.avi` (MPEG-4), 150 rounds | survives |

One of the headless deaths left a JVM crash report: an access violation reading `0xffffffffffffffff` inside
`ucrtbase`'s free, called from `avutil-60` ← `avcodec-62` ← `avformat-62` ← `ffwrap.dll`, under `Ffmpeg.open` ←
`Videos.open` ← `Videos.poster`. FFmpeg was freeing memory while opening the file, which is where a heap corrupted
earlier shows itself. So it is AV1 decoding through `Videos.poster`, not concurrency and not the encoder. The AV1 decoder changed on
2026-11-15 (vexelray-codec TODO; ffmpeg-wrapper `98eae65`, Windows' FFmpeg built from source with
`native/patches/libdav1d-get-buffer.patch`), and is the first suspect: a poster decodes with no lender, so dav1d's
patched `get_buffer` path is taken without the memory it was patched for.

What it costs: any run that reads AV1 videos enough times dies. Stepping through a folder of them is enough, with no
conversion at all. The queue makes it likely within minutes, since each video it writes is read straight away. Not
worked around here: the listing is what puts a finished conversion in the filmstrip, and skipping it would only make
the crash rarer. What the stack could do: find the double free or overrun in the AV1 path (a debug CRT or Application
Verifier on the loop above shows where), and add that loop to vexelray-codec's tests so it stays fixed.

## FN-47 · A native decoder's crash is the application's, since every decode runs in its process 🔬

Asked 2026-11-21, after FN-46: can decoding run in a process of its own, so a codec that corrupts its heap kills only
itself, without adding a copy to each frame? Not built and not measured here; this is the case for it, read from the
code and the plans, for the stack to weigh.

What is wanted: a decoder that dies, by an access violation, a heap corruption (`0xc0000374`, FN-46) or anything else
native code can do, costs Rasterware one file shown as "would not decode", not the whole run. No `catch` can give that
(`ReadPicture.safely` says so), and FN-46 shows it is not hypothetical: stepping through a folder of AV1 videos is enough
to lose the application.

What the stack offers instead: every decode runs in the application's own process, through `ffwrap.dll` under
`Videos` and `Pictures`, on the offload lane or the `Player`'s thread. There is no way to run it anywhere else.

Why it can be done with no extra copy, read from vexelray-gui's `docs/plans/device-feed.md` (step 3, *Lent*): a
playing feed already does not let the decoder own its frames. `Feed.stageLent` and `Feed.lend` hand ffmpeg-wrapper's
`get_buffer2` blocks of the feed's host-visible staging; the decoder writes each frame there, and `FeedSlots.land` copies
it on the GPU from there into the slot's planes. The CPU copies no byte. What crosses between the decoder and the feed
besides the pixels is small: which block, the planes' offsets and strides, and the tokens `reclaim` and `letGo` carry.
So the pixels only need to be in memory both processes map, and the rest can go over a pipe:

- **The lent chunks become shared sections.** The application makes each chunk a pagefile-backed section
  (`CreateFileMapping`; a `memfd` on Linux), maps it, imports the mapping into Vulkan as the staging buffer
  (`VK_EXT_external_memory_host`), and duplicates the handle into the decoder's process, which maps the same pages.
  The decoder writes them as it writes the lent blocks now, and the GPU copies from the same physical pages: one write
  and one GPU copy, as today. A chunk is already far larger than the import's alignment
  (`minImportedHostPointerAlignment`, usually 4 KiB). On the CPU side the pages are ordinary cached memory, which is
  what the lent chunks went out of their way to be (host-cached, as dav1d reads its reference frames back).
- **The bookkeeping is a few dozen bytes a frame on a pipe**: "a frame in block X, planes at these offsets and
  strides" one way, "block X reclaimed" the other. A new chunk is a new section and a duplicated handle.
- **A dead decoder is a closed pipe.** The application keeps the sections mapped, so no page a frame in flight reads is
  freed under it; every block comes back, as `letGo` brings them back now, with "the producer died" a second cause
  beside "the producer closed". The worst a decoder gone wrong can do to the shared pages is wrong pixels in a frame.
- **There is a precedent for the Vulkan half.** `dxgi-bridge`'s `VkInterop` already imports Win32 shared handles into
  Vulkan (`VK_KHR_external_memory_win32`, and fences as timeline semaphores).

What it costs, and where to doubt it:

- **The application must trust nothing the decoder says.** Every offset, stride and size is checked against its chunk
  before the copy is recorded. A copy recorded from a corrupt `bufferRowLength` would turn a decoder's crash into a lost
  device in the application, which is worse than today.
- **A worker executable**, kept running and started again when it dies, not one per file: a native image or a small C
  host around `ffwrap.dll`. A JVM started per file would add hundreds of milliseconds to every open.
- **Portability, not checked.** `VK_EXT_external_memory_host` is on NVIDIA, AMD and Intel on Windows and Linux.
  Whether MoltenVK has it is not known here; without it the fallback is the decoder decoding into memory of its own
  and one copy, which is the path a decoder that cannot use lent memory takes already.
- **Stills gain containment, not copies.** `ReadPicture`'s stills already go through heap arrays and a CPU mip chain
  into a device-free feed; moving their decode out changes what a crash costs, not how many copies there are. "No copy
  added per frame" is a question about video and animations.
- **Decoding on the GPU** (device-feed.md's open question 5) fits the same shape, with a shared texture instead of a
  section: a D3D11VA texture with an NT handle imports into Vulkan as `VkInterop` imports D3D12's.

Not worked around here: a process boundary in Rasterware would be a second decoder host beside the codec's, and the
stack is read-only to it.

### Where the boundary sits (settled 2026-11-21)

The author's call: the worker owns all of playback. The rest was left to engineering judgement, on the condition of no
shortcuts and APIs kept clean. Read from vexelray-codec's `Player` (its public surface, `open`, `once` and `lender`) and
device-feed.md:

1. **The worker owns everything native.** A playing video whole: what the `Player`'s thread does now, so `Playable`,
   `Footage`, seeking, pacing, its sound, and the sound's clock, which A/V sync needs on the same side as the frames.
   And every one-off native decode: `Videos.poster`, `Videos.probe`, `Sounds.probe`, and any image codec that calls
   native code. A decoder written in Java stays in the application: it cannot corrupt the native heap, and moving it
   would only add a copy.
2. **The application keeps what is drawn**: the feed, its slots, the landing and its mips, and every transform (fit,
   zoom, turn, mirror, the window's resize), applied by the canvas on every display frame. Sent to the decoder instead,
   a zoom would change at the video's rate, not the display's, a pipe's trip and a frame late; a paused video would
   need its frame scaled again for each step of a gesture; swscale, which device-feed step 3 took off the decoder,
   would come back; a feed's slots are one size, so each resize would be a new feed and new lent memory; and above
   1:1 the GPU samples the frame anyway.
3. **What callers see does not change.** `Player` keeps its public surface (`play`, `pause`, `toggle`, `hold`, `seek`,
   `step`, `loop`, `volume`, `muted`, `compression`, the readouts, `heard`, the `changed` callback, `close`), and
   `Videos`, `Sounds` and `Pictures` keep their signatures and return the same records. No `RemotePlayer`, no flag to
   choose: the `Player` becomes the application's end of a playback in the worker, its readouts a snapshot the worker
   sends whenever `changed` fires now. The package-private constructor on a test's clock and frames stays, so the
   pacing is still tested in-process.
4. **No in-process fallback.** A missing or unlaunchable worker fails at startup, with what is missing named, as a
   missing `ffwrap.dll` would. A silent fallback would hide the loss of the one thing the worker is for.
5. **The feed's producer half crosses as messages, its memory as sections.** The `Player`'s thread calls, now:
   `take`, `handOver`, `time`, `drop`, `stageLent`, `lend`, `chunk`, `reclaim`, `letGo`. In the application, one
   thread per playback reads the pipe and makes those calls on the feed, so the feed still has one producer thread and
   its contract does not change. `take` is a request and a reply: microseconds on a local pipe, and the worker decodes
   ahead, so it is never on the frame's path. `lend` answers with a new section's handle, duplicated into the worker.
   `heard`'s meter samples come back in a small shared ring of their own.
6. **Times cross with a measured offset.** `feed.time` is given in the application's `System.nanoTime`. Both
   processes' clocks are probably the same one (QPC, `CLOCK_MONOTONIC`), but nothing promises it, so the handshake
   measures the offset across a round trip and every time the worker sends is corrected by it, good to half a trip.
7. **Nothing from the worker is trusted.** Each hand-over's token, offsets and strides are checked against its chunk
   and the staged `PlaneLayout` before the slot is handed over. One that fails is a broken worker, ended as a dead
   one is (8), never a copy recorded.
8. **A worker per playback, and one for one-off decodes.** A playback's crash then costs that video and nothing
   else; a native image starts in tens of milliseconds, behind the poster already on screen. When a playback's worker
   dies, the `Player` lets go of every token, starts a new one at `position()`, and plays on. If that one dies too,
   within a few seconds of the same place, the video stays stopped with `failure` saying why, rather than looping
   through crashes. When the one-off worker dies, a fresh one takes each request that was in flight again, one at a
   time, so the request that kills it alone is the one answered with no picture, and the rest are answered as usual.
9. **Not in the first step: a decode size from what is shown.** Decoding an 8K video smaller for a small window
   changes the frames' size, so the feed's, and FFmpeg's `lowres` does it for some older codecs and not for AV1 or HEVC.
   Worth its own step later (`Player.shownAt(width, height)`, debounced, changing what decoding costs and never what
   is drawn), measured against decoding at full size.
10. **Handles are passed natively.** Windows: `DuplicateHandle` into the worker, with the pipe saying which is which.
    Linux: `SCM_RIGHTS` on a Unix socket, which Java's own `UnixDomainSocketAddress` channels cannot send, so a
    Panama call to `sendmsg`. macOS: to be checked, along with whether MoltenVK imports host memory; if it does not, a
    Metal buffer made over the section's pages without a copy is what it would rest on, not a CPU copy.

Where each piece goes: vexelray-gui's `Feed` lends sections (allocating, importing, the handle each chunk is shared
by); ffmpeg-wrapper builds the worker executable beside `ffwrap.dll`; vexelray-codec owns the protocol, the worker's
main, the `Player`'s application end and the one-off client behind `Videos`, `Sounds` and `Pictures`; the installer
ships the worker. Rasterware changes nothing but its packaging. FN-46's loop, run against the worker, is the witness:
the worker dies, a new one is started, and the application goes on.

**Built upstream 2026-11-21** (vexelray-codec's `docs/decoder-worker.md` has what and how): sections and their import
in vexelray and vexelray-gui, the protocol, one-off decodes and a worker per playback in vexelray-codec, and the
worker executable built there too, not in ffmpeg-wrapper, since it runs codec code above ffmpeg-wrapper. Rasterware's
part: `pix-gui`'s native builds copy `vexelray-decoder.exe` beside the executable from the codec's Maven artifact
(`decoder-worker-beside`), and `installer.json` ships it. *Seen* in `pix-debug.exe`, driven by ottermate: an H.264
MP4, a VP9 WebM and a GIF each shown with a playback worker of its own and one worker for every one-off decode, frames
from the worker on screen while playing and after a paused step a second on. One thing a script must know: `settle`
answers before a frame the worker has yet to send, so a step's picture is shot after waiting for it, not after
`settle`. **Linux, 2026-11-26**: `native-linux` copies the codec's `vexelray-decoder` (type `bin`, classifier
`linux-x86_64`, built by `vexelray-codec-worker -Pnative-linux install`) beside `pix` and sets its executable bit, which
a copy from Maven loses; `installer.json`'s linux section ships it. Built; not yet seen playing in Rasterware's native
Linux build. *Not yet:* a crash seen from Rasterware's side (the codec's witnesses kill workers; none was killed here),
and a `Track` and a hung decoder, still the application's (TODO).

## FN-48 · `Player.position()` reads a video's whole length for a moment after each seek 🔬

Found 2026-11-25, chasing "a few → presses on Big Buck Bunny and the picture goes black and silent". Since the decoder
worker (FN-47), `Playback.positionLocked` is `feed.now() - readout.seenPass()`, clamped to the length. A seek moves the
feed's time into a new pass at once (`Playing.goTo`: a whole pass, 596 s here, on from the last stamp), while
`seenPass` comes in the worker's next snapshot. Between the two, `position()` answers the whole length: one run's log
had `position()` at 596458 ms with the picture 22 s in. `View.skip` went on from `position()` when the last press was
over 500 ms old (FN-39), so a press landing in that window was a seek to the end, and the film stopped on its last
frame, which is black. Presses 3 ms apart read 596458 every time; at gaps of 5 ms and up it read right, so it was not made to happen at a
person's pace; it is what the symptom would look like if it did. What was done: the view takes where the picture is from
the feed's time modulo a pass, as `Player.positionOf` does for the seek track, which is right the moment the feed's time
is. What the framework could do: `Playback.position()` from `floorMod(feed.now(), pass)`, as `positionOf` already is,
needing no snapshot; or the snapshot's pass sent with the `time` call that moves the feed into it.

## FN-49 · The pointer cannot be hidden, and a view is not told it moved over nothing in particular 🔬

Wanted (2026-11-25): while the controls are faded, the window focused and Keep shown off, the pointer hidden with
them, in a window and in full screen; any move shows it, and any loss of focus, the OS's or Rasterware's own. What the
framework offers: `CursorShape` has a shape for every pointer it draws and none for no pointer, and below it
vexelray-os's `Cursor` and `Win32Window`'s `WM_SETCURSOR` map only to system cursors (`X11Window` likewise), so nothing
an application can ask for hides it. Showing it again on focus loss needs the window's focus as a message, which is
FN-41. Nothing was done: there is no way round it short of a native call of Rasterware's own, which would reach around the
stack. What it costs: the pointer sits over a film or a picture shown full screen. What the framework could do: a
`CursorShape.NONE` (a null cursor on Win32 and an empty pixmap cursor on X11), which the window shows only while it
is over the client area, so the title bar and the OS's own frame keep theirs; with the window's focus published
(FN-41), a view hides it from its asked half or a message, and every video player and slideshow on the stack has it.

Planned (2026-11-25): `vexelray-gui/docs/plans/hidden-pointer.md`. Not as a `CursorShape.NONE`: a shape can be
declared and forgotten, so the plan has every hide name how it ends. Pix's case is
`gui.hidePointer(stage, PointerHiding.UNTIL_NUDGED)`, begun again each time the controls fade, which ends on any
pointer input and on focus loss, and is heard as `PointerShown`. The title's second half, a view told the pointer
moved over nothing in particular, is not in that plan.

## FN-50 · No popover: a panel of the application's own, opened from a button and closed by a click away 🔬

Wanted (2026-11-25): the bar's zoom as a button that opens a pad of transforms upward over the picture, laid out as a
remote's keys rather than as a menu's lines; open on a click, open until a click lands anywhere else or Esc, the button
toggling it. What the framework offers: `ContextMenu`, which presents a `Menu` (lines, each an icon and words) and has
exactly this dismissal, and `Select`, whose popup has it too; neither takes nodes of the application's own. So
Rasterware builds it (`Pad`, `View.transform`): the pad is a floating last child of the root, placed by the view in rem
from its button's and the bar's `RESIZE` rects (and placed again whenever either moves); a click away is read from
`gui.clicks()` in a mailbox, as MainFrame reads double clicks (FN-11), with `Select`'s private `within` copied to ask
whether the click landed under the pad or its button; Esc is the window's Esc chord, which closes the pad first. What
it costs: about sixty lines that every application with a palette, a swatch picker or a tool flyout will write again,
with the walk up the read-model's parents among them. What the framework could do: a `Popover` beside `ContextMenu`,
given an anchor node, a side (above, below) and any node for its body, that places itself against the anchor (kept
inside the window, flipped when there is no room), claims Esc at `VISIBLE` while open, closes on a left click outside
the body and the anchor, and says so as a message (`Popover.Closed`) so the view can unmark its button. Ancestry,
not an id set, as `Select` found.

## FN-51 · Dragging another window over Rasterware dragged the picture under it 🔬

*Fixed upstream in tactroller `b12cfe8` (develop, 1.4-SNAPSHOT); Rasterware has it once it is built again against
that jar.* The long-standing "focus bug". With MainFrame lying over a playing video, pressing on MainFrame and
dragging it in a circle also dragged the video inside Rasterware's stage, as if the drag were Rasterware's. No
workaround in Rasterware: the cause is in tactroller's Windows backend, and nothing above it can tell the press
was another window's.

The cause. Raw input hands every click on the desktop to every VexelRay process. `WindowsInputBackend.acceptButton`
already dropped a press that another window was drawn over, when the press happened (tactroller `408cb23`). But the
frame's poll reads the buttons from the whole desktop (`GetAsyncKeyState`), so it kept saying LEFT was held, and
`EdgeLedger` (tactroller-api), finding a button held that it never saw go down, made the press up itself, at the
frame's time and cursor. `InputPublisher` then judged that press by where the cursor was at that frame. The window
being dragged follows the cursor late, so once a frame found the cursor ahead of it, out over Rasterware, Rasterware
took the made-up press. From then on every move went to Rasterware too, because motion follows a press it holds.
The keyboard had the same shape and was fixed the same way (tactroller `a5cfa4f`). The mouse half was fixed at press
time but still came back in through the poll.

The fix: the backend remembers a withheld press per button and leaves that button out of the poll until its release
arrives, or until a poll finds the button up. Tested in tactroller's `PointerTargetGateTest` with two stacked scratch
windows. Seen by the person: not yet. To check, rebuild and reinstall the native Rasterware, then run the repro
again. Linux (`LinuxInputBackend`) polls the global button mask (`XQueryPointer`) into the same ledger. X11's
implicit grab makes this less likely to bite there, but nothing stops it, and it has not been tried.

## FN-52 · A feed can be played into twice, and nothing times out a decoder worker that hangs 🔬

Found 2026-11-29, from a report on Linux: "moving back and forth between adjacent videos, the video freezes, and
sometimes it doesn't come back", and "make sure the decoder process fails fast and recovers smoothly". Two findings,
read from vexelray-codec's `Player`, `Playback`, `Playing`, `RemoteProducer` and vexelray-codec-process's `Channel`, and
driven in Rasterware with ottermate on Windows.

**A second player on a used feed.** The view holds each picture near the one shown, its feed with it, so a video
stepped away from and back to was played by a new `Player` into the feed the last one had played into. `Playing.open`
takes a feed with a frame in it (`feed.newest() >= 0`, and `RemoteProducer` mirrors it as slot 0 at stamp 0) to be a
job's first frame at stamp 0, sets the feed's time to 0 and stamps from there. But that feed still held the last player's
frames, stamped up to where it stopped, and its stale floor from the last seek. Frames stamped ahead of the new time are
never due and their slots never come free, so the new player had at best one slot and its frames were not shown until
the time reached where the last one had stopped; below an old seek's floor they are stale and never shown at all. And
`Playback.close` only tells the worker to close: until it reads that, its hand-overs still reach the feed, since the
handlers do not check `closed`, so for a moment two workers produce into one feed, which its contract forbids. Seen
on Windows: three steps away and back on a 3-second H.264, "has not moved from 0 ms for 2000 ms while playing ... feed
newest -1, running false", and after a 2 s play, a return that stood still for about as long. *What was done:* the view
marks a feed spent when its player closes and plays a picture shown again into a new empty feed
(`View.renewed`, `Player.feed(feeds, w, h)`; the view now takes the window's `Feeds`), closing the old one once no layer
draws it. Then the closing worker's last messages reach a closed feed, and its playback ends it ("said what the feed
refuses ... closed before it was staged"), which is harmless but logged as a warning. *What the framework could do:*
refuse a feed another player has played into (`Player.play` throwing, a compile-time shape being out of reach), or
start a player on one after its newest stamp and above its floor, as a seek does; and have `Playback`'s handlers answer
a closed playback's `TAKE` with no slot and drop its hand-overs.

**No timeout anywhere.** `Channel.call` waits on its answer with no deadline, and so does `Worker.start`'s handshake.
A worker that dies is noticed at once (its pipe closes) and the codec starts another, as FN-47 has it. A worker that
hangs (a deadlock, a decoder spinning, a GPU or sound driver call that never returns, which Linux's audio stack is the
likeliest place for) is never noticed: a playback stands still with no `failure`, its feed's time even running on with
nothing landing, so `Player.position()` moves and a "has not moved" check sees nothing; and a one-off decode
(`Videos.poster`, `Videos.probe`, `Pictures`) holds its job, and every read behind it, for good. *What was done in
Rasterware:* the view counts the ticks a playing player has handed its feed no new frame with none ahead of its time
(`View.watchHung`); at 8 s it plays the picture again from the frame on screen in a new player and feed, which closes
the hung worker (destroyed after `Playback.close`'s 5 s and `Worker.close`'s 2 s); a second hang in the same showing
stops it with "the decoder stopped answering". Seen on Windows with Big Buck Bunny, its worker frozen by attaching a
debugger that never resumes it: noticed 8.2 s after the freeze and playing again from 3167 ms, the frame on screen,
where the feed's time had run on to 11315 ms. Nothing was done for one-off decodes: a job has no way to stop waiting
short of a thread of Rasterware's own around the call. *What the framework could do:* a deadline on every call
(the handshake's short; a one-off's long enough for a large poster), past which the worker is taken as dead,
destroyed, and the call answered as its death is (`WorkerGone`, then `OneOffs`' retry alone); and a playback whose
worker has said nothing for some seconds while it plays treated as dead too, so the restart and crash-loop rule
`Playback.died` already has covers a hang, and every application has it rather than each writing a watchdog.

## FN-53 · A float is cut to its parent's box, so a picture turned on its side was squashed 🔬

Found 2026-11-29, from a report on Linux: some videos, and only at a quarter turn either way, were squashed. A node is
laid out upright and turned only as it is drawn (`Node.rotate`), so a layer turned a quarter keeps the picture's own
box, its width running down the screen. Fitted turned, that box can be larger than the stage its own way round though
it fits turned: a 4:3 video on its side in a 700 × 900 stage has a box 900 wide. `FlexLayout.placeFloat` cuts a
float's width and height to its parent's (`Math.min(w, n.w)`) and its place to inside it, so the box became 700 × 675
and the frames, filling it, were drawn 675 × 700 turned instead of 675 × 900. Which videos depends on the window: those
whose shape turned does not match it. Reproduced on Windows with ottermate in a 700 × 1000 window. *What was done:*
`Ui.place` lays a box past the stage out shrunk to fit, by the same factor both ways (`Fit.over`), and draws it at its
size again with `Node.scale`, which an asked half's `Drawn.scale` multiplies; seen at 700 × 934 a quarter turn and 700 ×
525 a half. What it costs: the layer's laid-out box, and so its hit box and the `picture` landmark's rect, is smaller
than what is drawn while the picture is larger than the stage turned. *What the framework could do:* let a float be
larger than its parent where it says so (a float that overflows, clipped by whatever clips it), or lay a turned node
out by the box it is drawn in, so a quarter turn's box is the turned one.

## FN-54 · On Linux, full screen is reported before the window manager has done it, so the title bar follows the wrong state 🔬

Found 2026-11-29, from a report on Linux: after some toggling, the title bar was hidden while the taskbar showed, then
shown while the taskbar was hidden, until a restart. Found by reading, not reproduced (no Linux run here).
`Window.screen` (vexelray-framework-shell) calls `w.fullscreen(!w.isFullscreen())` and then publishes
`WindowFullScreen(key, w.isFullscreen())` at once. On Windows that is right: `Win32Window.fullscreen` sets its flag
before it returns. On X11 it is not: `X11Window.fullscreen` only sends a `_NET_WM_STATE` request to the root, and its
`fullscreen` flag changes later, when the window manager's `PropertyNotify` is read (`readState`). So the publish
carries the state *before* the change, and each toggle after leaves the view one step behind the window: `View`'s
`full`, and with it `Ui.fullScreen`'s title bar, is the inverse of what the window is. Two quick toggles before the
reply also both read the old flag and both ask for the same change. Esc goes wrong with it: while the window is in fact
full screen and the view thinks not, Esc closes Rasterware instead of leaving full screen. Nothing was done in
Rasterware: a view can learn the window's state only from `WindowFullScreen`, so there is nothing to correct it from.
*What the framework could do:* say `WindowFullScreen` when the window's state changes, not when the command is sent:
on X11 from `readState`, on Windows as now, and also when the OS or the window manager changes it by itself (FN-14's
gap, which is the same message missing). The toggle should flip what was last asked for, not a flag still waiting on
its reply.

## FN-55 · A click leaves a button focused, and the focused button then takes Space from the application 🔬

Found 2026-12-01. Space is Rasterware's play and pause: a keymap action, `view.play`, claimed at `ClaimScope.GLOBAL`
as every keymap action is. Click any button with the mouse (the bar's ▶, its zoom buttons) and Space stops pausing
the video: it presses that button again instead. The cause, read from the code: every left press focuses the nearest
focusable node (`InputDispatcher`, the press path, `setFocus(ancestorFocusable(hit), FocusCause.POINTER)`); `Button`,
`IconButton`, `Check` and `Select` are focusable and claim Space (and Enter) at `ClaimScope.FOCUSED`; and
`resolveClaim` lets the most specific scope win, so the button's FOCUSED Space outranks the application's GLOBAL one.
Each part is right alone. Together, a pointer gesture silently changes what a key means, and the person cannot see why.

What else was weighed, and why not. Reversing the precedence for one action (an application claim that outranks
FOCUSED) would also take Space from a focused text field, and a field must keep every typed character; typed text
goes by `charTyped`, not by claims, but a field's own key handling of Space would still lose. Turning off "Space
presses the focused button" would break keyboard use: someone who Tabbed to a button expects Space to press it.
`gui.focusable(button, false)` from the application would take its buttons off Tab as well. So nothing was done in
Rasterware, and Space still loses to a clicked button.

What the framework could do: let a focusable node decline focus from the pointer, and have the buttons decline it by
default, as macOS buttons and its browsers do. A press on such a node (Button, IconButton, Check, Select's closed
face; never a field) leaves focus where it was, while Tab and `Gui.focus` still reach it and Space and Enter still
press it once it is focused from the keyboard. In the dispatcher that is one test where the press focuses, against a
per-node flag beside `focusable` (say `gui.focusable(node, true).pointerFocus(node, false)`, or a `FocusCause` set the
node accepts). Every application with a window-wide unmodified key (Space to play, a letter to tag) hits this the
first time its person clicks a button; a test would click a button and then press a GLOBAL-claimed Space and check it
ran. The `focus-ring.md` plan already tells POINTER focus from KEYBOARD focus, so the distinction exists.

## FN-56 · On Windows, presenting is always through DXGI, so a CPU Vulkan driver such as lavapipe cannot be used 🔬

*Addressed upstream, 2026-12-02* (vexelray's `vexelray-os-windows`): `-Dvexelray.dxgi=false` turns DXGI off for a run,
and Windows then presents through a Vulkan swapchain, as Linux does. A resize then draws nothing until it ends:
`Win32Window` pulls no frame from its size-move loop once the loop is a resize or has changed the size, and the host
loop's first frame after it rebuilds the swapchain once, at the final size (`ResizeHoldTest`). Rasterware runs on
lavapipe with `-Dapp.jvmArgs=-Dvexelray.dxgi=false` and the environment below.

**`C:\msys64\ucrt64\bin` goes first on `PATH`, not last.** With it last, an automation `shot`, then a `resize`, then
another `shot` killed the process every time, with nothing in the log and no crash file: Windows' event log said heap
corruption in `ntdll` (`0xc0000374`, and once `0xc0000005`). It was not the stack. Git for Windows puts its own
`mingw64\bin` on `PATH`, with an older `libwinpthread-1.dll`, `libstdc++-6.dll` and `libgcc_s_seh-1.dll`, and with
`ucrt64\bin` after it lavapipe loaded Git's `libwinpthread` instead of the one it was built with. The same mix is why
the Khronos validation layer (`mingw-w64-ucrt-x86_64-vulkan-validation-layers`) at first would not load at all. With
`ucrt64\bin` first, the same script passed every time (four runs, seven rebuilds of the capture pipeline at a new size),
and under the validation layer it reported no error and no warning. The cost: `ucrt64\bin` also holds MSYS2's
`vulkan-1.dll`, so the run uses MSYS2's Vulkan loader, not the system's.

Found 2026-12-01, while trying to run Rasterware the way the Linux VM does, on Mesa's lavapipe (llvmpipe), to try it
on a CPU renderer. lavapipe for Windows comes with MSYS2 (`pacman -S mingw-w64-ucrt-x86_64-mesa`, which puts
`share/vulkan/icd.d/lvp_icd.x86_64.json` and `bin/vulkan_lvp.dll` under `C:\msys64\ucrt64`). With
`VK_DRIVER_FILES` naming that manifest and `C:\msys64\ucrt64\bin` on `PATH` (so `vulkan_lvp.dll` can load its LLVM
libraries; first, as above), the loader loads it, and device selection picks `llvmpipe (LLVM 22.1.8, 256 bits)`. Then
the run stops before the window has a device:

    Device extension VK_KHR_external_memory_win32 not supported by selected physical device or enabled layers.
    IllegalStateException: VexelRay on Windows presents through dxgi, and llvmpipe (LLVM 22.1.8, 256 bits) cannot:
      vkCreateDevice failed: VkResult -7

`WindowsPlatform.presenter()` returns `"dxgi"` with no way to change it, and `GuiApp` asks for the presenter's device
extensions when it makes the device. Its comment says there is deliberately no fallback: a device that cannot
present through DXGI does not start. DXGI needs the device to share its images with Windows by handle, and lavapipe
cannot. On Linux the platform names no presenter, so a Vulkan swapchain is used and lavapipe works. dzn on WARP, the
other CPU path on Windows, gets past device creation but fails on its first frame (vexelray-gui's
`docs/guides/no-native-vulkan.md`), so Windows has no CPU path that works. Nothing was done in Rasterware: the
presenter is chosen inside the stack, before anything of the application runs.

What it costs: the software-renderer runs the stack already does on Linux (vexelray-dist's VM tests, the llvmpipe
timings in vexelray's TODO) cannot be repeated on the Windows machine where the work is done, and a Windows machine
with no GPU Vulkan has no way in. What the framework could do: let a run ask for the Vulkan swapchain on Windows (a
property such as `-Dvexelray.present=swapchain`, read once at startup), or fall back to the swapchain when the device
cannot do what the presenter needs, and say which in the log line that now says `presenting through dxgi`. lavapipe
supports `VK_KHR_win32_surface`, so with either change the setup above should run as it is; this has not been tried.

## FN-57 · Under simplified graphics, a title-bar menu could open blank and stay blank until the pointer moved 🔬

*Fixed upstream 2026-12-04 in vexelray-gui `6ee976a0` (frame loop) and `4e5555ae` (Presence).* On the Linux VM (llvmpipe), opening a title-bar
menu often showed the title lit as open and no menu under it, or the menu without its text and shortcuts, until a
hover drew another frame. Edit was the worst: 9 openings in 30 by an automated probe. The probe never once caught it
while taking a screenshot, because `shot` presents a fresh frame, and that frame was correct.

The VM had `simplifiedGraphics=true` in `~/.vexelray/settings.properties`, the suite-wide store the slow-frames offer
writes to (`SuiteGraphics`). So every VexelRay application there runs with motion reduced, and nothing animates: not
the menus, not the About window. Rasterware's own `~/.pix/settings.properties` does not mention it. A machine that
"has no animations" should be checked there first. Windows did not reproduce the bug because that machine does not
have the setting.

Two faults in the stack, each enough to blank the menu:

1. **`Presence` ignored reduced motion.** `Fades` and `Transitions` read `KronoGui.paced`, which is zero while motion
   is off, but `Presence` (which the shell's `WindowMotion` puts on the whole tree at 140 ms) did not. A menu shown
   with `VISIBLE=true` was entered at presence 0 on a ramp that `KronoGui.ramp` shortens to one frame. A frame drawn
   in the same pass as the edits that opened the menu was drawn with it at 0, which `TreeRenderer.walk` skips.
   Fixed: `Presence.pacedFor` treats every enrolment as `Dur.ZERO` while motion is off, so a node shown is fully
   present at once and a node hidden goes at once (test: `ReducedMotionTest.anEnrolledNodeArrivesAndGoesAtOnce`).
2. **The pass where presence arrives at 1 owed no frame.** `Displacement.present` said only whether anything was
   still arriving or leaving, and `Gui.update` drew only on that. The walk that wrote the final value found nothing
   still moving, so it asked for no draw, and the last frame on screen was the one at 0. Fixed: `present` also says
   whether it changed any node's presence or rise, `Gui.update` makes that owe a draw, and the flight recorder counts
   it as `presence settled`. This one is not specific to reduced motion. With real motion, the same pass dropped the
   last step of every arrival (for example 0.95 to 1); that has not been measured.

Which openings broke depended on timing. A draw held for the frame-rate ceiling for one pass ran after the presence
walk had reached 1 and showed the menu. A draw that ran in the same pass as the drain did not. A slow drain (40 to
60 ms on llvmpipe for Edit, which rebuilds its rows on every opening) made the second case common.

How it was found, for next time. Grab the window as the X server holds it (`XGetImage`), compare that with a `shot`,
then read `frames since <mark>`, `why <frame>` and `rows --frame <n>` for the frames between them. A stale frame is
one where the pass that applied the edits also drew (882 vertices, the page alone), and the next pass shows
`draw skipped`. The scripts were `probe.py` and `xgrab.py` in a session scratchpad, and are not kept.

Measured, with the suite setting in force: 9/30 stale before either fix, 0/30 with the frame-loop fix alone (32
`presence settled` draws), and 0/30 with both (2). Not measured: real motion (`reducedMotion=false`), and the
flicker during video playback reported alongside this bug.
