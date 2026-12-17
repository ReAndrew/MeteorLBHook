package meteordevelopment.meteorclient.renderer;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.pipeline.*;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import meteordevelopment.meteorcompat.BugNotifier;
import net.ccbluex.liquidbounce.render.mesh.MeshDraw;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.DynamicGpuDataStorage;
import net.minecraft.client.renderer.DynamicGpuDataStorageMapped;
import net.minecraft.client.renderer.Projection;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;

/** Only for add-on shaders that cannot be expressed by the standard GUI texture and color passes. */
public final class GuiMeshPass {
    private static final ArrayDeque<Draw> pending = new ArrayDeque<>();
    private static DynamicGpuDataStorage<Matrices> matrices;

    private GuiMeshPass() {}

    private record Matrices(float width, float height, Matrix4f pose) implements DynamicGpuDataStorage.DynamicGpuData {
        @Override public void write(ByteBuffer buffer) {
            var projection = new Projection();
            projection.setupOrtho(-10, 100, width, height, true);
            Std140Builder.intoBuffer(buffer).putMat4f(projection.getMatrix(new Matrix4f())).putMat4f(pose);
        }
    }

    static void submit(RenderPipeline pipeline, List<Renderer2D.Point[]> faces, Map<String, GpuBufferSlice> uniforms,
                       String samplerName, GpuTextureView texture, GpuSampler sampler) {
        if (faces.isEmpty()) return;
        var format = pipeline.getVertexFormatBinding(0);
        if (pipeline.getPrimitiveTopology() != PrimitiveTopology.TRIANGLES ||
                (format != MeteorVertexFormats.POS2_TEXTURE_COLOR && format != MeteorVertexFormats.POS2_COLOR
                        && format != MeteorVertexFormats.POS2))
            throw new UnsupportedOperationException("Unsupported Meteor GUI vertex layout " + pipeline.getLocation());
        boolean needsMatrices = false;
        for (var group : pipeline.getBindGroupLayouts()) for (var input : group.uniforms()) {
            if (input.type() == UniformType.UNIFORM_BUFFER && "MeshData".equals(input.name()))
                needsMatrices = !uniforms.containsKey("MeshData");
            boolean found = switch (input.type()) {
                case COMBINED_IMAGE_SAMPLER -> texture != null && input.name().equals(samplerName);
                case UNIFORM_BUFFER -> "MeshData".equals(input.name()) || uniforms.containsKey(input.name());
                default -> false;
            };
            if (!found) throw new IllegalStateException("Missing binding " + input.name() + " for " + pipeline.getLocation());
        }
        var graphics = Renderer2D.graphics;
        var pose = needsMatrices ? new Matrix4f() : null;
        if (graphics != null && needsMatrices) {
            var p = graphics.pose();
            pose.m00(p.m00()).m01(p.m01()).m10(p.m10()).m11(p.m11()).m30(p.m20()).m31(p.m21());
        }
        var draw = new Draw(pipeline, faces, uniforms, samplerName, texture, sampler, pose,
                graphics == null ? null : graphics.scissorStack.peek());
        // The world still has to be rendered during GUI extraction. Capture the batch now
        // because the add-on can begin a new mesh before the current method returns.
        if (graphics == null) draw.render();
        else pending.addLast(draw);
    }

    private record Draw(RenderPipeline pipeline, List<Renderer2D.Point[]> faces, Map<String, GpuBufferSlice> uniforms,
                        String samplerName, GpuTextureView texture, GpuSampler sampler, Matrix4f pose, ScreenRectangle clip) {
        private void render() {
            var mc = Minecraft.getInstance();
            var target = mc.gameRenderer.mainRenderTarget();
            int scale = mc.getWindow().getGuiScale();
            if (clip != null && (clip.width() <= 0 || clip.height() <= 0)) return;
            var compiled = RenderSystem.getCompiledPipeline(pipeline);
            var format = pipeline.getVertexFormatBinding(0);
            int stride = format.getVertexSize();
            int size = Math.multiplyExact(faces.size(), 6 * stride);
            GpuBufferSlice vertices;
            int count;
            try (var stack = MemoryStack.stackPush()) {
                // Most add-on calls submit one rectangle. Avoid a native allocation per rectangle.
                var bytes = size <= 4096 ? stack.malloc(size) : MemoryUtil.memAlloc(size);
                try {
                    for (var face : faces) {
                        put(bytes, face[0]); put(bytes, face[1]); put(bytes, face[2]);
                        if (face[2] != face[3]) {
                            put(bytes, face[0]); put(bytes, face[2]); put(bytes, face[3]);
                        }
                    }
                    count = bytes.position() / stride;
                    vertices = MeshDraw.DefaultUploader.upload(format, bytes.flip());
                } finally { if (size > 4096) MemoryUtil.memFree(bytes); }
            }

            GpuBufferSlice transform = null;
            if (pose != null) {
                if (matrices == null) matrices = new DynamicGpuDataStorageMapped<>("MCL GUI", 128, GpuBuffer.USAGE_UNIFORM, 16);
                transform = matrices.writeData(new Matrices((float) target.width / scale, (float) target.height / scale, pose));
            }
            var encoder = RenderSystem.getDevice().createCommandEncoder();
            var color = target.getColorTextureView();
            try (var pass = pipeline.wantsDepthTexture()
                    ? encoder.createRenderPass(() -> "MCL GUI", color, Optional.empty(), target.getDepthTextureView(), OptionalDouble.empty())
                    : encoder.createRenderPass(() -> "MCL GUI", color, Optional.empty())) {
                pass.setPipeline(compiled);
                if (transform != null) pass.setUniform("MeshData", transform);
                uniforms.forEach(pass::setUniform);
                if (texture != null) pass.setUniform(samplerName, texture, sampler);
                if (clip != null) {
                    int x = Math.max(0, clip.left() * scale), top = Math.max(0, clip.top() * scale);
                    int right = Math.min(target.width, clip.right() * scale), bottom = Math.min(target.height, clip.bottom() * scale);
                    if (right <= x || bottom <= top) return;
                    pass.enableScissor(x, target.height - bottom, right - x, bottom - top);
                }
                pass.setVertexBuffer(0, vertices);
                pass.draw(count, 1, 0, 0);
            }
        }

        private void put(ByteBuffer out, Renderer2D.Point p) {
            var format = pipeline.getVertexFormatBinding(0);
            out.putFloat(p.x()).putFloat(p.y());
            if (format == MeteorVertexFormats.POS2_TEXTURE_COLOR) out.putFloat(p.u()).putFloat(p.v());
            if (format != MeteorVertexFormats.POS2) {
                int c = p.color();
                out.put((byte) (c >> 16)).put((byte) (c >> 8)).put((byte) c).put((byte) (c >> 24));
            }
        }
    }

    public static void flush() {
        while (!pending.isEmpty()) {
            var draw = pending.removeFirst();
            try { draw.render(); }
            catch (Exception | LinkageError error) { BugNotifier.report("GUI / " + draw.pipeline.getLocation(), error); }
        }
        if (matrices != null) matrices.endFrame();
    }

    public static void close() {
        pending.clear();
        if (matrices != null) {
            matrices.close();
            matrices = null;
        }
    }
}
