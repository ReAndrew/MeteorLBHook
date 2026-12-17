package meteordevelopment.meteorcompat;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Development smoke test: forces the JVM to load classes and resolve every member type.
 * Directories are scanned recursively, jars are scanned for class entries.
 * Run with {@code gradle smoke}. Not part of the shipped add-on logic.
 */
public final class Smoke {
    public static void main(String[] args) throws Exception {
        List<String> names = new ArrayList<>();

        for (String arg : args) {
            Path path = Path.of(arg);
            if (Files.isDirectory(path)) {
                try (var walk = Files.walk(path)) {
                    walk.filter(p -> p.toString().endsWith(".class")).forEach(p -> {
                        String rel = path.relativize(p).toString();
                        names.add(rel.substring(0, rel.length() - 6).replace(java.io.File.separatorChar, '.'));
                    });
                }
            } else if (Files.isRegularFile(path)) {
                try (ZipFile zip = new ZipFile(path.toFile())) {
                    Enumeration<? extends ZipEntry> entries = zip.entries();
                    while (entries.hasMoreElements()) {
                        ZipEntry entry = entries.nextElement();
                        String n = entry.getName();
                        if (!n.endsWith(".class") || n.startsWith("META-INF/")) continue;
                        names.add(n.substring(0, n.length() - 6).replace('/', '.'));
                    }
                }
            }
        }

        ClassLoader loader = Smoke.class.getClassLoader();
        int ok = 0;
        List<String> failed = new ArrayList<>();

        for (String name : names) {
            try {
                Class<?> type = Class.forName(name, false, loader);
                type.getDeclaredMethods();
                type.getDeclaredFields();
                type.getDeclaredConstructors();
                ok++;
            } catch (Throwable t) {
                failed.add(name + " -> " + t.getClass().getSimpleName() + ": " + t.getMessage());
            }
        }

        System.out.println("loaded=" + ok + " failed=" + failed.size());
        failed.stream().sorted().limit(120).forEach(f -> System.out.println("  " + f));
        if (!failed.isEmpty() && Boolean.getBoolean("mcl.strictSmoke")) throw new AssertionError("Unresolved classes");
    }
}
