package com.huwng.alterna.client.flashlight;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.Config;
import com.huwng.alterna.client.water.RiftSea;
import com.huwng.alterna.client.water.ShaderPacks;
import com.huwng.alterna.mixin.client.FlashlightLevelRendererAccessor;
import com.huwng.alterna.mixin.client.FlashlightViewAreaAccessor;
import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.DynamicUniforms;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.OutlineBufferSource;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.chunk.SectionMesh;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.BlockFeatureRenderer;
import net.minecraft.client.renderer.feature.CustomFeatureRenderer;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.feature.ModelPartFeatureRenderer;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.pipeline.PipelineModifier;
import net.neoforged.neoforge.client.pipeline.RegisterPipelineModifiersEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

/**
 * Draws the light of the flashlights that {@link Flashlights} found.
 *
 * Light is added where the game shades its surfaces, not on top of the finished picture: while a lamp
 * is lit nearby, the shaders for blocks, entities, items and particles are swapped for copies that add
 * it (a NeoForge pipeline modifier, so with no lamp about nothing changes). Before that, everything in
 * each beam is drawn once more from where its bulb is; whatever the bulb cannot see lies in shadow.
 * Last, the beam itself is laid over the picture, for the dust and murky water it runs through.
 *
 * Sodium and shader packs draw blocks their own way. With those the light goes over the finished
 * picture after all; with Sodium only entities throw shadows, with a shader pack nothing does.
 */
@EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
public final class FlashlightRenderer {
    private static final ResourceKey<PipelineModifier> LIT = ResourceKey.create(PipelineModifier.MODIFIERS_KEY, Alterna.id("flashlit"));
    private static final ResourceKey<PipelineModifier> CASTING = ResourceKey.create(PipelineModifier.MODIFIERS_KEY, Alterna.id("flashlight_casting"));
    private static final int INFO_SIZE;

    static {
        Std140SizeCalculator size = new Std140SizeCalculator().putVec4().putVec4().putVec4().putVec4();
        for (int i = 0; i < Flashlights.MAX; i++) {
            size.putMat4f();
            for (int k = 0; k < 8; k++) size.putVec4();
        }
        GlowLights.addSize(size);
        INFO_SIZE = size.get();
    }

    private static @Nullable RenderPipeline caster, tint, beam, composite, overlay;
    private static @Nullable MappableRingBuffer info;
    private static @Nullable GpuBuffer lightsBuffer;
    private static @Nullable TextureTarget atlas, half, scene;
    private static final ProjectionMatrixBuffer[] PROJECTIONS = new ProjectionMatrixBuffer[Flashlights.MAX];

    // entities are drawn into the shadow maps with a set of renderers of their own, so nothing gets mixed up
    private static final SubmitNodeStorage SUBMITS = new SubmitNodeStorage();
    private static final ModelFeatureRenderer MODELS = new ModelFeatureRenderer();
    private static final ModelPartFeatureRenderer MODEL_PARTS = new ModelPartFeatureRenderer();
    private static final ItemFeatureRenderer ITEMS = new ItemFeatureRenderer();
    private static final BlockFeatureRenderer BLOCKS = new BlockFeatureRenderer();
    private static final CustomFeatureRenderer CUSTOM = new CustomFeatureRenderer();
    private static MultiBufferSource.@Nullable BufferSource buffers, unused;
    private static @Nullable OutlineBufferSource unusedOutline;

    /** Set when the game's own block shaders are not in use, and swapping them would do nothing. */
    private static final boolean FOREIGN_BLOCKS = ModList.get().isLoaded("sodium");

    private static final Flashlight NONE = new Flashlight();
    private static boolean ready, pushed, overlaid;

    private FlashlightRenderer() {
    }

    @SubscribeEvent
    public static void onRegisterPipelines(RegisterRenderPipelinesEvent event) {
        RenderPipeline.Builder terrain = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
                .withUniform("Projection", UniformType.UNIFORM_BUFFER)
                .withUniform("ChunkSection", UniformType.UNIFORM_BUFFER)
                .withSampler("Sampler0")
                .withVertexFormat(DefaultVertexFormat.BLOCK, VertexFormat.Mode.QUADS)
                .withVertexShader(Alterna.id("core/flashlight_caster"))
                .withFragmentShader(Alterna.id("core/flashlight_caster"))
                .withCull(false);
        caster = terrain.withLocation(Alterna.id("pipeline/flashlight_caster"))
                .withColorTargetState(new ColorTargetState(Optional.empty(), ColorTargetState.WRITE_NONE))
                .withDepthStencilState(DepthStencilState.DEFAULT)
                .build();
        event.registerPipeline(caster);
        tint = caster.toBuilder().withLocation(Alterna.id("pipeline/flashlight_tint"))
                .withShaderDefine("FLASHLIGHT_TINT")
                .withColorTargetState(new ColorTargetState(new BlendFunction(SourceFactor.DST_COLOR, DestFactor.ZERO)))
                .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
                .build();
        event.registerPipeline(tint);
        beam = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
                .withLocation(Alterna.id("pipeline/flashlight_beam"))
                .withVertexShader(Alterna.id("core/flashlight_beam"))
                .withFragmentShader(Alterna.id("core/flashlight_beam"))
                .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
                .withUniform("FlashlightInfo", UniformType.UNIFORM_BUFFER)
                .withSampler("DepthSampler").withSampler("FlashlightShadow").withSampler("FlashlightTint")
                .withCull(false)
                .build();
        event.registerPipeline(beam);
        composite = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
                .withLocation(Alterna.id("pipeline/flashlight_beam_composite"))
                .withVertexShader("core/screenquad")
                .withFragmentShader(Alterna.id("core/flashlight_beam_composite"))
                .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
                .withSampler("BeamSampler").withSampler("DepthSampler")
                .withColorTargetState(new ColorTargetState(new BlendFunction(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_COLOR, SourceFactor.ZERO, DestFactor.ONE)))
                .withCull(false)
                .build();
        event.registerPipeline(composite);
        overlay = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
                .withLocation(Alterna.id("pipeline/flashlight_overlay"))
                .withVertexShader(Alterna.id("core/rift_fog"))
                .withFragmentShader(Alterna.id("core/flashlight_overlay"))
                .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
                .withUniform("FlashlightInfo", UniformType.UNIFORM_BUFFER)
                .withSampler("SceneSampler").withSampler("DepthSampler").withSampler("FlashlightShadow").withSampler("FlashlightTint").withSampler("GlowSeen")
                .withCull(false)
                .build();
        event.registerPipeline(overlay);
    }

    @SubscribeEvent
    public static void onRegisterModifiers(RegisterPipelineModifiersEvent event) {
        event.register(LIT, FlashlightRenderer::lit);
        // only the depth counts, so names over heads and the like leave no trace
        event.register(CASTING, (pipeline, name) -> pipeline.toBuilder().withLocation(name)
                .withColorTargetState(new ColorTargetState(Optional.empty(), ColorTargetState.WRITE_NONE)).build());
    }

    private static RenderPipeline lit(RenderPipeline pipeline, Identifier name) {
        Identifier shader = pipeline.getFragmentShader();
        if (!shader.getNamespace().equals("minecraft") || !shader.equals(pipeline.getVertexShader())) return pipeline;
        String kind = switch (shader.getPath()) {
            case "core/terrain" -> "terrain";
            case "core/entity" -> pipeline.getShaderDefines().flags().contains("EMISSIVE") ? null : "entity";
            case "core/item" -> "item";
            case "core/block" -> "block";
            case "core/particle" -> "particle";
            default -> null;
        };
        if (kind == null) return pipeline;
        RenderPipeline.Builder builder = pipeline.toBuilder().withLocation(name)
                .withVertexShader(Alterna.id("core/flashlit_" + kind))
                .withFragmentShader(Alterna.id("core/flashlit_" + kind))
                .withUniform("FlashlightInfo", UniformType.UNIFORM_BUFFER)
                .withSampler("FlashlightShadow").withSampler("FlashlightTint").withSampler("GlowSeen");
        if (pipeline == RenderPipelines.TRANSLUCENT_TERRAIN) builder.withShaderDefine("FLASHLIGHT_WATER");
        return builder.build();
    }

    /** Called with everything for the frame collected and nothing of the world drawn yet. */
    public static void begin(LevelRenderer levelRenderer, GpuBufferSlice fog) {
        ready = false;
        List<Flashlight> lights = Flashlights.shining();
        if (lights.isEmpty() && !GlowLights.any()) return;
        overlaid = FOREIGN_BLOCKS || ShaderPacks.active();
        Minecraft mc = Minecraft.getInstance();
        LevelRenderState state = mc.gameRenderer.getGameRenderState().levelRenderState;
        Vec3 eye = state.cameraRenderState.pos;
        // a shader pack would draw the shadow maps its own way too, and into its own pictures
        int resolution = lights.isEmpty() || ShaderPacks.active() ? 0 : Config.FLASHLIGHT_SHADOWS.get().resolution;
        prepareAtlas(Math.max(resolution, 1));
        place(lights, eye, resolution);
        if (resolution > 0) {
            RenderSystem.setShaderFog(fog);
            mc.gameRenderer.getLighting().setupFor(Lighting.Entry.LEVEL);
            drawBlocks(mc, (FlashlightLevelRendererAccessor) levelRenderer, lights, eye);
            drawEntities(mc, state, lights, eye);
        }
        writeInfo(mc, lights, eye, resolution);
        ready = true;
        if (overlaid) return;
        RenderSystem.pushPipelineModifier(LIT);
        pushed = true;
    }

    public static void end() {
        if (!pushed) return;
        pushed = false;
        RenderSystem.popPipelineModifier();
    }

    /** Whatever is drawn while the shaders are swapped needs the lights bound. Harmless where it does not. */
    public static void bind(RenderPass pass) {
        if (pushed) bindLights(pass);
    }

    private static void bindLights(RenderPass pass) {
        pass.setUniform("FlashlightInfo", lightsBuffer);
        pass.bindTexture("FlashlightShadow", atlas.getDepthTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
        pass.bindTexture("FlashlightTint", atlas.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
        pass.bindTexture("GlowSeen", GlowLights.view(atlas.getColorTextureView()), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
    }

    private static void prepareAtlas(int resolution) {
        if (atlas == null) atlas = new TextureTarget("Flashlight Shadows", resolution, resolution, true);
        else if (atlas.width != resolution) atlas.resize(resolution, resolution);
        RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(atlas.getColorTexture(), -1, atlas.getDepthTexture(), 1.0);
    }

    /** One lamp gets the whole shadow map, more share it. */
    private static void place(List<Flashlight> lights, Vec3 eye, int resolution) {
        int perRow = lights.size() > 1 ? 2 : 1;
        for (int i = 0; i < lights.size(); i++) {
            Flashlight light = lights.get(i);
            light.tileSize = Math.max(resolution, 1) / perRow;
            light.tileX = i % perRow * light.tileSize;
            light.tileY = i / perRow * light.tileSize;
            Vector3f up = new Vector3f(light.side).cross(light.direction);
            light.view.setLookAlong(light.direction, up)
                    .translate((float) (eye.x - light.x), (float) (eye.y - light.y), (float) (eye.z - light.z));
            float scale = 1.0F / perRow;
            float offsetX = (i % perRow * 2 + 1) * scale - 1.0F, offsetY = (i / perRow * 2 + 1) * scale - 1.0F;
            light.projection.identity().m00(scale).m11(scale).m30(offsetX).m31(offsetY)
                    .mul(new Matrix4f().setPerspective(2.0F * (float) Math.atan(Flashlight.SPREAD * 1.02F), 1.0F, Flashlight.NEAR, Flashlight.RANGE));
            light.toShadow.translation(0.5F, 0.5F, 0.5F).scale(0.5F).mul(light.projection).mul(light.view);
        }
    }

    private static void drawBlocks(Minecraft mc, FlashlightLevelRendererAccessor renderer, List<Flashlight> lights, Vec3 eye) {
        ViewArea area = renderer.alterna$viewArea();
        SectionRenderDispatcher dispatcher = renderer.alterna$sectionRenderDispatcher();
        if (area == null || dispatcher == null) return;
        var blockAtlas = mc.getTextureManager().getTexture(TextureAtlas.LOCATION_BLOCKS).getTextureView();
        int atlasWidth = blockAtlas.getWidth(0), atlasHeight = blockAtlas.getHeight(0);
        dispatcher.lock();
        try {
            for (int i = 0; i < lights.size(); i++) {
                Flashlight light = lights.get(i);
                List<RenderPass.Draw<GpuBufferSlice[]>> solid = new ArrayList<>(), seeThrough = new ArrayList<>();
                List<DynamicUniforms.ChunkSectionInfo> sections = new ArrayList<>();
                int mostIndices = 0;
                int reach = Mth.ceil(Flashlight.RANGE / 16.0F);
                int cx = SectionPos.blockToSectionCoord(light.x), cy = SectionPos.blockToSectionCoord(light.y), cz = SectionPos.blockToSectionCoord(light.z);
                for (int sx = cx - reach; sx <= cx + reach; sx++) {
                    for (int sy = cy - reach; sy <= cy + reach; sy++) {
                        for (int sz = cz - reach; sz <= cz + reach; sz++) {
                            if (!light.reaches(sx * 16 + 8, sy * 16 + 8, sz * 16 + 8, 13.9)) continue;
                            SectionRenderDispatcher.RenderSection section = ((FlashlightViewAreaAccessor) area).alterna$section(SectionPos.asLong(sx, sy, sz));
                            if (section == null) continue;
                            SectionMesh mesh = section.getSectionMesh();
                            int index = -1;
                            for (ChunkSectionLayer layer : ChunkSectionLayer.values()) {
                                SectionMesh.SectionDraw draw = mesh.getSectionDraw(layer);
                                SectionRenderDispatcher.RenderSectionBufferSlice slice = dispatcher.getRenderSectionSlice(mesh, layer);
                                if (slice == null || draw == null || draw.hasCustomIndexBuffer() && slice.indexBuffer() == null) continue;
                                if (index < 0) {
                                    index = sections.size();
                                    BlockPos origin = section.getRenderOrigin();
                                    sections.add(new DynamicUniforms.ChunkSectionInfo(light.view, origin.getX(), origin.getY(), origin.getZ(), 1.0F, atlasWidth, atlasHeight));
                                }
                                GpuBuffer indexBuffer = null;
                                VertexFormat.IndexType indexType = null;
                                int firstIndex = 0;
                                if (draw.hasCustomIndexBuffer()) {
                                    indexBuffer = slice.indexBuffer();
                                    indexType = draw.indexType();
                                    firstIndex = (int) (slice.indexBufferOffset() / indexType.bytes);
                                } else mostIndices = Math.max(mostIndices, draw.indexCount());
                                int which = index;
                                (layer == ChunkSectionLayer.TRANSLUCENT ? seeThrough : solid).add(new RenderPass.Draw<>(0, slice.vertexBuffer(), indexBuffer, indexType,
                                        firstIndex, draw.indexCount(), (int) (slice.vertexBufferOffset() / layer.vertexFormat().getVertexSize()),
                                        (infos, uploader) -> uploader.upload("ChunkSection", infos[which])));
                            }
                        }
                    }
                }
                if (sections.isEmpty()) continue;
                GpuBufferSlice[] infos = RenderSystem.getDynamicUniforms().writeChunkSections(sections.toArray(new DynamicUniforms.ChunkSectionInfo[0]));
                RenderSystem.AutoStorageIndexBuffer sequence = RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS);
                GpuBuffer indices = mostIndices == 0 ? null : sequence.getBuffer(mostIndices);
                VertexFormat.IndexType type = mostIndices == 0 ? null : sequence.type();
                GpuBufferSlice projection = projection(i, light);
                try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Flashlight Blocks",
                        atlas.getColorTextureView(), OptionalInt.empty(), atlas.getDepthTextureView(), OptionalDouble.empty())) {
                    RenderSystem.bindDefaultUniforms(pass);
                    pass.setUniform("Projection", projection);
                    pass.enableScissor(light.tileX, light.tileY, light.tileSize, light.tileSize);
                    pass.bindTexture("Sampler0", blockAtlas, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                    if (!solid.isEmpty()) {
                        pass.setPipeline(caster);
                        pass.drawMultipleIndexed(solid, indices, type, List.of("ChunkSection"), infos);
                    }
                    if (!seeThrough.isEmpty()) {
                        pass.setPipeline(tint);
                        pass.drawMultipleIndexed(seeThrough, indices, type, List.of("ChunkSection"), infos);
                    }
                }
            }
        } finally {
            dispatcher.unlock();
        }
    }

    private static GpuBufferSlice projection(int i, Flashlight light) {
        if (PROJECTIONS[i] == null) PROJECTIONS[i] = new ProjectionMatrixBuffer("alterna flashlight " + i);
        return PROJECTIONS[i].getBuffer(light.projection);
    }

    private static void drawEntities(Minecraft mc, LevelRenderState state, List<Flashlight> lights, Vec3 eye) {
        if (buffers == null) {
            buffers = MultiBufferSource.immediate(new ByteBufferBuilder(1 << 18));
            unused = MultiBufferSource.immediate(new ByteBufferBuilder(1 << 8));
            unusedOutline = new OutlineBufferSource();
        }
        PoseStack pose = new PoseStack();
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        RenderSystem.backupProjectionMatrix();
        RenderSystem.outputColorTextureOverride = atlas.getColorTextureView();
        RenderSystem.outputDepthTextureOverride = atlas.getDepthTextureView();
        RenderSystem.pushPipelineModifier(CASTING);
        modelView.pushMatrix();
        try {
            for (int i = 0; i < lights.size(); i++) {
                Flashlight light = lights.get(i);
                boolean any = false;
                for (EntityRenderState entity : state.entityRenderStates) any |= submit(mc, state, light, entity, eye, pose);
                for (EntityRenderState entity : Flashlights.hiddenCasters()) any |= submit(mc, state, light, entity, eye, pose);
                for (BlockEntityRenderState block : state.blockEntityRenderStates) {
                    BlockPos pos = block.blockPos;
                    if (!light.reaches(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 1.5)) continue;
                    pose.pushPose();
                    pose.translate(pos.getX() - eye.x, pos.getY() - eye.y, pos.getZ() - eye.z);
                    var cracks = block.breakProgress;
                    block.breakProgress = null;
                    mc.getBlockEntityRenderDispatcher().submit(block, pose, SUBMITS, state.cameraRenderState);
                    block.breakProgress = cracks;
                    pose.popPose();
                    any = true;
                }
                if (!any) continue;
                modelView.set(light.view);
                RenderSystem.setProjectionMatrix(projection(i, light), ProjectionType.PERSPECTIVE);
                RenderSystem.enableScissorForRenderTypeDraws(light.tileX, light.tileY, light.tileSize, light.tileSize);
                var models = mc.getModelManager().getBlockStateModelSet();
                var options = mc.gameRenderer.getGameRenderState().optionsRenderState;
                for (SubmitNodeCollection collection : SUBMITS.getSubmitsPerOrder().values()) {
                    MODELS.renderSolid(collection, buffers, unusedOutline, unused);
                    // players among others: see-through as far as the game knows, but hardly ever in fact
                    MODELS.renderTranslucent(collection, buffers, unusedOutline, unused);
                    MODEL_PARTS.renderSolid(collection, buffers, unusedOutline, unused);
                    ITEMS.renderSolid(collection, buffers, unusedOutline);
                    BLOCKS.renderSolid(collection, buffers, models, unusedOutline, options);
                    CUSTOM.renderSolid(collection, buffers);
                }
                buffers.endBatch();
                SUBMITS.clear();
            }
        } finally {
            SUBMITS.clear();
            SUBMITS.endFrame();
            modelView.popMatrix();
            RenderSystem.disableScissorForRenderTypeDraws();
            RenderSystem.popPipelineModifier();
            RenderSystem.outputColorTextureOverride = null;
            RenderSystem.outputDepthTextureOverride = null;
            RenderSystem.restoreProjectionMatrix();
        }
    }

    private static boolean submit(Minecraft mc, LevelRenderState state, Flashlight light, EntityRenderState entity, Vec3 eye, PoseStack pose) {
        double dx = entity.x - light.holderX, dy = entity.y - light.holderY, dz = entity.z - light.holderZ;
        if (entity.isInvisible || dx * dx + dy * dy + dz * dz < 1.0e-5) return false;
        double middle = entity.y + entity.boundingBoxHeight * 0.5;
        if (!light.reaches(entity.x, middle, entity.z, Math.max(entity.boundingBoxHeight, entity.boundingBoxWidth) * 0.8 + 1.0)) return false;
        int outline = entity.outlineColor;
        entity.outlineColor = 0;
        mc.getEntityRenderDispatcher().submit(entity, state.cameraRenderState, entity.x - eye.x, entity.y - eye.y, entity.z - eye.z, pose, SUBMITS);
        entity.outlineColor = outline;
        return true;
    }

    /** How much further than the fog allows things stay visible when a lamp shines on them. */
    private static final float REACH = 2.6F;
    /** Light left in the finished picture for the overlay to go by, and what the lightmap made of it. */
    private static final float KEPT = 0.04F;
    private static float added, swallowed, stretched = 1.0F;

    /**
     * The lightmap calls this where the sea takes the last daylight away. The overlay cannot light what
     * is pure black in the picture, so with a lamp on it gets a faint even light, which it then takes
     * off again wherever the lamp does not shine.
     */
    public static float keepLight(float ambient, float lightLeft, float brightness) {
        float need = FOREIGN_BLOCKS || ShaderPacks.active() ? (1.0F - lightLeft) * Math.max(Flashlights.brightest(), GlowLights.brightest()) : 0.0F;
        stretched = Mth.lerp(need, 1.0F, REACH);
        RiftSea.stretchView(stretched);
        float kept = Math.max(ambient, KEPT * need);
        // A shader pack has its own idea of how dark it is, and RiftSeaRenderer darkens its picture. With
        // a lamp on that has to wait until the overlay has seen what there is to light.
        swallowed = ShaderPacks.active() ? 0.88F * need : 0.0F;
        added = ShaderPacks.active() ? 0.0F : onScreen(kept, brightness) - onScreen(ambient, brightness);
        return kept;
    }

    public static float darkLeftToOverlay() {
        return swallowed;
    }

    /** The end of lightmap.fsh. */
    private static float onScreen(float light, float brightness) {
        float dark = 1.0F - light;
        return Mth.lerp(brightness, light, 1.0F - dark * dark * dark * dark);
    }

    private static void writeInfo(Minecraft mc, List<Flashlight> lights, Vec3 eye, int resolution) {
        if (info == null) info = new MappableRingBuffer(() -> "Flashlight Info", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_MAP_WRITE, INFO_SIZE);
        info.rotate();
        lightsBuffer = info.currentBuffer();
        FogType around = mc.gameRenderer.getMainCamera().getFluidInCamera();
        boolean water = around == FogType.WATER;
        // deep down the rift sea is full of silt, other water only a little cloudy
        float murk = water ? RiftSea.cameraInside() ? Mth.lerp(RiftSea.murk(eye.y), 0.12F, 0.22F) : 0.12F : 0.009F;
        try (GpuBuffer.MappedView view = RenderSystem.getDevice().createCommandEncoder().mapBuffer(lightsBuffer, false, true)) {
            Std140Builder out = Std140Builder.intoBuffer(view.data());
            out.putVec4(lights.size(), Flashlight.NEAR, Flashlight.RANGE, lights.isEmpty() ? 1.0F : lights.get(0).tileSize);
            // water swallows red first
            out.putVec4(water ? 0.120F : 0.0F, water ? 0.036F : 0.0F, water ? 0.013F : 0.0F, murk);
            float seconds = (mc.level.getGameTime() % 24000L + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false)) / 20.0F;
            out.putVec4((float) Mth.positiveModulo(eye.x, 1024.0), (float) Mth.positiveModulo(eye.y, 1024.0), (float) Mth.positiveModulo(eye.z, 1024.0), seconds);
            out.putVec4(added, REACH / stretched, 1.0F - swallowed, 0.0F);
            float atlasSize = Math.max(resolution, 1);
            for (int i = 0; i < Flashlights.MAX; i++) {
                Flashlight light = lights.isEmpty() ? NONE : lights.get(Math.min(i, lights.size() - 1));
                float power = Mth.lerp(light.wet, Flashlight.POWER, Flashlight.WET_POWER) * light.exposure * light.glow;
                // a filament that is only half hot is redder
                float red = Mth.lerp(light.wet, Flashlight.RED, Flashlight.WET_RED);
                float green = Mth.lerp(light.wet, Flashlight.GREEN, Flashlight.WET_GREEN) * Mth.lerp(light.glow, 0.35F, 1.0F);
                float blue = Mth.lerp(light.wet, Flashlight.BLUE, Flashlight.WET_BLUE) * light.glow;
                out.putMat4f(light.toShadow);
                out.putVec4((float) (light.x - eye.x), (float) (light.y - eye.y), (float) (light.z - eye.z), Flashlight.RANGE);
                out.putVec4(light.direction.x, light.direction.y, light.direction.z, Flashlight.SPREAD);
                out.putVec4(light.side.x, light.side.y, light.side.z, resolution > 0 ? 1.0F : 0.0F);
                out.putVec4(red * power, green * power, blue * power, 1.0F);
                float inset = 1.5F;
                out.putVec4((light.tileX + inset) / atlasSize, (light.tileY + inset) / atlasSize,
                        (light.tileX + light.tileSize - inset) / atlasSize, (light.tileY + light.tileSize - inset) / atlasSize);
                out.putVec4((float) (light.bounceX - eye.x), (float) (light.bounceY - eye.y), (float) (light.bounceZ - eye.z), light.bounceRadius);
                out.putVec4(light.bounceNormal.x, light.bounceNormal.y, light.bounceNormal.z, 0.0F);
                out.putVec4(light.bounceColor.x * red * power, light.bounceColor.y * green * power, light.bounceColor.z * blue * power, 0.0F);
            }
            GlowLights.write(out, eye);
        }
    }

    @SubscribeEvent
    public static void onAfterLevel(RenderLevelStageEvent.AfterLevel event) {
        if (!ready) return;
        ready = false;
        if (overlaid) drawOverlay(event.getModelViewMatrix());
        if (Config.FLASHLIGHT_BEAM.get() && !Flashlights.shining().isEmpty()) drawBeam(event.getModelViewMatrix());
    }

    private static void drawOverlay(Matrix4fc modelView) {
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        if (scene == null) scene = new TextureTarget("Flashlight Scene", main.width, main.height, false);
        else if (scene.width != main.width || scene.height != main.height) scene.resize(main.width, main.height);
        RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(main.getColorTexture(), scene.getColorTexture(), 0, 0, 0, 0, 0, main.width, main.height);
        var nearest = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
        var transforms = RenderSystem.getDynamicUniforms().writeTransform(new Matrix4f(modelView), new Vector4f(1.0F), new Vector3f(), new Matrix4f());
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Flashlight Overlay", main.getColorTextureView(), OptionalInt.empty())) {
            pass.setPipeline(overlay);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("DynamicTransforms", transforms);
            bindLights(pass);
            pass.bindTexture("SceneSampler", scene.getColorTextureView(), nearest);
            pass.bindTexture("DepthSampler", main.getDepthTextureView(), nearest);
            pass.draw(0, 3);
        }
    }

    private static void drawBeam(Matrix4fc modelView) {
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        int width = Math.max((main.width + 1) / 2, 1), height = Math.max((main.height + 1) / 2, 1);
        if (half == null) half = new TextureTarget("Flashlight Beam", width, height, false);
        else if (half.width != width || half.height != height) half.resize(width, height);
        var depth = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
        var transforms = RenderSystem.getDynamicUniforms().writeTransform(new Matrix4f(modelView), new Vector4f(1.0F), new Vector3f(), new Matrix4f());
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Flashlight Beam", half.getColorTextureView(), OptionalInt.of(0))) {
            pass.setPipeline(beam);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("DynamicTransforms", transforms);
            bindLights(pass);
            pass.bindTexture("DepthSampler", main.getDepthTextureView(), depth);
            pass.draw(0, 3);
        }
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Flashlight Beam Composite", main.getColorTextureView(), OptionalInt.empty())) {
            pass.setPipeline(composite);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("DynamicTransforms", transforms);
            pass.bindTexture("BeamSampler", half.getColorTextureView(), depth);
            pass.bindTexture("DepthSampler", main.getDepthTextureView(), depth);
            pass.draw(0, 3);
        }
    }
}
