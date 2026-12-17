import org.objectweb.asm.*;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

import java.nio.file.Files;
import java.nio.file.Path;

/** Meteor 26.3 changed only the return type. Java source cannot declare both JVM signatures. */
public final class LegacyApi {
    public static void main(String[] args) throws Exception {
        String owner = "meteordevelopment/meteorclient/utils/world/BlockUtils";
        String params = "(Lnet/minecraft/world/phys/BlockHitResult;Lnet/minecraft/world/InteractionHand;Z)";
        String current = params + "Lnet/minecraft/world/InteractionResult;";
        String legacy = params + "V";
        var source = Path.of(args[0], owner + ".class");
        var target = Path.of(args[1], owner + ".class");
        var node = new ClassNode();
        new ClassReader(Files.readAllBytes(source)).accept(node, 0);
        if (node.methods.stream().noneMatch(m -> m.name.equals("interact") && m.desc.equals(current)))
            throw new IllegalStateException("Missing BlockUtils.interact" + current);
        node.methods.removeIf(m -> m.name.equals("interact") && m.desc.equals(legacy));
        var bridge = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE,
                "interact", legacy, null, null);
        bridge.visitCode();
        bridge.visitVarInsn(Opcodes.ALOAD, 0);
        bridge.visitVarInsn(Opcodes.ALOAD, 1);
        bridge.visitVarInsn(Opcodes.ILOAD, 2);
        bridge.visitMethodInsn(Opcodes.INVOKESTATIC, owner, "interact", current, false);
        bridge.visitInsn(Opcodes.POP);
        bridge.visitInsn(Opcodes.RETURN);
        bridge.visitMaxs(3, 3);
        bridge.visitEnd();
        node.methods.add(bridge);
        var output = new ClassWriter(0);
        node.accept(output);
        Files.createDirectories(target.getParent());
        Files.write(target, output.toByteArray());
    }
}
