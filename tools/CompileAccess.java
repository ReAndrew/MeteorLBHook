import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.impl.lib.classtweaker.api.ClassTweaker;
import net.fabricmc.loader.impl.lib.classtweaker.api.ClassTweakerReader;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

/** Mirror Fabric's runtime access rules on javac's private classpath. These classes never enter the mod. */
public final class CompileAccess {
    public static void main(String[] args) throws Exception {
        var tweaks = ClassTweaker.newInstance();
        ClassTweakerReader.create(tweaks).read(Files.readAllBytes(Path.of(args[0])), "official");
        for (var target : tweaks.getTargets()) {
            var name = target.replace('.', '/') + ".class";
            try (var source = CompileAccess.class.getClassLoader().getResourceAsStream(name)) {
                if (source == null) throw new IllegalStateException("Missing target " + name);
                var output = new ClassWriter(0);
                var visitor = tweaks.createClassVisitor(Opcodes.ASM9, output, null);
                new ClassReader(source).accept(visitor, 0);
                var file = Path.of(args[1], name);
                Files.createDirectories(file.getParent());
                Files.write(file, output.toByteArray());
            }
        }
    }
}
