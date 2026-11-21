# Convert: a queue that outlives the panel, the picture and the run

A proposal, 2026-11-20, made before `Messages.java` changes, as CLAUDE.md asks. Slice 1 is built (*As built*, at the
end); slices 2 to 5 are not.
[convert.md](convert.md) is what Convert is today: one conversion at a time, from the panel the format badge opens,
and the panel closes on Save.

What is asked:

1. **Queue several conversions and go on browsing.** The Convert panel shows the queue, and stays open until the
   person closes it.
2. **It remembers** what it is working on, can be **paused**, has **progress bars**, and says when one **fails**.
3. **It survives a crash.** Rasterware opened again remembers what was queued, and offers to **retry** the failed
   ones and **resume** the waiting ones.
4. **It keeps the person from starting what would run out of memory**, using the diagnostics the Inspector gained
   this week.

## What the stack offers, as of today

Read before designing, because two of the four asks lean on something the stack does not have yet.

| Wanted | What there is | Where |
| --- | --- | --- |
| A bar per conversion | `Progress`: determinate or not, and a state of its own, `RUNNING` (a glint now and then), `PAUSED` (amber), `FAILED` (red). It publishes nothing; the work says how far it has got, as a message. | vexelray-gui-widget, `Progress.java` |
| A conversion that says how far it has got | **Nothing yet.** A `@Job` answers once, at the end, and cannot be cancelled. The answer is ruled: a `@Daemon`, a thread of its own with a mailbox that sends as it goes and is stopped by a message (`superseded.now()`). **Ruled 2026-11-12, not built.** | vexelray-framework, docs/components.md §14 |
| Pause | Between conversions: the viewer simply does not send the next one. Inside one: the daemon's stop, above. | |
| A file that outlives the run | `AppHome` (`~/.<app>/`, a folder per application) and `Settings` (a properties file written whole). Nothing that writes one file in order: jobs run in no order at all, so two writes of the same file can land either way round. | vexelray-gui-core, `AppHome`, `Settings` |
| The run's memory, CPU, FPS | **The Inspector reads them from outside**, by the run's pid, through OS modules of its own (`vexelray-inspector-windows`, `-linux`): CPU time, resident set, the machine's RAM free. Rasterware cannot see any of it. The link's `Snap` carries none of it, and nothing in the stack offers the run its own figures (Inspector FN-25: `ProcessCpu` in `vexelray-os-api` has not landed). The frame counters (`LoopCounters`, vexelray-gui docs/plans/meter.md) are on the automation registry, for a driver, not for the application. | vexelray-inspector, commit 5164317; its docs/framework-notes.md FN-25 |
| What Rasterware can read of itself | The JVM's heap: `Runtime.maxMemory()`, `totalMemory()`, `freeMemory()`, which is what `BugReport` and atchung's `Probe` already print. Not reflection, so fine for the native image. | JDK |

So: **the queue, pause between conversions, errors, retry and the crash memory can all be built now.** A bar that
moves *during* a long conversion (a video) and a pause *inside* one wait for `@Daemon`. The memory guard can be built
now on the heap, which is the memory a conversion actually runs out of (`OutOfMemoryError` is a heap error), and
widened to the machine's RAM and the GPU's budget when the stack offers the run its own figures. The Inspector's
readings are the right numbers but in the wrong process; the fix belongs upstream (FN below), not in a fourth copy of
`GetProcessTimes`.

## What the person sees

```
┌ Convert ───────────────────────────── × ┐
│ dusk.svg                                 │
│ [ PNG ] [ SDG ] [ SVG · now ]            │
│ Its paths and colours, exactly.          │
│                          [ Add to queue ]│
│ ──────────────────────────────────────── │
│ Queue · 2 of 5 done        [ ❚❚ Pause ]  │
│ ✓ sunset.gif → Video                Show │
│ ✓ dusk.svg → SDG                    Show │
│ ▸ ball.gif → Video   ▓▓▓▓▓▓░░░░░         │
│ · shot.png → PNG     waiting          ✕  │
│ ! huge.tif → PNG     Could not save… ⟳ ✕ │
│                     [ Retry failed ] [ Clear done ] │
└──────────────────────────────────────────┘
```

- **The panel stays open while the person browses.** ← → (and the filmstrip, and a click) change the picture; the
  top half follows the picture shown, the queue below stays. It closes only on ×, Esc, the badge, or C. Opening Trace
  still closes it (T), as now, and the queue goes on working with the panel closed.
- **The top half is today's panel**, with **Add to queue** where Save was. A picture already queued for that format
  says so (*Queued*) rather than queueing it twice. SDG from a raster still opens Trace: a trace needs its settings.
- **The queue** is a list under it: the newest at the bottom, about six rows shown and the rest scrolled. Each row is
  the picture's name, the format, and one of:
  - *waiting*, with ✕ to take it out;
  - **under way**, a `Progress` in `RUNNING`;
  - **done**, ✓ and *Show*, which opens the new file as the badge's Save does today;
  - **failed**, `Progress` in `FAILED`, the reason in the row (*Could not save huge.png: …*, from `ConvertPicture` as
    now), ⟳ to retry and ✕ to take it out;
  - **held for memory**, `Progress` in `PAUSED`, *Needs about 2.1 GB; 900 MB free* (below).
- **The header** says *n of m done* and holds **Pause** / **Resume**. Paused, the row under way finishes (see
  *Progress and pause, honestly*) and no further one starts; the bar of the next waits in `PAUSED`.
- **Retry failed** and **Clear done** under the list, shown only when there is something for them to do. Done rows
  are not cleared on their own: the person may want *Show*.
- **The badge says the queue is busy** while the panel is closed: `PNG ⇄ · 3` (three not done), in `Role.DANGER` while
  any has failed. Nothing about it moves or appears on hover.
- **A conversion finished does not take the person to its file.** Today Save shows the new file; with a queue that
  would pull the person away from what they are browsing every few seconds. The folder is listed again, so the file
  is there, and the row's *Show* goes to it. (A decision for you: see *Open questions*.)

### After a crash, or any quit with work left

On start, a queue that was not finished is read back, and **the queue starts paused**, the panel opened on it:

> *Left from last time: 3 waiting, 1 failed, 1 stopped when Rasterware closed.* **[ Resume ]** **[ Retry failed ]** **[ Clear ]**

- **Paused, never resumed by itself.** If the last run died *because of* a conversion, resuming on its own would kill
  this one too, and the person could never get past it.
- **The one under way when Rasterware stopped** comes back as *stopped when Rasterware closed*, a failed row with ⟳,
  not a waiting one, for the same reason. Its half-written part file is deleted on start (below).
- A source that has moved or gone since says so in its row when it is tried, as any failure does.

## The memory guard

A conversion holds the decoded picture and what it is turned into; `ConvertPicture` already catches
`OutOfMemoryError` and says it in the reply, but by then the GUI and the other lanes have also been starved, and a
native image may not survive it. So it is stopped before it starts, twice:

1. **When it is queued: can it ever fit?** At start a job reads `Runtime.maxMemory()` (the native image's `-Xmx`, or
   its default share of the machine) into the viewer's state. Each conversion's need is estimated from what the view
   already knows of the picture (`Pictured`'s width and height, `Plays`' frames) by a pure `-core` function, per
   format: about *w × h × 4 bytes × k*, with *k* per path (a PNG re-encode holds the RGBA and the encoder's buffer; a
   video holds one frame canvas and the encoder's own; an SVG to SDG is fixed at 1024 texels across). A need over
   60 % of the heap's maximum is **a warning the person can ignore** (decided 2026-11-20): the row says *May run out
   of memory: needs about 2.1 GB, Rasterware can use 1.6 GB* in the caution colour, and the conversion is queued all
   the same. The constants are **measured by a test**, the heap before and after each path on pictures of three
   sizes, not guessed.
2. **When it starts: does it fit now?** `ConvertPicture` compares the need (carried in `WriteCopy`) with the heap's
   headroom at that moment (`maxMemory − (totalMemory − freeMemory)`), before it decodes a pixel. Short, it answers
   at once with *held for memory* and nothing written; the viewer marks the row held and **pauses the queue** on it,
   since what holds the memory (the pictures being browsed, a trace) is the person's to let go. Resume tries again.
3. **What it already does stays the last line**: an `OutOfMemoryError` caught is a failed row, and the queue pauses
   itself after one, rather than starting the next into the same shortage.

One conversion at a time, as now (`State.saving`), shared with Trace's save and a drawing's roles: the queue never
runs two at once, which bounds it by itself.

**Where else the guard belongs**, in this order, each its own slice later and listed in the TODO: Trace's Save (the
TODO's *Trace at the picture's own size* wants 1024 px, the heaviest thing Rasterware does); a new SDG at a large
size; and opening a picture whose decoded size would not fit, which today fails in `ReadPicture` with a reason.

**What the Inspector's figures would add, when the run can read its own** (the FN below): the machine's RAM free,
which stops a conversion that fits the heap but would push the machine into swapping; the resident set, which counts
the native buffers (imagelib's, the encoder's) that the heap does not; and the GPU's budget (`VK_EXT_memory_budget`),
which matters for showing large pictures, not for converting them. CPU and frame rate are not for this guard: a
conversion runs on the offload lane and does not take frames from the window. When `@Daemon` lands and conversions
move to their own lane, frame time is how to check that they still do not.

## Progress and pause, honestly

| | Now, with `@Job` | When `@Daemon` lands |
| --- | --- | --- |
| A PNG, an SVG to SDG | Under a second: the bar goes from waiting to done, `RUNNING` in between with no fraction (`indeterminate()`). | The same: nothing to report. |
| A video | Indeterminate for as long as it takes, seconds for a GIF, the glint showing nothing has hung. | Determinate: a frame encoded is a message, `ConvertProgress(id, frame, frames)`. |
| The queue | *n of m done*, exact. | The same. |
| Pause | Between conversions: the one under way finishes. | Also inside one: Pause is the daemon's stop. A half-written video cannot be continued (the encoder starts a file from its header), so it is discarded and the row goes back to *waiting*. |

That is, the bars are real from the first slice but only a video's moves smoothly, and only once the framework can
say how far a job has got. `ConvertPicture` becoming a `@Daemon` (`Converter`) is then a change to one class and one
topic, not to the queue.

## Remembered: the journal

The queue is a field of the viewer's state, and so is everything it knows; a copy goes to disk on every change.

- **Where**: `AppHome`'s folder, `convert-queue/`. Not `Settings`: that is one properties file shared with the rest
  of Rasterware's settings and written whole, and this changes every few seconds.
- **What**: a text file, one line per row: id, stage, format, background, need, why, path (escaped). Read by a
  parser written here, no reflection, no serializer.
- **In no order, safely.** Jobs run in no order, so two writes could land the older last. Each write is a new file,
  `queue-<seq>.txt`, written as a part and moved into place, `seq` counted by the viewer; a write deletes the files
  numbered below its own. On start the highest that parses wins. A stray older file is harmless, and deleted by the
  next write.
- **Part files are named by the row's id**, `<name>.rw<id>.part` beside the picture, so the start can delete exactly
  the one an interrupted row left, and nothing the person made.

## Messages (proposed)

| Topic | Kind | From → to | Record |
| --- | --- | --- | --- |
| `CONVERT_TOPIC` | edge | view → viewer | `Convert(Path path, Format to, int background, int width, int height, int frames)`: now *queue it*. |
| `QUEUE_ACT_TOPIC` | edge | view → viewer | `QueueAct(Act act, long id)`, `Act` = `PAUSE`, `RESUME`, `RETRY`, `REMOVE`, `RETRY_FAILED`, `CLEAR_DONE`, `CLEAR`, `SHOW`. Each `Act` is a method that steps the queue, not a `switch`. |
| `QUEUE_TOPIC` | state | viewer → view | `Queue(List<Item> items, boolean paused, String restored)`; `Item(long id, Path path, Format to, int background, long need, Stage stage, String why)`; `Stage` = `WAITING`, `RUNNING`, `DONE`, `FAILED`, `HELD`, `INTERRUPTED`. |
| `WRITE_COPY_TOPIC` | edge | viewer → `ConvertPicture` | `WriteCopy` gains `long id` and `long need`. |
| `CONVERTED_TOPIC` (new) | edge | `ConvertPicture` → viewer | `Converted(long id, Optional<Path> file, String why, boolean held)`. Split from `Written` again, since a conversion no longer shows its file and a trace's save still does. |
| `LIMITS_TOPIC` | edge | `ReadLimits` job → viewer, at start | `Limits(long heapMax)`; later `machineTotal` and a GPU budget. |
| `WRITE_QUEUE_TOPIC` | edge | viewer → `WriteQueue` job | `WriteQueue(long seq, List<Item> items)` |
| `READ_QUEUE_TOPIC`, `QUEUE_READ_TOPIC` | edge | viewer ⇄ `ReadQueue` job, at start | `ReadQueue()`; `QueueRead(List<Item> items, String why)`. The job also deletes the parts of rows that were `RUNNING`. |

**Viewer**: `State` gains `ConvertQueue queue` (the rows, paused or not, the next id and seq, the heap's maximum).
Steps: `convert` (queue, or refuse with why), `act`, `converted`, `limits`, `queueRead`. Every step that changes the
queue ends by sending `WriteQueue`, and calls one `next(state, out)`, which starts the first waiting row when nothing
is being saved and the queue is not paused. `written` and `drawingWritten` call `next` too, so a trace's save and the
queue take turns. The steps never touch the disk.

**Jobs, added to `Core`'s list**: `ReadLimits`, `ReadQueue`, `WriteQueue`. `ConvertPicture` gains the headroom check
and the part's name.

**View and `ConvertPanel`**: the queue rows (`Progress`, labels, ✕ ⟳ *Show* as `Button`s heard as `QueueAct`), the
header, the badge's count; the panel no longer closes on Save. **`Landmarks`**: `convert.queue`, `convert.pause`,
`convert.retry-failed`, `convert.clear-done`, and per row `convert.row.<n>` with its buttons, so `ottermate` can reach
them.

**`Recipes.java`, lanes, `Doc`**: no change. No new lane until `@Daemon`.

## Framework notes to write when it is built

- **FN · The run cannot read its own memory, CPU or GPU budget.** The Inspector reads them from outside by pid
  (its FN-25); Rasterware wants the same numbers from inside, to refuse work that will not fit. One `Meters` service
  in the stack, read by the run and carried on the link's `Snap`, would serve both, and add the heap and the GPU's
  budget that only the run can see.
- **FN · No ordered writer for a file that outlives the run.** Jobs are in no order, so a journal is a numbered file
  per write. `@Daemon` would answer it (one thread, in order); until then every application with a durable queue
  writes this scheme again.
- **FN · A job cannot say how far it has got**, if `@Daemon` has not landed by then: the queue's video rows are
  indeterminate.

## Slices

Each one model to screen, with its test and its `ottermate` check, as CLAUDE.md asks.

1. **The queue, in the run.** Add to queue, the panel kept open while browsing, rows with their stage and bar,
   Pause and Resume between conversions, failures with why, Retry, Remove, Retry failed, Clear done, Show, the badge's
   count. `Converted` split from `Written`. *Seen*: three pictures queued while stepping with →; one made to fail (a
   source deleted under it); Pause; Retry.
2. **The journal.** Written on each change, read at start, the queue restored paused, the interrupted row's part
   deleted. *Seen*: a queue of five started, the process killed mid-video (`taskkill /F`, so nothing is saved on the
   way out), started again, the banner, Resume.
3. **The memory guard for conversions.** `Limits` at start, the need per format with its constants measured,
   refused when queued, held when started, the queue paused after a held row or an `OutOfMemoryError`. *Seen*: a run
   with a small heap (`-Xmx256m`), a large picture refused, a mid-sized one held while large pictures are browsed, then
   converted after the person moves on.
4. **When `@Daemon` lands**: `ConvertPicture` becomes `Converter`, a video's bar moves, Pause stops inside one.
5. **When the stack offers the run its meters**: the machine's RAM and the GPU's budget in the guard; the guard on
   Trace's save, a large new SDG, and opening a picture.

## Decided (2026-11-20)

1. **A conversion done does not show its file.** The done rows stay listed until *Clear done*, and a row's *Show*
   opens its file to look at.
2. **After a crash the queue starts paused**, with the banner, and the row under way at the crash is not retried by
   itself.
3. **Trace's Save stays out of the queue.** It is fast enough; the queue is for larger files. It takes turns with the
   queue, and goes before the queue's next conversion.
4. **The 60 % line is tried as proposed, but as a warning that can be ignored**, not a refusal (*The memory guard*,
   above). Whether a conversion that does not fit *now* is held, or only warned about too, is slice 3's to propose.

## As built: slice 1, the queue in the run (2026-11-20)

Built as proposed, with these departures:

- **`QueueAct` carries an `Act`, each a method on the queue** (`Act.on(queue, id)`) and `shows()` for *Show*, so the
  viewer's step has no `switch`. The queue is a record with the conversions, `paused`, and the last id given.
- **A trace's save or a drawing's roles waits for the conversion under way** (`State.waiting`) and goes before the
  queue's next one. Before, the viewer dropped a Save pressed while another file was being written, which a queue
  running for minutes would have turned into a panel stuck on *Saving…*.
- **Pause is always there while the queue shows**, even with nothing waiting, so a batch can be gathered before any
  of it starts. A row waiting while paused draws its bar in `PAUSED`.
- **The rows are a pool of six**, the template's way (`LayersPanel`). They are shown from the first conversion not
  done, so the one under way is always among them, with *n above · n more below* for the rest. Done rows show the file
  written (`cube.gif → cube.webm · done`) and *Show*. Failed rows show why, in red, with *Retry* and *Remove*.
- **The panel is the stage's last child**, over Previous's column. The queue makes it tall enough to reach the
  chevron, which drew over it and took presses on its left edge. ← still steps back while it covers Previous.
- **Add to queue says what it will write**, `Add cube.webm to queue`, and *Queued*, disabled, while that conversion
  is open. On a file that is not a picture, the top half says *Nothing here to convert.* and the queue stays.
- **The badge counts the conversions not done** (`SVG · 3`) and turns red while one has failed.
- **The view's Save no longer holds `saving`** for a conversion: the queue says what is under way.

Seen with `ottermate` with every default untouched. `anim.gif` → Video failed with why: the 4×3 test GIF is too small
for AV1, a real failure. `cube.gif` and `sphere.gif` → Video and two SVGs → PNG were queued while stepping with →,
End and ←. They ran one at a time with the bar sweeping and finished `4 of 5 done` with the person left where they
were. *Show* opened `cube.webm`; *Retry failed* failed again; *Remove* and *Clear done* emptied the queue. Pause before
two SVG conversions held them, Resume ran them, and the panel stayed open through Esc and C with the queue
remembered.

**Not seen working: two videos made one after the other.** That run died three times in seven, from a native heap
corruption the queue does not cause but makes likely: the folder listed after each video reads the new `.webm`'s
poster, and repeated AV1 poster reads corrupt the heap (FN-46). Until the stack fixes it, a queue of several videos
can take Rasterware down.
