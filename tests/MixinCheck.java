import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;

import java.nio.file.Path;
import java.util.*;

/**
 * Diagnostics only. Compare literal Meteor mixin selectors against untransformed bytecode.
 * Optional integrations, plugin decisions, mapping changes and injection order need Fabric.
 */
final class MixinCheck {
    private final List<String> warnings = new ArrayList<>();
    private int checks;

    private static List<AnnotationNode> all(List<AnnotationNode> visible, List<AnnotationNode> invisible) {
        var result = new ArrayList<AnnotationNode>();
        if (visible != null) result.addAll(visible);
        if (invisible != null) result.addAll(invisible);
        return result;
    }

    private static Object value(AnnotationNode annotation, String key) {
        if (annotation.values != null)
            for (int i = 0; i < annotation.values.size(); i += 2)
                if (key.equals(annotation.values.get(i))) return annotation.values.get(i + 1);
        return null;
    }

    private static List<?> entries(Object value) {
        if (value instanceof List<?> values) return values;
        return value == null ? List.of() : List.of(value);
    }

    private static boolean hasInstruction(MethodNode method, String selector) {
        for (var op : method.instructions) {
            if (op instanceof MethodInsnNode m && selector.equals("L" + m.owner + ";" + m.name + m.desc)) return true;
            if (op instanceof FieldInsnNode f && selector.equals("L" + f.owner + ";" + f.name + ":" + f.desc)) return true;
        }
        return false;
    }

    private void check(boolean match, String source, String selector) {
        checks++;
        if (!match) warnings.add("  " + source + " / " + selector);
    }

    private void inspect(ClassNode mixin, ClassNode target) {
        // LinkCheck already reports missing targets separately.
        if (target == null) return;
        String source = mixin.name.substring(mixin.name.lastIndexOf('/') + 1) + " -> " + target.name;
        for (var field : mixin.fields) {
            for (var a : all(field.visibleAnnotations, field.invisibleAnnotations)) {
                if (a.desc.endsWith("/Shadow;"))
                    check(target.fields.stream().anyMatch(f -> f.name.equals(field.name) && f.desc.equals(field.desc)),
                            source, "shadow " + field.name + ":" + field.desc);
            }
        }
        for (var method : mixin.methods) {
            for (var a : all(method.visibleAnnotations, method.invisibleAnnotations)) {
                if (a.desc.endsWith("/Accessor;")) {
                    String accessor = (String) value(a, "value");
                    if (accessor == null || accessor.isBlank()) {
                        String suffix = method.name.replaceFirst("^.*(?:get|is|set)(?=[A-Z])", "");
                        accessor = Character.toLowerCase(suffix.charAt(0)) + suffix.substring(1);
                    }
                    String name = accessor;
                    var type = Type.getReturnType(method.desc);
                    String desc = (type == Type.VOID_TYPE ? Type.getArgumentTypes(method.desc)[0] : type).getDescriptor();
                    check(target.fields.stream().anyMatch(f -> f.name.equals(name) && f.desc.equals(desc)),
                            source, "accessor " + name + ":" + desc);
                    continue;
                }
                var selectors = entries(value(a, "method"));
                if (a.desc.endsWith("/Shadow;") || a.desc.endsWith("/Overwrite;"))
                    selectors = List.of(method.name + method.desc);
                for (var entry : selectors) {
                    if (!(entry instanceof String raw)) continue;
                    String spec = raw.replaceFirst("^L[^;]+;", "").replaceFirst("[*]$", "");
                    var methods = target.methods.stream()
                            .filter(m -> spec.equals(m.name) || spec.equals(m.name + m.desc)).toList();
                    check(!methods.isEmpty(), source, "method " + spec);
                    if (methods.isEmpty()) continue;
                    for (var item : entries(value(a, "at"))) {
                        if (!(item instanceof AnnotationNode at)) continue;
                        if (!Set.of("INVOKE", "FIELD").contains(String.valueOf(value(at, "value")))) continue;
                        if (!(value(at, "target") instanceof String literal) || !literal.startsWith("L")) continue;
                        check(methods.stream().anyMatch(m -> hasInstruction(m, literal)), source, spec + " @ " + literal);
                    }
                }
            }
        }
    }

    public static void main(String[] args) throws Exception {
        var api = new HashMap<String, ClassNode>();
        for (var type : Check.read(args[0])) api.put(type.name, type);
        for (int i = 1; i < args.length; i++) {
            var audit = new MixinCheck();
            for (var type : Check.read(args[i])) {
                LinkCheck.mixinTargets(all(type.visibleAnnotations, type.invisibleAnnotations),
                        name -> audit.inspect(type, api.get(name)));
            }
            System.out.printf("%s selectors=%d unmatched=%d%n", Path.of(args[i]).getFileName(), audit.checks, audit.warnings.size());
            audit.warnings.forEach(System.out::println);
        }
    }
}
