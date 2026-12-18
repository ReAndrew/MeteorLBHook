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

import meteordevelopment.meteorclient.systems.modules.movement.Flight;
import meteordevelopment.meteorclient.systems.modules.movement.NoFall;
import meteordevelopment.meteorclient.systems.modules.player.AntiHunger;
import meteordevelopment.meteorclient.pathing.BaritoneUtils;
import meteordevelopment.meteorclient.utils.player.Rotations;
import meteordevelopment.meteorclient.gui.GuiThemes;
import java.util.NoSuchElementException;
import java.util.Set;

/** Runs inside the disposable, offline client profile. */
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
        var modules = Modules.get();
        var flight = modules.get(Flight.class);
        if (flight == null || flight != modules.get("Fly") || !flight.mcl$registeredName().equals("Fly")
            || flight.getFlyingSpeed() != -1 || flight.noSneak()) throw new AssertionError("Flight alias");
        for (var alias : java.util.List.of(modules.get(NoFall.class), modules.get(AntiHunger.class))) {
            var lb = net.ccbluex.liquidbounce.features.module.ModuleManager.INSTANCE.get(alias.mcl$registeredName());
            if (lb == null || lb == alias) throw new AssertionError("Missing native module");
            boolean before = lb.getEnabled();
            try {
                alias.setEnabled(!before);
                if (lb.getEnabled() == before) throw new AssertionError(alias.name);
            } finally { lb.setEnabled(before); }
        }
        if (BaritoneUtils.IS_AVAILABLE || !BaritoneUtils.getPrefix().isEmpty())
            throw new AssertionError("No Baritone provider in offline profile");
        var rotation = net.ccbluex.liquidbounce.utils.aiming.RotationManager.INSTANCE.getServerRotation();
        Rotations.syncFromLB();
        if (Rotations.serverYaw != rotation.yaw() || Rotations.serverPitch != rotation.pitch())
            throw new AssertionError("Server rotation");
        if (module.tickDelay.get() != 1 || module.getWidget(GuiThemes.get()) == null)
            throw new AssertionError("Notebot settings");
        checkPreview(module);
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

    private static void checkPreview(Notebot module) {
        var value = (net.ccbluex.liquidbounce.config.types.FileValue) ModuleNotebot.INSTANCE.getSettings().get("Song");
        var original = value.get();
        try {
            var file = java.nio.file.Files.createTempFile("mcl-probe", ".nbs");
            var bytes = java.nio.ByteBuffer.allocate(59).order(java.nio.ByteOrder.LITTLE_ENDIAN);
            bytes.putShort((short) 1).putShort((short) 1);
            bytes.position(20).putShort((short) 1000);
            bytes.position(49).putShort((short) 1).putShort((short) 1).put((byte) 0).put((byte) 42);
            java.nio.file.Files.write(file, bytes.array());
            boolean[] called = {false};
            if (!module.loadFileToMap(file.toFile(), () -> called[0] = true) || !called[0]
                    || !value.getAbsoluteFile().equals(file.toFile())) throw new AssertionError("LB song selection");
            module.previewSong(file.toFile());
            if (!module.getStatus().startsWith("Preview ") || module.getEnabled()) throw new AssertionError("Local preview");
            module.pause();
            module.refreshProxy();
            if (!module.getStatus().startsWith("Paused ")) throw new AssertionError("Pause");
            module.play();
            module.refreshProxy();
            if (!module.getStatus().equals("Idle")) throw new AssertionError("Preview completion");
            java.nio.file.Files.delete(file);
        } catch (java.io.IOException error) { throw new AssertionError(error); }
        finally { module.stop(); value.set(original); }
    }
}
