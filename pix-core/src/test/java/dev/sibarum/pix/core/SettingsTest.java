package dev.sibarum.pix.core;

import dev.sibarum.pix.core.Messages.ChangePrefs;
import dev.sibarum.pix.core.Messages.Pictured;
import dev.sibarum.pix.core.Messages.Preferences;
import dev.sibarum.pix.core.Messages.Prefs;
import dev.sibarum.pix.core.Messages.PrefsRead;
import dev.sibarum.pix.core.Messages.PrefsSaved;
import dev.sibarum.pix.core.Messages.ReadPrefs;
import dev.sibarum.pix.core.Messages.Recall;
import dev.sibarum.pix.core.Messages.Recalled;
import dev.sibarum.pix.core.Messages.SavePrefs;
import dev.sibarum.pix.core.Messages.Show;
import dev.sibarum.pix.core.Messages.Thumb;
import dev.vexelray.framework.core.CloseRequested;
import dev.vexelray.framework.core.WindowOpened;
import dev.vexelray.gui.core.Feed;
import dev.vexelray.gui.core.app.Settings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sibarum.atchung.Atchung;
import sibarum.atchung.Fatal;
import sibarum.atchung.Inbox;
import sibarum.atchung.Tick;
import sibarum.atchung.Topic;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The settings (docs/settings.md): read once at launch, said, changed, and saved one at a time; and the store. */
class SettingsTest {

    private static final Preferences CPU = new Preferences(Decoding.CPU);

    private Fatal previous;
    private Atchung bus;
    private Tick tick;
    private final List<Object> sent = new ArrayList<>();

    @BeforeEach
    void build() {
        previous = Atchung.fatal();
        Atchung.onFatal(Fatal.THROW);
        bus = Atchung.create();
        tick = bus.tick(null);
        new Viewer(tick.inbox("viewer"));
        Inbox heard = tick.inbox("heard");
        for (Topic<?> t : List.of(Messages.RECALL_TOPIC, Messages.READ_PREFS_TOPIC, Messages.PREFS_TOPIC,
                Messages.SAVE_PREFS_TOPIC, Messages.SHOW_TOPIC)) {
            listen(heard, t);
        }
    }

    @AfterEach
    void restoreTheFatalPolicy() {
        Atchung.onFatal(previous);
    }

    private <T> void listen(Inbox heard, Topic<T> topic) {
        heard.subscribe(topic, sent::add, 256);
    }

    private <T> void tell(Topic<T> topic, T message) {
        bus.publish(topic, message);
        tick.run(System.nanoTime() + 60_000_000_000L);
    }

    private <T> List<T> took(Class<T> kind) {
        List<T> out = sent.stream().filter(kind::isInstance).map(kind::cast).toList();
        sent.removeIf(kind::isInstance);
        return out;
    }

    @Test
    void theMainWindowOpeningAsksForTheSettingsBesideWhereToStart() {
        tell(WindowOpened.TOPIC, new WindowOpened(CloseRequested.MAIN));
        assertEquals(List.of(new Recall()), took(Recall.class));
        assertEquals(List.of(new ReadPrefs()), took(ReadPrefs.class));
        tell(WindowOpened.TOPIC, new WindowOpened("settings"));
        assertEquals(List.of(), took(ReadPrefs.class), "the Settings window opening is not a start");
    }

    @Test
    void theSettingsReadAreSaidAndNotSaved() {
        tell(Messages.PREFS_READ_TOPIC, new PrefsRead(CPU));
        assertEquals(List.of(new Prefs(CPU)), took(Prefs.class));
        assertEquals(List.of(), took(SavePrefs.class), "what was read is what the file says already");
        tell(Messages.PREFS_READ_TOPIC, new PrefsRead(Preferences.DEFAULT));
        assertEquals(List.of(), took(Prefs.class), "read once: a second answer changes nothing");
    }

    @Test
    void aChangeBeforeTheStoreIsReadIsDropped() {
        tell(Messages.CHANGE_PREFS_TOPIC, new ChangePrefs(CPU));
        assertEquals(List.of(), took(Prefs.class));
        assertEquals(List.of(), took(SavePrefs.class), "nothing saved over the file before it has been read");
    }

    @Test
    void aChangeIsSaidAndSaved() {
        tell(Messages.PREFS_READ_TOPIC, new PrefsRead(Preferences.DEFAULT));
        took(Prefs.class);
        tell(Messages.CHANGE_PREFS_TOPIC, new ChangePrefs(CPU));
        assertEquals(List.of(new Prefs(CPU)), took(Prefs.class));
        assertEquals(List.of(new SavePrefs(1, CPU)), took(SavePrefs.class));
        tell(Messages.CHANGE_PREFS_TOPIC, new ChangePrefs(CPU));
        assertEquals(List.of(), took(Prefs.class), "the same settings again change nothing");
    }

    @Test
    void oneSaveIsInFlightAndTheLastChangeIsSavedAfterIt() {
        tell(Messages.PREFS_READ_TOPIC, new PrefsRead(Preferences.DEFAULT));
        tell(Messages.CHANGE_PREFS_TOPIC, new ChangePrefs(CPU));
        assertEquals(List.of(new SavePrefs(1, CPU)), took(SavePrefs.class));
        tell(Messages.CHANGE_PREFS_TOPIC, new ChangePrefs(Preferences.DEFAULT));
        tell(Messages.CHANGE_PREFS_TOPIC, new ChangePrefs(CPU));
        assertEquals(List.of(), took(SavePrefs.class), "the second waits for the first's answer");
        tell(Messages.PREFS_SAVED_TOPIC, new PrefsSaved(1, ""));
        assertEquals(List.of(new SavePrefs(2, CPU)), took(SavePrefs.class), "and saves the last, once");
        tell(Messages.PREFS_SAVED_TOPIC, new PrefsSaved(2, ""));
        assertEquals(List.of(), took(SavePrefs.class));
        tell(Messages.CHANGE_PREFS_TOPIC, new ChangePrefs(Preferences.DEFAULT));
        assertEquals(List.of(new SavePrefs(3, Preferences.DEFAULT)), took(SavePrefs.class), "nothing in flight now");
    }

    @Test
    void aFailedSaveStillLetsTheNextGo() {
        tell(Messages.PREFS_READ_TOPIC, new PrefsRead(Preferences.DEFAULT));
        tell(Messages.CHANGE_PREFS_TOPIC, new ChangePrefs(CPU));
        took(SavePrefs.class);
        tell(Messages.PREFS_SAVED_TOPIC, new PrefsSaved(1, "Could not save settings: the disk is full"));
        tell(Messages.CHANGE_PREFS_TOPIC, new ChangePrefs(Preferences.DEFAULT));
        assertEquals(List.of(new SavePrefs(2, Preferences.DEFAULT)), took(SavePrefs.class));
    }

    @Test
    void aPictureReadBeforeTheSettingsIsShownOnceTheyAreAndPlaysAsTheySay() {
        Path folder = Path.of("/pictures").toAbsolutePath();
        Path clip = folder.resolve("clip.mp4");
        tell(Messages.RECALLED_TOPIC, new Recalled(folder, Optional.of(clip)));
        tell(Messages.PICTURED_TOPIC, new Pictured(clip, Optional.of(Feed.of(2, 2, 1, false)), 2, 2, "H.264 video", 100,
                new Thumb(clip, Optional.empty(), 0, 0)));
        assertEquals(List.of(), took(Show.class), "not shown before the settings say how it plays");
        tell(Messages.PREFS_READ_TOPIC, new PrefsRead(CPU));
        assertEquals(List.of(new Show(clip, 0, Decoding.CPU)), took(Show.class));
    }

    @Test
    void aPictureShownAfterAChangePlaysAsTheChangeSays() {
        Path folder = Path.of("/pictures").toAbsolutePath();
        Path clip = folder.resolve("clip.mp4");
        tell(Messages.PREFS_READ_TOPIC, new PrefsRead(Preferences.DEFAULT));
        tell(Messages.CHANGE_PREFS_TOPIC, new ChangePrefs(CPU));
        tell(Messages.RECALLED_TOPIC, new Recalled(folder, Optional.of(clip)));
        tell(Messages.PICTURED_TOPIC, new Pictured(clip, Optional.of(Feed.of(2, 2, 1, false)), 2, 2, "H.264 video", 100,
                new Thumb(clip, Optional.empty(), 0, 0)));
        assertEquals(List.of(new Show(clip, 0, Decoding.CPU)), took(Show.class));
    }

    @Test
    void theStoreKeepsWhatWasSaved(@TempDir Path dir) {
        Path file = dir.resolve("settings.properties");
        assertEquals(Preferences.DEFAULT, PrefsStore.read(Settings.at(file)), "no file is the first run");
        assertEquals(new PrefsSaved(4, ""), new SaveSettings(Settings.at(file)).run(new SavePrefs(4, CPU)));
        assertEquals(CPU, PrefsStore.read(Settings.at(file)));
        assertEquals(new PrefsRead(CPU), new ReadSettings(Settings.at(file)).run(new ReadPrefs()));
    }

    @Test
    void aMalformedSettingReadsAsTheFirstRuns(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("settings.properties");
        Files.writeString(file, PrefsStore.DECODING + "=quantum\n");
        assertEquals(Preferences.DEFAULT, PrefsStore.read(Settings.at(file)));
    }
}
