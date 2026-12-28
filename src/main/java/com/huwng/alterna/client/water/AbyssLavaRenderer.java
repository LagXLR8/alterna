package com.huwng.alterna.client.water;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.block.fluid.ModFluids;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.fluid.CustomFluidRenderer;

/**
 * Draws Abyssal Lava. Its picture is eight blocks wide and high, every block shows the part of it that belongs to its
 * place; so plates of crust can be larger than a block. The top lies a little low, as with all liquids.
 */
@EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
public final class AbyssLavaRenderer implements CustomFluidRenderer {
    private static final int BRIGHT = 15728880;
    private static final float TOP = 0.9F;

    private AbyssLavaRenderer() {}

    @SubscribeEvent
    public static void onRegister(RegisterFluidModelsEvent event) {
        event.register(new FluidModel.Unbaked(new Material(Alterna.id("block/abyss_lava")), new Material(Alterna.id("block/abyss_lava_flow")), null,
                (net.neoforged.neoforge.client.fluid.FluidTintSource) null, new AbyssLavaRenderer()), ModFluids.ABYSS_LAVA);
    }

    private static boolean lava(BlockAndTintGetter level, BlockPos pos) {
        return level.getFluidState(pos).getType() == ModFluids.ABYSS_LAVA.get();
    }

    /** Height at a corner: up to the brim where lava comes down next to it. */
    private static float corner(BlockAndTintGetter level, BlockPos pos, int dx, int dz) {
        BlockPos up = pos.above();
        return lava(level, up.offset(dx, 0, 0)) || lava(level, up.offset(0, 0, dz)) || lava(level, up.offset(dx, 0, dz)) ? 1.0F : TOP;
    }

    @Override
    public boolean renderFluid(FluidRenderer renderer, FluidState fluid, BlockAndTintGetter level, BlockPos pos, FluidRenderer.Output output, BlockState state) {
        boolean covered = lava(level, pos.above());
        float nw = 1.0F, ne = 1.0F, sw = 1.0F, se = 1.0F;
        if (!covered) {
            nw = corner(level, pos, -1, -1);
            ne = corner(level, pos, 1, -1);
            sw = corner(level, pos, -1, 1);
            se = corner(level, pos, 1, 1);
        }
        FluidModel model = Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(fluid);
        TextureAtlasSprite still = model.stillMaterial().sprite(), flow = model.flowingMaterial().sprite();
        VertexConsumer out = output.getBuilder(model.layer());
        float x = pos.getX() & 15, y = pos.getY() & 15, z = pos.getZ() & 15;
        float u0 = (pos.getX() & 7) / 8.0F, v0 = (pos.getZ() & 7) / 8.0F, u1 = u0 + 0.125F, v1 = v0 + 0.125F;
        if (!covered) {
            vertex(out, still, x, y + nw, z, u0, v0, -1, 1.0F);
            vertex(out, still, x, y + sw, z + 1.0F, u0, v1, -1, 1.0F);
            vertex(out, still, x + 1.0F, y + se, z + 1.0F, u1, v1, -1, 1.0F);
            vertex(out, still, x + 1.0F, y + ne, z, u1, v0, -1, 1.0F);
        }
        if (open(level, pos, Direction.DOWN)) {
            vertex(out, still, x, y, z + 1.0F, u0, v1, 0xFFC0C0C0, -1.0F);
            vertex(out, still, x, y, z, u0, v0, 0xFFC0C0C0, -1.0F);
            vertex(out, still, x + 1.0F, y, z, u1, v0, 0xFFC0C0C0, -1.0F);
            vertex(out, still, x + 1.0F, y, z + 1.0F, u1, v1, 0xFFC0C0C0, -1.0F);
        }
        int up = 3 - (pos.getY() & 3); // the falls repeat after four
        if (open(level, pos, Direction.NORTH)) side(out, flow, x + 1.0F, z, ne, x, z, nw, y, pos.getX(), up);
        if (open(level, pos, Direction.SOUTH)) side(out, flow, x, z + 1.0F, sw, x + 1.0F, z + 1.0F, se, y, pos.getX(), up);
        if (open(level, pos, Direction.WEST)) side(out, flow, x, z, nw, x, z + 1.0F, sw, y, pos.getZ(), up);
        if (open(level, pos, Direction.EAST)) side(out, flow, x + 1.0F, z + 1.0F, se, x + 1.0F, z, ne, y, pos.getZ(), up);
        return true;
    }

    private static boolean open(BlockAndTintGetter level, BlockPos pos, Direction side) {
        BlockPos there = pos.relative(side);
        return !lava(level, there) && !level.getBlockState(there).isSolidRender();
    }

    /** From the top left corner to the top right one, as seen from outside. */
    private static void side(VertexConsumer out, TextureAtlasSprite s, float ax, float az, float ah, float bx, float bz, float bh, float y, int along, int up) {
        float u0 = (along & 3) / 4.0F, u1 = u0 + 0.25F, v = up / 4.0F;
        int shade = 0xFFE6E6E6;
        vertex(out, s, ax, y + ah, az, u0, v + (1.0F - ah) / 4.0F, shade, 1.0F);
        vertex(out, s, ax, y, az, u0, v + 0.25F, shade, 1.0F);
        vertex(out, s, bx, y, bz, u1, v + 0.25F, shade, 1.0F);
        vertex(out, s, bx, y + bh, bz, u1, v + (1.0F - bh) / 4.0F, shade, 1.0F);
    }

    private static void vertex(VertexConsumer out, TextureAtlasSprite s, float x, float y, float z, float u, float v, int color, float ny) {
        out.addVertex(x, y, z, color, s.getU(u), s.getV(v), OverlayTexture.NO_OVERLAY, BRIGHT, 0.0F, ny, 0.0F);
    }
}
