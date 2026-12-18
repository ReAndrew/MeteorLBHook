/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.misc;

import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.notebot.NotebotUtils;
import meteordevelopment.meteorclient.utils.notebot.instrumentdetect.InstrumentDetectMode;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.meteorcompat.BugNotifier;
import net.ccbluex.liquidbounce.config.types.FileValue;
import net.ccbluex.liquidbounce.features.module.modules.fun.notebot.ModuleNotebot;
import net.ccbluex.liquidbounce.features.module.modules.fun.notebot.nbs.NbsLoader;
import net.ccbluex.liquidbounce.features.module.modules.fun.notebot.nbs.SongData;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;

import java.io.File;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

/** LB owns real note blocks. Preview is local and never interacts with blocks. */
public class Notebot extends Module {
    private static final ModuleNotebot LB = ModuleNotebot.INSTANCE;
    private static FileValue song() { return (FileValue) LB.getSettings().get("Song"); }

    // Meteor settings retained for binary compatibility. LB controls its own tuning and rendering.
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgRender = settings.createGroup("Render", true);

    public final Setting<Integer> tickDelay = sgGeneral.add(new IntSetting.Builder()
        .name("tick-delay")
        .description("The delay when loading a song.")
        .defaultValue(1)
        .sliderRange(1, 20)
        .min(1)
        .build()
    );

    public final Setting<Integer> concurrentTuneBlocks = sgGeneral.add(new IntSetting.Builder()
        .name("concurrent-tune-blocks")
        .description("How many noteblocks can be tuned at the same time. On Paper it is recommended to set it to 1 to avoid bugs.")
        .defaultValue(1)
        .min(1)
        .sliderRange(1, 20)
        .build()
    );

    public final Setting<NotebotUtils.NotebotMode> mode = sgGeneral.add(new EnumSetting.Builder<NotebotUtils.NotebotMode>()
        .name("mode")
        .description("Select mode of notebot")
        .defaultValue(NotebotUtils.NotebotMode.ExactInstruments)
        .build()
    );

    public final Setting<InstrumentDetectMode> instrumentDetectMode = sgGeneral.add(new EnumSetting.Builder<InstrumentDetectMode>()
        .name("instrument-detect-mode")
        .description("Select an instrument detect mode. Can be useful when server has a plugin that modifies noteblock state (e.g ItemsAdder) but noteblock can still play the right note")
        .defaultValue(InstrumentDetectMode.BlockState)
        .build()
    );

    public final Setting<Boolean> polyphonic = sgGeneral.add(new BoolSetting.Builder()
        .name("polyphonic")
        .description("Whether or not to allow multiple notes to be played at the same time")
        .defaultValue(true)
        .build()
    );

    public final Setting<Boolean> autoRotate = sgGeneral.add(new BoolSetting.Builder()
        .name("auto-rotate")
        .description("Should client look at note block when it wants to hit it")
        .defaultValue(true)
        .build()
    );

    public final Setting<Boolean> autoPlay = sgGeneral.add(new BoolSetting.Builder()
        .name("auto-play")
        .description("Auto plays random songs")
        .defaultValue(false)
        .build()
    );

    public final Setting<Boolean> transposeOutOfRange = sgGeneral.add(new BoolSetting.Builder()
        .name("transpose-out-of-range")
        .description("Transposes out of range notes")
        .defaultValue(false)
        .build()
    );

    public final Setting<Boolean> swingArm = sgGeneral.add(new BoolSetting.Builder()
        .name("swing-arm")
        .description("Should swing arm on hit")
        .defaultValue(true)
        .build()
    );

    public final Setting<Integer> checkNoteblocksAgainDelay = sgGeneral.add(new IntSetting.Builder()
        .name("check-noteblocks-again-delay")
        .description("How much delay should be between end of tuning and checking again")
        .defaultValue(10)
        .min(1)
        .sliderRange(1, 20)
        .build()
    );

    public final Setting<Boolean> renderText = sgRender.add(new BoolSetting.Builder()
        .name("render-text")
        .description("Whether or not to render the text above noteblocks.")
        .defaultValue(true)
        .build()
    );

    public final Setting<Boolean> renderBoxes = sgRender.add(new BoolSetting.Builder()
        .name("render-boxes")
        .description("Whether or not to render the outline around the noteblocks.")
        .defaultValue(true)
        .build()
    );

    public final Setting<ShapeMode> shapeMode = sgRender.add(new EnumSetting.Builder<ShapeMode>()
        .name("shape-mode")
        .description("How the shapes are rendered.")
        .defaultValue(ShapeMode.Both)
        .build()
    );

    public final Setting<SettingColor> untunedSideColor = sgRender.add(new ColorSetting.Builder()
        .name("untuned-side-color")
        .description("The color of the sides of the untuned blocks being rendered.")
        .defaultValue(new SettingColor(204, 0, 0, 10))
        .build()
    );

    public final Setting<SettingColor> untunedLineColor = sgRender.add(new ColorSetting.Builder()
        .name("untuned-line-color")
        .description("The color of the lines of the untuned blocks being rendered.")
        .defaultValue(new SettingColor(204, 0, 0, 255))
        .build()
    );

    public final Setting<SettingColor> tunedSideColor = sgRender.add(new ColorSetting.Builder()
        .name("tuned-side-color")
        .description("The color of the sides of the tuned blocks being rendered.")
        .defaultValue(new SettingColor(0, 204, 0, 10))
        .build()
    );

    public final Setting<SettingColor> tunedLineColor = sgRender.add(new ColorSetting.Builder()
        .name("tuned-line-color")
        .description("The color of the lines of the tuned blocks being rendered.")
        .defaultValue(new SettingColor(0, 204, 0, 255))
        .build()
    );

    public final Setting<SettingColor> tuneHitSideColor = sgRender.add(new ColorSetting.Builder()
        .name("hit-side-color")
        .description("The color of the sides being rendered on noteblock tune hit.")
        .defaultValue(new SettingColor(255, 153, 0, 10))
        .build()
    );

    private final Setting<SettingColor> tuneHitLineColor = sgRender.add(new ColorSetting.Builder()
        .name("hit-line-color")
        .description("The color of the lines being rendered on noteblock tune hit.")
        .defaultValue(new SettingColor(255, 153, 0, 255))
        .build()
    );

    public final Setting<SettingColor> scannedNoteblockSideColor = sgRender.add(new ColorSetting.Builder()
        .name("scanned-noteblock-side-color")
        .description("The color of the sides of the scanned noteblocks being rendered.")
        .defaultValue(new SettingColor(255, 255, 0, 30))
        .build()
    );

    private final Setting<SettingColor> scannedNoteblockLineColor = sgRender.add(new ColorSetting.Builder()
        .name("scanned-noteblock-line-color")
        .description("The color of the lines of the scanned noteblocks being rendered.")
        .defaultValue(new SettingColor(255, 255, 0, 255))
        .build()
    );

    public final Setting<Double> noteTextScale = sgRender.add(new DoubleSetting.Builder()
        .name("note-text-scale")
        .description("The scale.")
        .defaultValue(1.5)
        .min(0)
        .build()
    );

    public final Setting<Boolean> showScannedNoteblocks = sgRender.add(new BoolSetting.Builder()
        .name("show-scanned-noteblocks")
        .description("Show scanned Noteblocks")
        .defaultValue(false)
        .build()
    );


    public Notebot() { super(Categories.Misc, "notebot", "LiquidBounce Notebot"); }

    private SongData preview;
    private double playhead;
    private int nextTick;
    private boolean paused;
    private String status = "Idle";

    public String getStatus() { updateStatus(); return status; }
    @Override public String getInfoString() { return getStatus(); }

    public void updateStatus() {
        if (preview != null) status = (paused ? "Paused " : "Preview ") + preview.getName();
        else if (!LB.getEnabled()) status = paused ? "Paused" : "Idle";
        else status = (LB.getEngine() == null ? "Loading " : "Playing ") + song().getAbsoluteFile().getName();
    }

    @Override public WWidget getWidget(GuiTheme theme) {
        var list = theme.verticalList();
        list.add(theme.label(getStatus()));
        list.add(theme.button("Select NBS")).widget().action = () ->
            song().getDialogMode().selectFiles(song().getSupportedExtensions()).whenComplete((files, error) ->
                mc.execute(() -> {
                    if (error != null) BugNotifier.report("Notebot", error);
                    else if (!files.isEmpty()) loadFileToMap(new File(files.getFirst()), null);
                }));
        list.add(theme.button("Preview")).widget().action = () -> previewSong(song().getAbsoluteFile());
        list.add(theme.button("Play")).widget().action = this::play;
        list.add(theme.button("Pause")).widget().action = this::pause;
        list.add(theme.button("Stop")).widget().action = this::stop;
        return list;
    }

    public void play() {
        paused = false;
        if (preview == null && valid(song().getAbsoluteFile())) LB.setEnabled(true);
    }

    public void pause() {
        if (preview == null && !LB.getEnabled()) return;
        paused = true;
        if (preview == null) LB.setEnabled(false);
    }

    public void stop() {
        preview = null;
        paused = false;
        LB.setEnabled(false);
    }

    public void onSongEnd() {
        stop();
        if (autoPlay.get()) playRandomSong();
    }

    private static boolean valid(File file) {
        return file != null && file.isFile() && file.getName().toLowerCase(Locale.ROOT).endsWith(".nbs");
    }

    public void playRandomSong() {
        File chosen = song().getAbsoluteFile();
        File dir = chosen.isDirectory() ? chosen : chosen.getParentFile();
        File[] files = dir == null ? null : dir.listFiles(Notebot::valid);
        if (files != null && files.length > 0) loadSong(files[ThreadLocalRandom.current().nextInt(files.length)]);
    }

    public void disableNotebot() { stop(); }

    public void loadSong(File file) { loadFileToMap(file, this::play); }

    public boolean loadFileToMap(File file, Runnable callback) {
        if (!valid(file)) return false;
        stop();
        song().set(file.getAbsoluteFile());
        if (callback != null) callback.run();
        return true;
    }

    public void previewSong(File file) {
        if (!valid(file) || mc.player == null) return;
        try {
            var data = NbsLoader.INSTANCE.load(file);
            if (data == null || !(data.getSongTicksPerGameTick() > 0)) return;
            stop();
            preview = data;
            playhead = nextTick = 0;
        } catch (RuntimeException failure) {
            BugNotifier.report("Notebot preview", failure);
        }
    }

    @Override public void refreshProxy() {
        if (preview == null) return;
        if (mc.player == null || LB.getEnabled()) {
            preview = null;
            paused = false;
            return;
        }
        if (paused) return;
        while (nextTick <= playhead && nextTick <= preview.getSongTickLength()) {
            var notes = preview.getNotesByTick().get(nextTick++);
            if (notes == null) continue;
            for (var encoded : notes) {
                var note = new meteordevelopment.meteorclient.utils.notebot.song.Note(LB.getPlayedNote(encoded));
                var instrument = getMappedInstrument(note.getInstrument());
                mc.player.playSound(instrument.getSoundEvent().value(), 1f,
                    (float) Math.pow(2, (Mth.clamp(note.getNoteLevel(), 0, 24) - 12) / 12.0));
                if (!polyphonic.get()) break;
            }
        }
        playhead += preview.getSongTicksPerGameTick();
        if (nextTick > preview.getSongTickLength()) preview = null;
    }

    public NoteBlockInstrument getMappedInstrument(NoteBlockInstrument instrument) {
        return instrument == null ? NoteBlockInstrument.HARP : instrument;
    }
}
