# Settings

Proposed 2026-11-23, before any code was written against it, as `CLAUDE.md` asks of anything that touches `Messages`,
`Recipes` or a lane; approved the same day. The precedent is MainFrame's (`mainframe/docs/settings.md`, built), copied
where it fits: the same store, the same shape of messages, the same window.

**Where it stands:** step 1 is in: the store, the window, and Video decoding reaching the codec. Two things changed
from the proposal in the building, both below: the settings are read by a job of their own, `ReadSettings`, not by
`Begin`, and a save waits for the one in flight rather than being numbered past it.

## What it holds

Kept in the framework's store (`dev.vexelray.gui.core.app.Settings`, the user's `settings.properties`), changed at
once, with no OK: closing the window keeps everything.

| Setting | Values | Where it is changed | Takes effect |
| --- | --- | --- | --- |
| Video decoding | Automatic (the GPU's decoder where there is one, the CPU's where not), or CPU only | the window | the next video opened |
| Scaling, moving and at rest | the eight filters, one choice for a picture moving, one at rest | the window | at once |
| Backdrop behind a transparent picture | Auto, Dark, Light, Checker | the window | at once |
| Keep shown | on or off | the bar, as now | remembered for the next run |
| Shuffle | on or off (a new seed each run) | as now | remembered for the next run |
| Volume and mute | as the bar sets them | the bar and ↑ ↓ M, as now | remembered for the next run |

The last three have no row in the window: they are toggled where they are used, and only remembered.

**Video decoding's value reaches the codec through the API the decoder worker's GPU work adds** (vexelray-codec,
FN-47's next step, being built): "CPU only" for a person whose GPU decoder misbehaves, or who would rather it stayed
idle. Automatic already falls back by itself, so the setting is never what makes a video play.

## Where it is opened

**Edit ▸ Settings…** and **Ctrl+,**, both sending `WindowCommand.show("settings")`; a second open brings the
window to the front. Called Settings, not Preferences, as MainFrame's is and Windows' own are.

## The window

A named window, a satellite of the main one (`NamedWindow.of("settings", "Settings", ...).satellite()`), its own
`Gui` and title bar, declared in a recipe as MainFrame's is.

```
┌ Settings ──────────────────────────────────────────── × ┐
│                                                          │
│  Video decoding    ([Automatic]| CPU only )              │  Segment
│                    Automatic uses the graphics card's    │  a line under it, dim
│                    decoder where it has one.             │
│                                                          │
│  Scaling           Moving   [ Bilinear          ▾ ]      │  Select, the eight filters
│                    At rest  [ Lanczos           ▾ ]      │
│                                                          │
│  Backdrop          ([Auto]| Dark | Light | Checker )     │  Segment
│                                                          │
│  Could not save settings: …                              │  only when a write failed
└──────────────────────────────────────────────────────────┘
```

Each control has a landmark (`Landmarks.SETTINGS_*`), so a script reaches it by name.

## What crosses

The viewer holds the settings: it is where a change from the window and one from the bar (Keep shown, Shuffle, the
volume) meet, and where reading at launch and saving after a change are decided. The view and the settings window
show what it says.

```
 ReadSettings ── PrefsRead(prefs) ──► Viewer ─── Prefs(prefs) ───► View, SettingsView
                                        ▲                               │
  SavePrefs(seq, prefs) ◄───────────────┤◄──── ChangePrefs(prefs) ──────┘ (and the bar's own messages)
       │                                │
       └──── PrefsSaved(seq, problem) ──┴──────────────────────────────► SettingsView
```

| Record | From → to | Topic | Says |
| --- | --- | --- | --- |
| `Preferences(...)` | (a value) | | everything kept; `DEFAULT` is the first run's. Step 1 has `Decoding decoding`; each later step adds its own |
| `ReadPrefs()` → `PrefsRead(Preferences prefs)` | viewer → `ReadSettings` job → viewer | edge | asked when the main window opens, beside `Recall` and in no order with it |
| `Prefs(Preferences prefs)` | viewer → views | state | what is set now; none until the store is read |
| `ChangePrefs(Preferences prefs)` | settings window → viewer | edge | the person changed one |
| `SavePrefs(long seq, Preferences prefs)` → `PrefsSaved(long seq, String problem)` | viewer → `SaveSettings` job → viewer, settings window | edge | write all of it and save; blank problem for none |

**Not `Begin`, as first proposed:** `Recalled` is also what the viewer makes for itself when a file is opened or
picked, and settings riding on it would be read again, or made up, each time.

`Decoding`, `Scaling` and `Backdrop` are enums in `-core`, each value knowing its label and whatever it maps to by a
method, never a switch. Keep shown, Shuffle and the volume keep the messages they have; the viewer folds each into
`Preferences` as it hears it and saves.

**Jobs are in no order**, so the viewer keeps one save in flight: a change made while one is waits for its answer, and
the settings as they are then are saved, once (MainFrame's rule, as its code has it). Each save writes the whole of the
settings, so the file always ends at the last change. **Until the store is read, nothing is said, changed or saved**:
a change could otherwise be overwritten by the read, or the file by the first run's settings. The window's controls
cannot be touched until the viewer has said what is set. A value read back that is missing or malformed is the first
run's: settings never stop a launch.

**The keys.** Step 1 adds `video.decoding` (`automatic` or `cpu`). The store already holds 0.1's `scaling.moving`,
`scaling.resting`, `sound.volume` and `sound.muted` for whoever ran 0.1: steps 2 and 3 read and write those keys, so
their choices carry over, as MainFrame kept its 0.1 keys.

## What changed where (step 1)

- `Messages.java`: the records above. `Decoding`, an enum in `-core`.
- `PrefsStore`, `ReadSettings` and `SaveSettings` in `-core`, the two jobs listed in `Core.java`.
- `Viewer`: a `kept` field of `State` (`Kept`: the settings, whether they were read, and the save in flight), and steps
  for `PrefsRead`, `ChangePrefs` and `PrefsSaved`.
- `Recipes.java`: the settings window's recipe. `SettingsWindow` and `SettingsView` (a `@View`) in `-gui`; Edit ▸
  Settings… in `View`'s menus and Ctrl+, in `SettingsView`'s keymap.
- Witnesses: `SettingsTest` (the steps and the store), and ottermate against a store of its own (`-Dpix.home`): Ctrl+,
  and Edit ▸ Settings… open it, a choice is saved, and a new run reads it back.

## Order of work

Each lands on its own, with its test and its ottermate check.

1. **The store, the window and Video decoding**: read at launch, shown, changed, saved, read back on the next run.
   *In, 2026-11-23.* The choice reaches the codec with each picture shown: `Show` carries it, and the view sets
   `Player.gpuDecoding` from it just before a player opens. The viewer shows nothing until the settings are read, so
   a launch set to CPU only never opens its first video on the GPU because the store was read late (jobs are in no
   order). Seen: launched on CPU only, an H.264 video played a minute with no GPU decoder; switched to Automatic, the
   same video opened again went to the GPU 2.6 s in.
2. **Remembered**: Keep shown, Shuffle, the volume and mute, read at launch and saved as they change.
3. **Scaling**: the eight filters, moving and at rest, which is also the feature itself (TODO, *Sharp at rest*).
4. **Backdrop**: Auto, Dark, Light and Checker, also the feature itself (TODO, *The backdrop*).
