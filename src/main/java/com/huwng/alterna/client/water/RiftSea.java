package com.huwng.alterna.client.water;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.worldgen.FungiteBay;
import com.huwng.alterna.worldgen.sea.SeaZone;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.joml.Vector3f;

/**
 * How murky the sea at the bottom of the rift is. All the numbers live here: how far one sees from
 * above and below the surface, and the colour everything fades to.
 */
@EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
public final class RiftSea {
    /** Height of the open water surface: a source block stands 8/9 high. */
    public static final float SURFACE = FungiteBay.WATER_Y + 8.0F / 9.0F;

    /** Down to this height the water is clear, below it the silt begins. */
    public static final float CLEAR_TO = -380.0F;
    /** Over this many blocks below that most of the clearness is lost. */
    public static final float MURK_FALLOFF = 35.0F;
    /** Sight of a diver in the clear water, and far down. */
    private static final float VIEW_CLEAR = 72.0F, VIEW_DEEP = 10.0F;
    /** What a block of the thickest silt, and one of clear water, takes from the light: for looking from one into the other. */
    public static final float SILT = 0.20F, HAZE = 0.010F;
    /** Depth at which the daylight in the water starts to die away, over how many blocks, and what is left of it. */
    private static final float LIGHT_FROM = 12.0F, LIGHT_FALLOFF = 50.0F, LIGHT_LEFT = 0.14F;

    /** Between these two heights what daylight is left dies away; without a lamp one sees nothing further down. */
    private static final float DARK_FROM = -365.0F, BLACK_Y = -420.0F;

    /** The water in full light, out at sea and in the Fungite Bay, and how much of that is left where it is bottomless. */
    private static final Vector3f OPEN = new Vector3f(0.060F, 0.315F, 0.430F), BAY = new Vector3f(0.080F, 0.345F, 0.385F);
    public static final float DEEP = 0.42F;

    /** The water under the ice of the Frostlace Shelf: how much of it is around the camera, how far one sees in it, near the surface and at the bottom. */
    private static float frost;
    private static final float FROST_VIEW = 46.0F, FROST_VIEW_DEEP = 40.0F, FROST_DEPTH = 45.0F, FROST_HAZE = 0.055F;
    private static final Vector3f FROST = new Vector3f(0.070F, 0.390F, 0.490F);

    private static float daylight = 0.5F, bay;

    /** The caves under the sea have clearer water of their own, and some a faint light. How much of it is around the camera, and that water. */
    private static final float CAVE_BLEND = 0.045F;
    private static float cave, caveView = 36.0F;
    /** How much of the light of the lit ones (the grotto, the volcano) is around the camera; the others are pitch dark but for what glows. */
    private static float caveLight;
    private static boolean hot;
    private static final Vector3f CAVE_COLOR = new Vector3f();
    /** How much further than usual the picture is drawn, see {@link #stretchView}. */
    private static float stretch = 1.0F;

    private RiftSea() {
    }

    /** True while the camera is under the surface of the rift sea. */
    public static boolean cameraInside() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level.dimension() != Level.OVERWORLD) return false;
        Camera camera = mc.gameRenderer.getMainCamera();
        return camera.getFluidInCamera() == FogType.WATER && camera.position().y < SURFACE;
    }

    /** How murky the water is at this height: 0 where it is clear, towards 1 far down. */
    public static float murk(double y) {
        return 1.0F - (float) Math.exp(-Math.max(0.0, CLEAR_TO - y) / MURK_FALLOFF);
    }

    /** How far a diver sees at this height. */
    public static float viewDistance(double y) {
        float open = Mth.lerp(murk(y), VIEW_CLEAR, VIEW_DEEP);
        float ice = Mth.lerp(Mth.clamp((SURFACE - (float) y) / FROST_DEPTH, 0.0F, 1.0F), FROST_VIEW, FROST_VIEW_DEEP);
        return Mth.lerp(cave, Mth.lerp(frost, open, ice), caveView) * stretch;
    }

    /** For lamps that can only light what is in the finished picture: leaves more of it to work with. */
    public static void stretchView(float times) {
        stretch = times;
    }

    /** What is left at this height of the light from above: 0 from BLACK_Y down. The Fungite Bay and some of the caves have a light of their own. */
    public static float lightLeft(double y) {
        float down = Mth.clamp((DARK_FROM - (float) y) / (DARK_FROM - BLACK_Y), 0.0F, 1.0F);
        return Mth.lerp(Math.max(bay * (1.0F - 0.30F * frost), caveLight), 1.0F - down * down * (3.0F - 2.0F * down), 1.0F);
    }

    /** How much of a shader pack's picture is taken away even right in front of a diver: packs have a light of their own. */
    public static float packDark(double y) {
        return 0.88F * (1.0F - lightLeft(y));
    }

    /** The least light on anything that floats in the water: next to nothing, unless a lamp needs to see it. */
    static float faintest() {
        return 0.03F + (stretch - 1.0F) * 0.13F;
    }

    /** What a block of clear water takes from the light, for looking into it from above. */
    public static float haze() {
        return Mth.lerp(frost, HAZE, FROST_HAZE);
    }

    /** The colour of the water around the camera in full light. */
    public static Vector3f hue() {
        return new Vector3f(OPEN).lerp(BAY, bay).lerp(FROST, frost);
    }

    /** How much light there is in the water at this height, 0..1. */
    public static float brightness(double y) {
        float depth = Math.max(0.0F, SURFACE - LIGHT_FROM - (float) y);
        float left = Mth.lerp((float) Math.exp(-depth / LIGHT_FALLOFF), LIGHT_LEFT, 1.0F);
        // under the ice there are lamps down to the floor
        return Mth.lerp(frost, left, Math.max(left, 0.90F)) * daylight * 0.9F * lightLeft(y);
    }

    /** What the water fades to around a diver at this height. */
    public static Vector3f colorInside(double y) {
        return hue().mul(brightness(y)).lerp(CAVE_COLOR, cave);
    }

    /** Sight in the water of a cave. */
    private static float caveView(SeaZone zone) {
        return switch (zone) {
            case JADE_GROTTO -> 64.0F;
            case EMBER_RIFT -> 60.0F;
            case FLOODED_TUNNELS -> 26.0F;
            default -> 40.0F;
        };
    }

    private static Vector3f caveColor(SeaZone zone) {
        return switch (zone) {
            case JADE_GROTTO -> new Vector3f(0.070F, 0.375F, 0.365F);
            case EMBER_RIFT -> new Vector3f(0.270F, 0.080F, 0.022F);
            case SMOKER_FIELDS -> new Vector3f(0.0030F, 0.0055F, 0.0100F);
            case LEVIATHAN_GRAVE -> new Vector3f(0.0012F, 0.0060F, 0.0105F);
            default -> new Vector3f(0.0010F, 0.0030F, 0.0045F);
        };
    }

    /** Whether the camera is in the hot water of the volcano, where no flakes of silt drift about. */
    public static boolean inHeat() {
        return hot;
    }

    /** Lets the water change little by little when the camera moves from one zone into the next. */
    private static void updateCave(ClientLevel level, BlockPos eye) {
        SeaZone zone = eye.getY() < FungiteBay.WATER_Y ? SeaZone.of(level.getNoiseBiome(eye.getX() >> 2, eye.getY() >> 2, eye.getZ() >> 2)) : null;
        boolean inside = zone != null && zone.isCave();
        hot = zone == SeaZone.EMBER_RIFT;
        if (inside) {
            float share = cave < 0.01F ? 1.0F : CAVE_BLEND;
            caveView += (caveView(zone) - caveView) * share;
            CAVE_COLOR.lerp(caveColor(zone), share);
        }
        cave += ((inside ? 1.0F : 0.0F) - cave) * CAVE_BLEND;
        caveLight += ((inside && zone.isLit() ? 1.0F : 0.0F) - caveLight) * CAVE_BLEND;
    }

    /** The Fungite Bay is part of the same sea but has a look of its own. */
    public static boolean inBay(Level level, BlockPos pos) {
        var biome = level.getNoiseBiome(pos.getX() >> 2, pos.getY() >> 2, pos.getZ() >> 2);
        return biome.is(FungiteBay.BIOME) || biome.is(com.huwng.alterna.worldgen.FrostlaceShelf.BIOME);
    }

    /** Follows the light that falls on the sea over the camera, so that the water is dark at night. */
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || mc.player.getY() > SURFACE + 64.0F) return;
        Camera camera = mc.gameRenderer.getMainCamera();
        BlockPos eye = camera.blockPosition();
        updateCave(level, eye);
        boolean ice = level.getNoiseBiome(eye.getX() >> 2, Math.max(eye.getY(), FungiteBay.WATER_Y - 40) >> 2, eye.getZ() >> 2).is(com.huwng.alterna.worldgen.FrostlaceShelf.BIOME);
        frost += ((ice ? 1.0F : 0.0F) - frost) * 0.05F;
        float sky = level.getBrightness(LightLayer.SKY, new BlockPos(eye.getX(), FungiteBay.WATER_Y + 1, eye.getZ())) / 15.0F;
        float day = camera.attributeProbe().getValue(EnvironmentAttributes.SKY_LIGHT_FACTOR, 1.0F);
        float ambient = ARGB.greenFloat(camera.attributeProbe().getValue(EnvironmentAttributes.AMBIENT_LIGHT_COLOR, 1.0F)) * 1.13F;
        float target = Mth.clamp(Math.max(sky * sky * day, ambient), 0.16F, 1.0F);
        target = Mth.lerp(frost, target, 0.80F); // lit through the ice, from lamps nobody sees
        daylight += (target - daylight) * 0.05F;
        bay += ((inBay(level, new BlockPos(eye.getX(), Math.min(eye.getY(), FungiteBay.WATER_Y), eye.getZ())) ? 1.0F : 0.0F) - bay) * 0.05F;
    }
}
