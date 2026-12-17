package test.mcl;

import com.google.common.collect.ArrayListMultimap;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.misc.Notebot;
import meteordevelopment.meteorclient.utils.notebot.song.Note;
import meteordevelopment.meteorclient.utils.notebot.song.Song;
import net.ccbluex.liquidbounce.features.module.modules.fun.notebot.ModuleNotebot;
import net.ccbluex.liquidbounce.features.module.modules.fun.notebot.nbs.NbsNoteBlock;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;

import java.util.NoSuchElementException;
import java.util.Set;

/** Exercises only in-memory note data. No song file, module activation or playback. */
final class SongProbe {
    private static void expect(Class<? extends RuntimeException> type, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException error) {
            if (type.isInstance(error)) return;
            throw error;
        }
        throw new AssertionError("Expected " + type.getSimpleName());
    }

    static void check() {
        var module = Modules.get().get(Notebot.class);
        if (module == null || module != Modules.get().get("note-bot")
                || module.getEnabled() != ModuleNotebot.INSTANCE.getEnabled()
                || !module.mcl$registeredName().equals(ModuleNotebot.INSTANCE.getName()))
            throw new AssertionError("Notebot alias");
        var encoded = new NbsNoteBlock(19, 0, (byte) 0, (byte) 42, (byte) 100, 100, (short) 0);
        var note = new Note(ModuleNotebot.INSTANCE.getPlayedNote(encoded));
        var copy = new Note(null, -3);
        if (copy.getInstrument() != null || copy.getNoteLevel() != -3) throw new AssertionError("Raw note");
        copy.setInstrument(NoteBlockInstrument.HARP);
        copy.setNoteLevel(9);
        if (!copy.equals(note) || copy.hashCode() != note.hashCode() || !note.toString().contains("noteLevel=9"))
            throw new AssertionError("Native note " + note);

        var notes = ArrayListMultimap.<Integer, Note>create();
        var song = new Song(notes, "Test", "MCL");
        expect(IllegalStateException.class, song::getLastTick);
        expect(IllegalStateException.class, song::getRequirements);
        expect(NoSuchElementException.class, song::finishLoading);
        var bass = new Note(NoteBlockInstrument.BASS, 9);
        var high = new Note(NoteBlockInstrument.HARP, 24);
        notes.put(encoded.getTick(), note);
        song.getNotesMap().put(4, bass);
        notes.put(4, copy);
        notes.put(4, high);
        song.finishLoading();
        if (!song.getTitle().equals("Test") || !song.getAuthor().equals("MCL") || song.getLastTick() != 19
                || notes.get(4).size() != 3 || !song.getRequirements().equals(Set.of(note, bass, high)))
            throw new AssertionError("Song metadata, chords or distinct requirements");
        expect(IllegalStateException.class, song::finishLoading);
        MeteorClient.LOG.info("MCL TEST LB note conversion and Meteor song data passed");
    }
}
