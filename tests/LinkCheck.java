import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.*;

/** Inspect references in third-party bytecode without constructing any third-party objects. */
final class LinkCheck {
    private static final Map<String, ClassNode> classes = new HashMap<>();
    private final Set<String> absent = new TreeSet<>();
    private final Set<String> missing = new TreeSet<>();
    private final Set<String> unresolved = new TreeSet<>();
    private final Set<String> used = new TreeSet<>();
    private final Set<String> mixinTargets = new TreeSet<>();
    private final Set<String> missingTargets = new TreeSet<>();
    private final Set<String> reflective = new TreeSet<>();
    private final Set<String> missingReflective = new TreeSet<>();

    private static ClassNode resolve(String name) {
        if (name == null) return null;
        if (classes.containsKey(name)) return classes.get(name);
        try (InputStream input = LinkCheck.class.getClassLoader().getResourceAsStream(name + ".class")) {
            ClassNode type = null;
            if (input != null) {
                type = new ClassNode();
                new ClassReader(input).accept(type, ClassReader.SKIP_DEBUG | ClassReader.SKIP_CODE | ClassReader.SKIP_FRAMES);
            }
            classes.put(name, type);
            return type;
        } catch (IOException ex) {
            throw new IllegalStateException(name, ex);
        }
    }

    private static boolean api(String owner) {
        if (owner == null) return false;
        return owner.startsWith("meteordevelopment/meteorclient/")
                || owner.startsWith("meteordevelopment/discordipc/")
                || (Boolean.getBoolean("mcl.checkClient") && (owner.startsWith("net/minecraft/")
                    || owner.startsWith("net/ccbluex/") || owner.startsWith("com/mojang/")
                    || owner.startsWith("baritone/api/")));
    }

    private void type(String name) {
        if (api(name) && resolve(name) == null) absent.add(name);
    }

    private void descriptor(Type desc) {
        switch (desc.getSort()) {
            case Type.METHOD -> {
                for (var arg : desc.getArgumentTypes()) descriptor(arg);
                descriptor(desc.getReturnType());
            }
            case Type.OBJECT -> type(desc.getInternalName());
            case Type.ARRAY -> descriptor(desc.getElementType());
        }
    }

    private boolean exists(ClassNode owner, String name, String desc, boolean isStatic) {
        if (owner == null) return false;
        if (desc.startsWith("(")) {
            for (var m : owner.methods) {
                if (m.name.equals(name) && m.desc.equals(desc))
                    return isStatic == ((m.access & Opcodes.ACC_STATIC) != 0);
            }
        } else {
            for (var f : owner.fields) {
                if (f.name.equals(name) && f.desc.equals(desc))
                    return isStatic == ((f.access & Opcodes.ACC_STATIC) != 0);
            }
        }
        if (name.equals("<init>")) return false;
        if (exists(resolve(owner.superName), name, desc, isStatic)) return true;
        for (var itf : owner.interfaces) if (exists(resolve(itf), name, desc, isStatic)) return true;
        return false;
    }

    private void member(String owner, String name, String desc, boolean isStatic) {
        descriptor(Type.getType(desc));
        if (!api(owner)) return;
        var key = owner + "." + name + desc;
        if (!used.add(key)) return;
        var type = resolve(owner);
        if (type == null) {
            absent.add(owner);
            unresolved.add(key);
        }
        else if (!exists(type, name, desc, isStatic)) missing.add(key);
    }

    private void constant(Object arg) {
        if (arg instanceof Type t) descriptor(t);
        else if (arg instanceof Handle h) member(h.getOwner(), h.getName(), h.getDesc(),
                h.getTag() == Opcodes.H_INVOKESTATIC || h.getTag() == Opcodes.H_GETSTATIC || h.getTag() == Opcodes.H_PUTSTATIC);
    }

    private static int index(AbstractInsnNode op) {
        if (op instanceof IntInsnNode n && (n.getOpcode() == Opcodes.BIPUSH || n.getOpcode() == Opcodes.SIPUSH)) return n.operand;
        if (op != null && op.getOpcode() >= Opcodes.ICONST_0 && op.getOpcode() <= Opcodes.ICONST_5)
            return op.getOpcode() - Opcodes.ICONST_0;
        return -1;
    }

    // Match javac's Owner.class.getDeclaredMethod("name", A.class, ...) with an inline Class[].
    // Stop at any dynamic argument or control-flow boundary.
    private void lookup(LdcInsnNode literal) {
        if (!(literal.cst instanceof Type owner) || owner.getSort() != Type.OBJECT || !api(owner.getInternalName())
                || !(literal.getNext() instanceof LdcInsnNode method) || !(method.cst instanceof String name)) return;
        int count = index(method.getNext());
        if (count < 0 || !(method.getNext().getNext() instanceof TypeInsnNode array)
                || array.getOpcode() != Opcodes.ANEWARRAY || !array.desc.equals("java/lang/Class")) return;
        var args = new StringBuilder("(");
        var op = array.getNext();
        for (int i = 0; i < count; i++) {
            if (op == null || op.getOpcode() != Opcodes.DUP || index(op.getNext()) != i) return;
            op = op.getNext().getNext();
            if (!(op instanceof LdcInsnNode value) || !(value.cst instanceof Type type)) return;
            args.append(type.getDescriptor());
            op = op.getNext();
            if (op == null || op.getOpcode() != Opcodes.AASTORE) return;
            op = op.getNext();
        }
        if (!(op instanceof MethodInsnNode call) || !call.owner.equals("java/lang/Class")
                || !call.name.equals("getDeclaredMethod")
                || !call.desc.equals("(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;")) return;
        // getDeclaredMethod includes private methods and ignores return type, but never searches parents.
        String parameters = args.append(')').toString();
        String key = owner.getInternalName() + "." + name + parameters;
        var target = resolve(owner.getInternalName());
        if (reflective.add(key) && target != null && target.methods.stream()
                .noneMatch(m -> m.name.equals(name) && m.desc.startsWith(parameters))) missingReflective.add(key);
    }

    // @Mixin names are metadata. Neither LDC nor method and field references cover them.
    // Count unique Meteor target classes, including both class literals and string names.
    static void mixinTargets(List<AnnotationNode> annotations, java.util.function.Consumer<String> accept) {
        if (annotations == null) return;
        for (var annotation : annotations) {
            if (!annotation.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;") || annotation.values == null) continue;
            for (int i = 0; i < annotation.values.size(); i += 2) {
                var key = annotation.values.get(i);
                if (!"value".equals(key) && !"targets".equals(key)) continue;
                if (!(annotation.values.get(i + 1) instanceof List<?> targets)) continue;
                for (var target : targets) {
                    var name = target instanceof Type t ? t.getInternalName() : target.toString().replace('.', '/');
                    if (name.startsWith("meteordevelopment/meteorclient/")) accept.accept(name);
                }
            }
        }
    }

    private void inspectMixin(String name) {
        if (mixinTargets.add(name) && resolve(name) == null) missingTargets.add(name);
    }

    private void inspect(ClassNode addon) {
        mixinTargets(addon.visibleAnnotations, this::inspectMixin);
        mixinTargets(addon.invisibleAnnotations, this::inspectMixin);
        type(addon.superName);
        addon.interfaces.forEach(this::type);
        for (var f : addon.fields) descriptor(Type.getType(f.desc));
        for (var method : addon.methods) {
            descriptor(Type.getMethodType(method.desc));
            for (var op : method.instructions) {
                switch (op) {
                    case MethodInsnNode m -> member(m.owner, m.name, m.desc, m.getOpcode() == Opcodes.INVOKESTATIC);
                    case FieldInsnNode f -> member(f.owner, f.name, f.desc,
                            f.getOpcode() == Opcodes.GETSTATIC || f.getOpcode() == Opcodes.PUTSTATIC);
                    case InvokeDynamicInsnNode dyn -> {
                        descriptor(Type.getType(dyn.desc));
                        for (var arg : dyn.bsmArgs) constant(arg);
                    }
                    case TypeInsnNode t -> descriptor(Type.getObjectType(t.desc));
                    case MultiANewArrayInsnNode a -> descriptor(Type.getType(a.desc));
                    case LdcInsnNode ldc -> {
                        constant(ldc.cst);
                        lookup(ldc);
                    }
                    default -> {}
                }
            }
        }
    }

    public static void main(String[] args) throws Exception {
        boolean ok = true;
        for (var path : args) {
            var check = new LinkCheck();
            for (var type : Check.read(path)) check.inspect(type);
            System.out.printf("%s references=%d missingTypes=%d missingMembers=%d unresolvedMembers=%d mixinTargets=%d missingMixinTargets=%d reflectiveMethods=%d missingReflectiveMethods=%d%n",
                    Path.of(path).getFileName(), check.used.size(), check.absent.size(), check.missing.size(), check.unresolved.size(),
                    check.mixinTargets.size(), check.missingTargets.size(), check.reflective.size(), check.missingReflective.size());
            check.absent.forEach(name -> System.out.println("  type " + name));
            check.missing.forEach(name -> System.out.println("  member " + name));
            check.unresolved.forEach(name -> System.out.println("  unresolved " + name));
            check.missingTargets.forEach(name -> System.out.println("  mixin target " + name));
            check.missingReflective.forEach(name -> System.out.println("  reflective method " + name));
            if (!check.absent.isEmpty() || !check.missing.isEmpty() || !check.missingTargets.isEmpty()
                    || !check.missingReflective.isEmpty()) ok = false;
        }
        if (!ok) System.exit(1);
    }
}
