import java.util.*;
import java.util.jar.*;
import java.io.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import com.google.gson.JsonParser;
import meteordevelopment.meteorclient.renderer.Renderer2D;
import meteordevelopment.meteorclient.utils.render.color.Color;

class Check {
    private static final String EVENTS = "meteordevelopment/meteorclient/events/";

    /** A static hint only. This cannot detect additional events posted by another mod at runtime. */
    private static Set<String> eventSources(List<ClassNode> layer) {
        var created = new HashSet<String>();
        for (var c : layer) for (var m : c.methods) {
            if (c.name.startsWith(EVENTS)) continue;
            boolean posts = false;
            var candidates = new HashSet<String>();
            for (var instruction : m.instructions) {
                if (!(instruction instanceof MethodInsnNode call)) continue;
                if (call.owner.equals("meteordevelopment/orbit/IEventBus") && call.name.equals("post")) posts = true;
                if (call.owner.startsWith(EVENTS) && (call.name.equals("get") || call.name.equals("<init>")))
                    candidates.add(call.owner);
            }
            if (posts) created.addAll(candidates);
        }
        return created;
    }

    private static void eventCoverage(Set<String> created, List<ClassNode> addon, String jar) {
        var listeners = new TreeSet<String>();
        for (var c : addon) for (var m : c.methods) {
            if (m.visibleAnnotations == null || m.visibleAnnotations.stream()
                    .noneMatch(a -> a.desc.equals("Lmeteordevelopment/orbit/EventHandler;"))) continue;
            var args = Type.getArgumentTypes(m.desc);
            if (args.length == 1 && args[0].getSort() == Type.OBJECT && args[0].getInternalName().startsWith(EVENTS))
                listeners.add(args[0].getInternalName());
        }
        var missing = new TreeSet<>(listeners);
        missing.removeAll(created);
        System.out.printf("%s eventTypes=%d missingProducers=%d%n", jar, listeners.size(), missing.size());
        for (var listener : listeners)
            System.out.println("  " + (created.contains(listener) ? "+ " : "- ") + listener.substring(EVENTS.length()));
    }

    static List<ClassNode> read(String path) throws Exception {
        List<ClassNode> nodes = new ArrayList<>();
        try (var jar = new JarFile(path)) {
            for (var e : Collections.list(jar.entries())) {
                if (!e.getName().endsWith(".class")) continue;
                var node = new ClassNode();
                new ClassReader(jar.getInputStream(e)).accept(node, ClassReader.SKIP_DEBUG);
                nodes.add(node);
            }
        }
        return nodes;
    }

    public static void main(String[] args) throws Exception {
        try (var jar = new JarFile(args[0])) {
            var meta = JsonParser.parseReader(new InputStreamReader(jar.getInputStream(jar.getJarEntry("fabric.mod.json")))).getAsJsonObject();
            assert meta.get("version").getAsString().equals("26.3.2");
            assert meta.get("id").getAsString().equals("meteor-client");
            for (String file : List.of("LICENSE", "META-INF/LICENSE-Orbit-Starscript.txt", "META-INF/MCL.md"))
                assert jar.getJarEntry(file) != null && jar.getJarEntry(file).getSize() > 0 : file;
            assert jar.getJarEntry(meta.get("accessWidener").getAsString()) != null;
            assert jar.stream().noneMatch(entry -> entry.getName().startsWith("net/ccbluex/")
                    || entry.getName().startsWith("net/minecraft/")
                    || entry.getName().startsWith("com/mojang/")
                    || entry.getName().contains("discord-ipc-")
                    || entry.getName().equals("meteordevelopment/meteorcompat/Smoke.class"));
            for (var entry : meta.getAsJsonArray("jars"))
                assert jar.getJarEntry(entry.getAsJsonObject().get("file").getAsString()) != null;
            var mixins = JsonParser.parseReader(new InputStreamReader(jar.getInputStream(jar.getJarEntry("meteor-compat.mixins.json")))).getAsJsonObject();
            for (var entry : mixins.getAsJsonArray("client"))
                assert jar.getJarEntry("meteordevelopment/meteorcompat/mixin/"+entry.getAsString()+".class") != null;
        }
        var lookup = java.lang.invoke.MethodHandles.publicLookup();
        for (var returns : List.of(void.class, net.minecraft.world.InteractionResult.class)) {
            lookup.findStatic(meteordevelopment.meteorclient.utils.world.BlockUtils.class, "interact",
                    java.lang.invoke.MethodType.methodType(returns, net.minecraft.world.phys.BlockHitResult.class,
                            net.minecraft.world.InteractionHand.class, boolean.class));
        }
        var renderer = Renderer2D.COLOR;
        var color = new Color(255,128,0,255);
        renderer.begin();
        renderer.quad(2,4,5,6,color);
        renderer.line(0,0,4,5,color);
        renderer.triangle(0,0,1,2,3,4,color);
        var field = Renderer2D.class.getDeclaredField("batch");
        field.setAccessible(true);
        assert ((List<?>)field.get(renderer)).size() == 3;
        renderer.begin();
        assert ((List<?>)field.get(renderer)).isEmpty();
        var input = new meteordevelopment.meteorclient.utils.player.CustomPlayerInput();
        input.forward(true);
        input.jump(true);
        input.sprint(true);
        input.tick();
        assert input.hasForwardImpulse() && input.keyPresses.jump() && input.keyPresses.sprint();
        input.backward(true);
        input.tick();
        assert !input.hasForwardImpulse();
        input.stop();
        input.tick();
        assert input.keyPresses.equals(net.minecraft.world.entity.player.Input.EMPTY);
        assert input.getMoveVector().lengthSquared() == 0;
        Set<String> stubs = new TreeSet<>();
        var layer = read(args[0]);
        for (var c : layer) for (var m : c.methods) for (var i : m.instructions) {
            if (i instanceof MethodInsnNode call && call.owner.equals("net/ccbluex/discordipc/DiscordIpcClient"))
                assert call.name.equals("getState") : "Unexpected Discord IPC call " + call.name;
            if (i instanceof MethodInsnNode call && call.owner.equals("meteordevelopment/meteorcompat/StubLog"))
                stubs.add(c.name+"."+m.name+m.desc);
        }
        System.out.println("Methods calling StubLog: "+stubs.size());
        if (args.length == 1) stubs.forEach(System.out::println);
        var events = eventSources(layer);
        for (int a=1;a<args.length;a++) {
            Set<String> used = new TreeSet<>();
            var addon = read(args[a]);
            eventCoverage(events, addon, args[a]);
            for (var c : addon) for (var m : c.methods) for (var i : m.instructions) {
                if (i instanceof MethodInsnNode call) {
                    String key = call.owner+"."+call.name+call.desc;
                    if (stubs.contains(key)) used.add(key);
                } else if (i instanceof InvokeDynamicInsnNode dynamic) {
                    for (var arg : dynamic.bsmArgs) if (arg instanceof Handle handle)
                        checkHandle(handle, stubs, used);
                } else if (i instanceof LdcInsnNode ldc && ldc.cst instanceof Handle handle) {
                    checkHandle(handle, stubs, used);
                }
            }
            System.out.println(args[a]+" direct stub references: "+used.size());
            used.forEach(System.out::println);
        }
    }

    private static void checkHandle(Handle handle, Set<String> stubs, Set<String> used) {
        var key = handle.getOwner() + "." + handle.getName() + handle.getDesc();
        if (stubs.contains(key)) used.add(key);
    }
}
