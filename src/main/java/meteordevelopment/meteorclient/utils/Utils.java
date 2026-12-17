package meteordevelopment.meteorclient.utils;

import java.util.Random;
import java.util.Locale;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.world.Timer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.phys.Vec3;
import java.util.regex.Pattern;

public class Utils {
    public static double frameTime;
    public static final Pattern FILE_NAME_INVALID_CHARS_PATTERN = Pattern.compile("[\\\\/:*?\"<>|]");

    private static final Random RANDOM = new Random();

    public static double random(double min, double max) {
        return min + (max - min) * RANDOM.nextDouble();
    }

    public static int random(int min, int max) {
        return min + RANDOM.nextInt(max - min);
    }

    private static net.minecraft.client.Minecraft mc() { return meteordevelopment.meteorclient.MeteorClient.mc; }

    public static double squaredDistance(double x1, double y1, double z1, double x2, double y2, double z2) {
        double dx = x2 - x1, dy = y2 - y1, dz = z2 - z1;
        return dx * dx + dy * dy + dz * dz;
    }

    public static boolean canUpdate() { return mc() != null && mc().level != null && mc().player != null; }
    public static int getRenderDistance() { return mc().options.getEffectiveRenderDistance(); }

    public static void rightClick() {
        if (canUpdate()) ((meteordevelopment.meteorcompat.mixin.MinecraftInteraction) mc()).meteorCompatUse();
    }

    public static Screen screenToOpen;

    public static void openPendingScreen() {
        if (screenToOpen == null || mc().gui.screen() != null) return;
        Screen next = screenToOpen;
        screenToOpen = null;
        mc().gui.setScreen(next);
    }

    public static Vec3 getPlayerSpeed() {
        var player = mc().player;
        if (player == null) return Vec3.ZERO;
        var timer = Modules.get().get(Timer.class);
        double rate = timer != null && timer.isActive() ? 20 * timer.getMultiplier() : 20;
        return player.position().subtract(player.xo, player.yo, player.zo).scale(rate);
    }

    public static boolean searchTextDefault(String text, String filter, boolean caseSensitive) {
        return searchInWords(text, filter) > 0 || searchLevenshteinDefault(text, filter, caseSensitive) < text.length() / 2;
    }

    public static int searchLevenshteinDefault(String text, String filter, boolean caseSensitive) {
        return levenshteinDistance(caseSensitive ? filter : filter.toLowerCase(Locale.ROOT), caseSensitive ? text : text.toLowerCase(Locale.ROOT), 1, 8, 8);
    }

    public static int searchInWords(String text, String filter) {
        if (filter.isEmpty()) return 1;

        int wordsFound = 0;
        text = text.toLowerCase(Locale.ROOT);
        String[] words = filter.toLowerCase(Locale.ROOT).split(" ");

        for (String word : words) {
            if (!text.contains(word)) return 0;
            wordsFound += org.apache.commons.lang3.StringUtils.countMatches(text, word);
        }

        return wordsFound;
    }

    public static int levenshteinDistance(String from, String to, int insCost, int subCost, int delCost) {
        int[] row = new int[to.length() + 1];
        for (int j = 0; j < row.length; j++) row[j] = j * insCost;
        for (int i = 0; i < from.length(); i++) {
            int diagonal = row[0];
            row[0] += delCost;
            for (int j = 1; j < row.length; j++) {
                int match = diagonal + (from.charAt(i) == to.charAt(j - 1) ? 0 : subCost);
                diagonal = row[j];
                row[j] = Math.min(match, Math.min(row[j - 1] + insCost, row[j] + delCost));
            }
        }
        return row[to.length()];
    }

    public static int getWindowHeight() { return mc().getWindow().getHeight(); }

    public static int getWindowWidth() { return mc().getWindow().getWidth(); }

    public static net.minecraft.world.phys.Vec3 vec3(net.minecraft.core.BlockPos p) {
        return new net.minecraft.world.phys.Vec3(p.getX(), p.getY(), p.getZ());
    }

    /** Older Meteor name of {@link #vec3}. */
    public static net.minecraft.world.phys.Vec3 vec3d(net.minecraft.core.BlockPos pos) {
        return vec3(pos);
    }

    /** Writes the entity's interpolated position into {@code vec}. */
    public static org.joml.Vector3d set(org.joml.Vector3d vec, net.minecraft.world.entity.Entity entity, double tickDelta) {
        vec.x = net.minecraft.util.Mth.lerp(tickDelta, entity.xOld, entity.getX());
        vec.y = net.minecraft.util.Mth.lerp(tickDelta, entity.yOld, entity.getY());
        vec.z = net.minecraft.util.Mth.lerp(tickDelta, entity.zOld, entity.getZ());
        return vec;
    }

    public static String titleToName(String t) { return t.replace(" ", "-").toLowerCase(java.util.Locale.ROOT); }

    /** "kill-aura" -> "Kill Aura" (Meteor splits on '-'). */
    public static String nameToTitle(String n) {
        StringBuilder sb = new StringBuilder();
        for (String s : n.split("-")) {
            if (s.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(s.charAt(0))).append(s.substring(1));
        }
        return sb.toString();
    }

    public static String getFileWorldName() {
        return FILE_NAME_INVALID_CHARS_PATTERN.matcher(getWorldName()).replaceAll("_");
    }

    public static String getWorldName() {
        var mc = mc();
        if (mc.isLocalServer()) {
            if (mc.level == null) return "";
            var srv = mc.getSingleplayerServer();
            if (srv == null) return "FAILED_BECAUSE_LEFT_WORLD";
            var p = srv.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).normalize();
            return p.getFileName() == null ? "" : p.getFileName().toString();
        }
        var s = mc.getCurrentServer();
        if (s != null) return s.isRealm() ? "realms" : s.ip;
        return "";
    }

    private static java.lang.reflect.Field F_STORAGE, F_CHUNKS;

    @SuppressWarnings("unchecked")
    private static java.util.List<net.minecraft.world.level.chunk.LevelChunk> loadedChunks(boolean needNeighbours) {
        var out = new java.util.ArrayList<net.minecraft.world.level.chunk.LevelChunk>();
        var mc = mc();
        if (mc.level == null) return out;
        try {
            if (F_STORAGE == null) {
                F_STORAGE = net.minecraft.client.multiplayer.ClientChunkCache.class.getDeclaredField("storage");
                F_STORAGE.setAccessible(true);
                F_CHUNKS = Class.forName("net.minecraft.client.multiplayer.ClientChunkCache$Storage").getDeclaredField("chunks");
                F_CHUNKS.setAccessible(true);
            }
            var cache = mc.level.getChunkSource();
            var arr = (java.util.concurrent.atomic.AtomicReferenceArray<net.minecraft.world.level.chunk.LevelChunk>)
                    F_CHUNKS.get(F_STORAGE.get(cache));
            for (int i = 0; i < arr.length(); i++) {
                var c = arr.get(i);
                if (c == null) continue;
                if (needNeighbours) {
                    int x = c.getPos().x(), z = c.getPos().z();
                    if (!(cache.hasChunk(x + 1, z) && cache.hasChunk(x - 1, z) && cache.hasChunk(x, z + 1) && cache.hasChunk(x, z - 1))) continue;
                }
                out.add(c);
            }
        } catch (ReflectiveOperationException e) {
            meteordevelopment.meteorclient.MeteorClient.LOG.warn("chunk iteration failed", e);
        }
        return out;
    }

    public static Iterable<net.minecraft.world.level.chunk.ChunkAccess> chunks(boolean needNeighbours) {
        return () -> new java.util.ArrayList<net.minecraft.world.level.chunk.ChunkAccess>(loadedChunks(needNeighbours)).iterator();
    }

    public static Iterable<net.minecraft.world.level.chunk.ChunkAccess> chunks() { return chunks(false); }

    public static Iterable<net.minecraft.world.level.block.entity.BlockEntity> blockEntities() {
        return () -> {
            var l = new java.util.ArrayList<net.minecraft.world.level.block.entity.BlockEntity>();
            for (var c : loadedChunks(false)) l.addAll(c.getBlockEntities().values());
            return l.iterator();
        };
    }
}
