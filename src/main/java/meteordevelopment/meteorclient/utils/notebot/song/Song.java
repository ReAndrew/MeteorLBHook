package meteordevelopment.meteorclient.utils.notebot.song;

import com.google.common.collect.Multimap;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/** The decoder edits the original multimap until finishLoading computes the song's requirements. */
public class Song {
    private final Multimap<Integer, Note> notesMap;
    private final String title;
    private final String author;
    private int lastTick;
    private Set<Note> requirements;

    public Song(Multimap<Integer, Note> notesMap, String title, String author) {
        this.notesMap = notesMap;
        this.title = title;
        this.author = author;
    }

    public void finishLoading() {
        if (requirements != null) throw new IllegalStateException("Song has already finished loading!");
        lastTick = Collections.max(notesMap.keySet());
        requirements = new HashSet<>(notesMap.values());
    }

    public Multimap<Integer, Note> getNotesMap() { return notesMap; }
    public String getTitle() { return title; }
    public String getAuthor() { return author; }

    public Set<Note> getRequirements() {
        if (requirements == null) throw new IllegalStateException("Song is still loading!");
        return requirements;
    }

    public int getLastTick() {
        if (requirements == null) throw new IllegalStateException("Song is still loading!");
        return lastTick;
    }
}
