package meteordevelopment.meteorclient.renderer;

import meteordevelopment.meteorclient.utils.render.color.Color;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;

import java.util.ArrayList;
import java.util.List;

/**
 * Vertex recorder for add-ons that build meshes by hand. Instead of uploading buffers it forwards
 * finished triangles and lines to the owning {@link Renderer3D}, which draws them with LiquidBounce.
 */
public class MeshBuilder {
    public double alpha = 1;

    private final Renderer3D owner;
    private Renderer2D gui;
    private boolean textured, positionSet;
    private float u,v;
    private final List<Renderer2D.Point> points = new ArrayList<>();

    MeshBuilder(Renderer2D gui, boolean textured) {
        this.owner = null;
        this.gui = gui;
        this.textured = textured;
    }
    private final List<double[]> verts = new ArrayList<>();
    private final List<Integer> argb = new ArrayList<>();
    private double x, y, z;
    private int color = 0xFFFFFFFF;
    private boolean building;
    private boolean standalone;
    private boolean customPipeline;

    /** Standalone 2D meshes use the current Minecraft overlay context. */
    public MeshBuilder(RenderPipeline pipeline) {
        this(new Renderer2D(usesTexture(pipeline)), usesTexture(pipeline));
        standalone = true;
        customPipeline = MeteorRenderPipelines.registered(pipeline);
    }

    static boolean usesTexture(RenderPipeline pipeline) {
        return pipeline.getVertexFormatBindings().stream()
                .anyMatch(v -> v != null && (v.contains("UV0") || v.contains("Texture")));
    }

    List<Renderer2D.Point[]> takeBatch() {
        if (gui == null || !standalone) throw new IllegalStateException("Expected a standalone UI mesh");
        building = false;
        return gui.takeBatch();
    }

    void submit(com.mojang.renderpearl.api.textures.GpuTextureView texture,
                com.mojang.renderpearl.api.textures.GpuSampler sampler) {
        if (gui == null) throw new IllegalStateException("Expected a UI mesh");
        building = false;
        gui.render("u_Texture", texture, sampler);
    }

    MeshBuilder(Renderer3D owner) { this.owner = owner; }

    public void begin() {
        if (standalone) gui.begin();
        building = true;
        positionSet = false;
        points.clear();
        verts.clear();
        argb.clear();
    }

    public MeshBuilder vec3(double x, double y, double z) { this.x = x; this.y = y; this.z = z; return this; }

    public MeshBuilder vec2(double x, double y) {
        if (textured && positionSet) { u = (float)x; v = (float)y; return this; }
        positionSet = true;
        this.x = x; this.y = y; this.z = 0; return this; }

    public MeshBuilder color(Color c) {
        color = c == null ? 0xFFFFFFFF : (int) (c.a * alpha) << 24 | c.r << 16 | c.g << 8 | c.b;
        return this;
    }

    public int next() {
        if (gui != null) {
            points.add(new Renderer2D.Point((float)x, (float)y, u,v,color));
            positionSet = false;
            return points.size()-1;
        }
        verts.add(new double[]{x, y, z});
        argb.add(color);
        return verts.size() - 1;
    }

    public void line(int a, int b) {
        if (gui != null) {
            var start = points.get(a);
            var stop = points.get(b);
            float dx = stop.x()-start.x(), dy = stop.y()-start.y();
            float len = (float)Math.hypot(dx,dy);
            if (len == 0) return;
            float x = -dy/(2*len), y = dx/(2*len);
            gui.submit(start.offset(x,y),stop.offset(x,y),stop.offset(-x,-y),start.offset(-x,-y));
            return;
        }
        double[] p = verts.get(a), q = verts.get(b);
        owner.lineArgb(p[0], p[1], p[2], q[0], q[1], q[2], argb.get(a));
    }

    public void triangle(int a, int b, int c) {
        if (gui != null) { gui.submit(points.get(a),points.get(b),points.get(c),points.get(c)); return; }
        owner.triangleArgb(verts.get(a), verts.get(b), verts.get(c), argb.get(a));
    }

    public void quad(int a, int b, int c, int d) {
        if (gui != null) { gui.submit(points.get(a),points.get(b),points.get(c),points.get(d)); return; }
        triangle(a, b, c);
        triangle(a, c, d);
    }

    public void ensureQuadCapacity() {}

    public void ensureTriCapacity() {}

    public void ensureLineCapacity() {}

    public void ensureCapacity(int vertexCount, int indexCount) {}

    public void end() {
        if (!building) return;
        building = false;
        if (standalone && !textured && !customPipeline) gui.render();
    }

    public boolean isBuilding() { return building; }
}
