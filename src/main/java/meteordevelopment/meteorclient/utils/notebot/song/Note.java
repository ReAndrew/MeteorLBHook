package meteordevelopment.meteorclient.utils.notebot.song;

import net.ccbluex.liquidbounce.features.module.modules.fun.notebot.nbs.InstrumentNote;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;

import java.util.Objects;

/** Meteor decoders may transpose a note or clear its instrument before finishing the song. */
public class Note {
    private NoteBlockInstrument instrument;
    private int noteLevel;

    public Note(NoteBlockInstrument instrument, int noteLevel) {
        this.instrument = instrument;
        this.noteLevel = noteLevel;
    }

    public Note(InstrumentNote note) {
        this(note.getInstrumentEnum(), note.getNoteValue());
    }

    public NoteBlockInstrument getInstrument() { return instrument; }
    public void setInstrument(NoteBlockInstrument instrument) { this.instrument = instrument; }
    public int getNoteLevel() { return noteLevel; }
    public void setNoteLevel(int noteLevel) { this.noteLevel = noteLevel; }

    @Override public boolean equals(Object other) {
        return other instanceof Note note && getClass() == note.getClass()
                && instrument == note.instrument && noteLevel == note.noteLevel;
    }

    @Override public int hashCode() { return Objects.hash(instrument, noteLevel); }

    @Override public String toString() {
        return "Note{instrument=" + getInstrument() + ", noteLevel=" + getNoteLevel() + "}";
    }
}
