# TODO

Work on **Rasterware** that is known about and not done. Distinct from
[framework-notes.md](framework-notes.md), which is about the framework rather than about this application —
if the fix belongs upstream, it goes there instead.

Keep an entry short enough that it does not need editing, and delete it when it is done rather than ticking it.

The v0.2 port starts from the template, and Pix 0.1's features come back one slice at a time. 0.1's README
(`develop`) says what each did; this list is what is still to bring back, roughly in order.

## Next

- [ ] **Settings, the rest** ([settings.md](settings.md), *Order of work*): Keep shown, Shuffle, the volume and mute
      remembered; then the scaling filters and the backdrop, each with its feature (below).
- [ ] **Look closely, the rest.** The wheel zoom, the drag, 0, R / Shift+R (a quarter turn) and H / V (mirror) are in
      (`Lens`, `Turn`). Still to come: the quarter turn eased rather than at once, Ctrl+drag to turn and Shift+wheel for
      a fine turn (FN-6), never a touch gesture, which need a `Drawn.turn`; a drawing mirrored (FN-45); a picture turned
      while zoomed keeps its offset unturned; and 0.1's feel: a drag past the limit against a
      rubber band that springs back, and a fling that glides. Each is a term in `Lens`'s closed form or a spring solved
      for its moment. `Drawn.turn` also brings back the throw's lean, 7° a whole width out (`Toss`).
- [ ] **The bar, the rest**: the tools and their ⋯ fold come with the tools ([layout.md](layout.md), *Where it stands*);
      Keep shown and Shuffle remembered between runs come with Rasterware's settings.
- [ ] **Sharp at rest, and the scaling setting**: the eight filters moving and at rest, kept in settings.
- [ ] **The backdrop** behind a transparent picture (Auto, Dark, Light, Checker, ...).
- [ ] **Pictures that play, the rest.** Space, the seek track, `,` and `.` (Shift: a second), a video's ← and →, and a
      video's sound with Mute, the volume, ↑ ↓ and M are in. Still to come: held while the window is not focused
      (`Player.hold`), which waits on the framework telling the view (FN-41); the volume and mute kept between runs (with
      Rasterware's settings); the seek preview under the pointer (`Motion.glimpses`); a file that asks to play only so many times
      (`Plays.loops`) stopping after them, its end heard as a `Timer` message. A held arrow on a large video goes on from
      a guess of where it was sent (FN-39).
- [ ] **The pointer hidden with the controls**, while the window is focused and Keep shown is off, in a window and full
      screen; shown again by any move and any loss of focus. Waits on a hidden cursor and the window's focus as a
      message (FN-49, FN-41).

## Convert, the queue (docs/convert-queue.md; slice 1, the queue in the run, is in)

- [ ] **The queue remembered** across a crash or quit, restored paused. Slice 2.
- [ ] **The memory guard**: a conversion likely to run out of the heap warned about when queued, a warning the person
      can ignore. Then Trace's save, a large new SDG and opening a picture. Slices 3 and 5.
- [ ] **A video's bar that moves, and Pause inside one**: waits on `@Daemon` (vexelray-framework docs/components.md §14).

## Trace, the rest (docs/trace.md)

- [ ] **Trace at the picture's own size.** Both the preview and Save trace at 512 px, so a picture larger than that
      loses detail in its drawing (an 883 px screenshot's thin curves step). Save could trace at the picture's size up to
      1024 px, about 15 to 20 s at full quality: then it wants a progress and a Cancel of its own.
- [ ] **The trace shown over the picture drawn by hand** (FN-25): the compare repeats the picture's transform in
      `View.draw`; a `Drawn.follow` would replace it.

## New SDG, the rest (docs/sdg-editor.md)

- [ ] **The brush, the rest**: keys for it (X to swap Paint and Erase, [ and ] for its size), and a way to take the
      picture traced over away. Where the brush will land is shown by nothing: an outline under the pointer would be
      the one thing that moves on hover, which CLAUDE.md forbids, so it wants a decision first.
- [ ] **Snapping, the rest**: it is a colour-aware brush. A picture whose regions are textured rather than flat
      wants edges found by gradient, or the snap tolerance measured from the region's spread rather than fixed.
      Not seen live yet, since a picture only gets under the field through the OS's dialog.
- [ ] **Heightmap** (slice 4): the 3D viewport after the designer's `Viewport`, the plane at zero and its crossing
      outlined, raise, lower, smooth and flatten, and the height span saved as the stencil's `range`. First find out
      whether `SdfComposer` marches a field sampled from a texture.
- [ ] **Switching mode** in the editor, warning before a switch that loses something; and undo.
- [ ] **The New SDG window, the rest**: Esc and Enter for Cancel and Create; the save dialog starting in the folder open.

## Waiting on the stack

- [ ] **Two videos converted one after the other, seen live** (FN-46). The AV1 poster that corrupted the heap now
      decodes in the decoder worker (FN-47), so it costs a worker, not Rasterware; the corruption itself was not
      reproduced and is not known to be fixed. Slice 1 of the queue has still not been seen making two in a row.
- [ ] **A crash still reaches Rasterware from**: a sound file's `Track` (`Sounds.cue`), which still decodes in its
      process, and a decoder that hangs rather than crashes, which nothing times out (vexelray-codec's
      `docs/decoder-worker.md`, FN-52). A playback that hangs is caught by the view (`View.watchHung`) and played
      again once; a one-off decode that hangs (a poster, a probe) still holds its job, and every read behind it, for good.
- [ ] **Turning a video or animation squashed it, on Linux, "sometimes, maybe format-specific"** (reported
      2026-11-29). Not reproduced on Windows: Big Buck Bunny (16:9) and a 4:3 H.264 turned to 490×868 and 651×868 on
      an 868 px stage, both right. Wanted from the person: a file it happens with, a screenshot, and `pix.log`. To read
      first: a video with a rotation tag (a phone's), whose poster and frames may come turned differently, and Linux's
      copied hand-over (`HAND_OVER_COPY`), which Windows does not take.

- [ ] **Sound files, the rest.** They are listed and play, with Space, the arrows, the volume and the seek track.
      Waiting on the stack: the seek track on Linux, whose ffmpeg-wrapper natives predate the length (vexelray-codec's
      TODO, *A track's length on Linux*); a cover in the stage and the filmstrip, which wants tags in `Track`. Not
      waiting: a sound's filmstrip cell is empty where an icon would say what it is; the time in words; and a sound gone
      to its end stays there until Space.

- [ ] **Recording from the camera** (`vexelray-codec-record`, still in `pix-gui`'s pom from 0.1's).
- [ ] **Corners** in the Trace panel, fit sharp or as traced: the tracer has no corner fitting (FN-22). A prototype,
  `CornerTrace`, works for shapes and logos but not yet for small text, and nothing in the app uses it (FN-22 has the
  numbers).
- [ ] **JPEG, WebP, GIF and SVG** in the Convert panel, with the board's knobs: the stack has no encoder for them (FN-26).
- [ ] **Video, the rest** (docs/convert.md, *Video*): the Background picker seen live with a colour chosen (blocked by a
      stack out of step with itself); video sources to `.webm`, which want a clock-free frame reader in codec-video and
      a job that can say how far it is and be cancelled; `MotionVideoTest` crashing surefire's JVM (0xC0000374) while
      the same encoder never does standalone.
- [ ] **Layers, the rest**: the 3D peel (FN-28), the distance-field view (FN-29), a layer's opacity, and roles inside
      a group (only top-level solid layers take one).

## After v0.2

Decided 2026-11-15: out of scope for v0.2, wanted after it.

- [ ] **Hardware video decoding**, on Windows, Linux and macOS alike, or on none. Today FFmpeg decodes on the CPU and
      the frame's planes reach the GPU through the device feed (vexelray-gui's `docs/plans/device-feed.md`, step 3
      and open question 5). A hardware decoder changes who writes the feed's slot, not the feed, so `VideoView` and
      Rasterware should not learn which one ran. Each platform has its own API to weigh: D3D11VA or Vulkan Video on
      Windows, VA-API or Vulkan Video on Linux (NVDEC on NVIDIA), VideoToolbox on macOS, where MoltenVK has no Vulkan
      Video. **It falls back to the CPU decoder whenever the GPU path fails**: no decoder for the codec or profile, a
      failed open, or an error mid-stream. The video plays on from the frame it was at, the person sees no error, and
      the log says why once. The fallback needs a test on every platform, with the hardware path made to fail.
- [ ] **The physics simulations on the device feed** (device-feed.md steps 4d, 5 and 6): not Rasterware's, but on the
      same plan and deferred with hardware decoding.

## Later

- [ ] **A drawing holds its poster too.** `ReadPicture` answers a `.sdg` with the drawing and, as its feed, the CPU poster
  (up to 1024 px, with its mips), which is only drawn in the filmstrip's thumbnail. The feed could be the thumbnail's
  alone, once `View` stops reading "no feed" as "not a picture".
- [ ] Packaging, as 0.1 had it: `installer.json` (carried over, still at 0.1.2) with its `appId` checked against the
      build's, the file associations, the Linux build. The Windows native builds already stage FFmpeg and the
      recording encoder beside the executable, and zip each for the installer.
- [ ] **A held picture can go stale.** The viewer holds pictures by path, so a file changed on disk since it was read
      shows as it was until it is let go. Rasterware's own writes over a file (Save roles) read it again (`readAgain`);
      a change made by another program does not. 0.1 kept by the file's `Stamp`; the read could answer with one, and a step
      compare it. Open can reopen the file shown now, and shows it as it was.
- [ ] Vexplore's hand-off (`pix <file>`), and one Rasterware per picture rather than one per hand-off.
