package com.huwng.alterna.client.site;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DynamicBlockStateModel;
import net.neoforged.neoforge.client.model.block.CustomUnbakedBlockStateModel;
import org.jspecify.annotations.Nullable;

/** A block model whose texture is a cutting from a picture four blocks wide and high, so that one block goes on where the last one ended. */
final class WideModel implements DynamicBlockStateModel {
    private static final int ACROSS = 4;

    /** In the block state file: an ordinary variant, and the big picture. It replaces the texture of the same name without "_wide". */
    record Unbaked(Variant variant, Identifier wide) implements CustomUnbakedBlockStateModel {
        static final MapCodec<Unbaked> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Variant.MAP_CODEC.forGetter(Unbaked::variant), Identifier.CODEC.fieldOf("wide").forGetter(Unbaked::wide)).apply(i, Unbaked::new));

        @Override
        public MapCodec<? extends CustomUnbakedBlockStateModel> codec() {
            return CODEC;
        }

        @Override
        public BlockStateModel bake(ModelBaker baker) {
            Material.Baked picture = baker.materials().get(new Material(this.wide), () -> "alterna wide model " + this.wide);
            return new WideModel(this.variant.bake(baker), picture.sprite(), this.wide.withPath(path -> path.substring(0, path.length() - "_wide".length())));
        }

        @Override
        public void resolveDependencies(Resolver resolver) {
            this.variant.resolveDependencies(resolver);
        }
    }

    private final BlockStateModelPart plain;
    private final TextureAtlasSprite picture;
    private final Identifier instead;
    private final @Nullable BlockStateModelPart[] parts = new BlockStateModelPart[ACROSS * ACROSS * ACROSS];

    private WideModel(BlockStateModelPart plain, TextureAtlasSprite picture, Identifier instead) {
        this.plain = plain;
        this.picture = picture;
        this.instead = instead;
    }

    private static int index(BlockPos pos) {
        return (Math.floorMod(pos.getY(), ACROSS) * ACROSS + Math.floorMod(pos.getZ(), ACROSS)) * ACROSS + Math.floorMod(pos.getX(), ACROSS);
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> out) {
        int index = index(pos);
        BlockStateModelPart part = this.parts[index];
        // made twice at worst, by two threads at once, and then alike
        if (part == null) this.parts[index] = part = this.cut(index % ACROSS, index / (ACROSS * ACROSS), index / ACROSS % ACROSS);
        out.add(part);
    }

    private BlockStateModelPart cut(int x, int y, int z) {
        QuadCollection.Builder quads = new QuadCollection.Builder();
        for (BakedQuad quad : this.plain.getQuads(null)) quads.addUnculledFace(this.cut(quad, x, y, z));
        for (Direction side : Direction.values()) for (BakedQuad quad : this.plain.getQuads(side)) quads.addCulledFace(side, this.cut(quad, x, y, z));
        return new SimpleModelWrapper(quads.build(), this.plain.useAmbientOcclusion(), this.plain.particleMaterial());
    }

    private BakedQuad cut(BakedQuad quad, int x, int y, int z) {
        BakedQuad.MaterialInfo info = quad.materialInfo();
        if (!info.sprite().contents().name().equals(this.instead)) return quad;
        int last = ACROSS - 1;
        int across = switch (quad.direction()) {
            case NORTH -> last - x;
            case EAST -> last - z;
            case WEST -> z;
            default -> x;
        };
        int down = switch (quad.direction()) {
            case UP -> z;
            case DOWN -> last - z;
            default -> last - y;
        };
        long[] uv = new long[4];
        TextureAtlasSprite from = info.sprite();
        for (int i = 0; i < 4; i++) {
            float u = (UVPair.unpackU(quad.packedUV(i)) - from.getU0()) / (from.getU1() - from.getU0()), v = (UVPair.unpackV(quad.packedUV(i)) - from.getV0()) / (from.getV1() - from.getV0());
            uv[i] = UVPair.pack(this.picture.getU((across + u) / ACROSS), this.picture.getV((down + v) / ACROSS));
        }
        BakedQuad.MaterialInfo wide = new BakedQuad.MaterialInfo(this.picture, info.layer(), info.itemRenderType(), info.tintIndex(), info.shade(), info.lightEmission(), info.ambientOcclusion());
        return new BakedQuad(quad.position0(), quad.position1(), quad.position2(), quad.position3(), uv[0], uv[1], uv[2], uv[3], quad.direction(), wide, quad.bakedNormals(), quad.bakedColors());
    }

    @Override
    public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
        record Key(WideModel model, int index) {
        }
        return new Key(this, index(pos));
    }

    @Override
    public Material.Baked particleMaterial() {
        return this.plain.particleMaterial();
    }

    @Override
    public int materialFlags() {
        return this.plain.materialFlags();
    }
}
