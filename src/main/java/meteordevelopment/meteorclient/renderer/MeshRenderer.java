package meteordevelopment.meteorclient.renderer;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/** Submit Meteor UI meshes to Minecraft's GUI extraction pass. Only the main GUI target is supported. */
public final class MeshRenderer {
    private MeshBuilder mesh;
    private RenderPipeline pipeline;
    private Map<String, GpuBufferSlice> uniforms;
    private String samplerName;
    private GpuTextureView texture;
    private GpuSampler sampler;
    private boolean textured;
    private boolean ended;

    private MeshRenderer() {}

    public static MeshRenderer begin() { return new MeshRenderer(); }

    public MeshRenderer attachments(RenderTarget target) {
        if (target != Minecraft.getInstance().gameRenderer.mainRenderTarget())
            throw new UnsupportedOperationException("Off-screen Meteor render targets");
        return this;
    }

    public MeshRenderer pipeline(RenderPipeline pipeline) {
        this.pipeline = pipeline;
        textured = MeshBuilder.usesTexture(pipeline);
        return this;
    }

    public MeshRenderer mesh(MeshBuilder mesh) {
        this.mesh = Objects.requireNonNull(mesh, "mesh");
        return this;
    }

    public MeshRenderer sampler(String name, GpuTextureView texture, GpuSampler sampler) {
        if (this.texture != null && this.texture != texture)
            throw new UnsupportedOperationException("More than one Meteor GUI sampler");
        this.samplerName = name;
        this.texture = Objects.requireNonNull(texture, "texture");
        this.sampler = Objects.requireNonNull(sampler, "sampler");
        return this;
    }

    public MeshRenderer uniform(String name, GpuBufferSlice slice) {
        if (uniforms == null) uniforms = new HashMap<>();
        uniforms.put(name, Objects.requireNonNull(slice, "slice"));
        return this;
    }

    public void end() {
        if (ended || mesh == null) throw new IllegalStateException("Expected one GUI mesh");
        ended = true;
        if (MeteorRenderPipelines.registered(pipeline)) {
            // An attribute named Texture may carry local coordinates. The shader layout
            // determines which samplers are actually required.
            GuiMeshPass.submit(pipeline, mesh.takeBatch(), uniforms == null ? Map.of() : Map.copyOf(uniforms),
                    samplerName, texture, sampler);
            return;
        }
        if (uniforms != null && uniforms.keySet().stream().anyMatch(name -> !"MeshData".equals(name)))
            throw new UnsupportedOperationException("Custom uniforms require a registered Meteor pipeline");
        if (textured && texture == null) throw new IllegalStateException("Missing texture for GUI mesh");
        mesh.submit(texture, sampler);
    }
}
