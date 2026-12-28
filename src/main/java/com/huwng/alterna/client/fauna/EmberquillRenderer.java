package com.huwng.alterna.client.fauna;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.client.ModModelLayers;
import com.huwng.alterna.entity.raptor.EmberquillEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;

public class EmberquillRenderer extends FaunaRenderer<EmberquillEntity, EmberquillRenderState, EmberquillModel> {
    private static final Identifier BABY = Alterna.id("textures/entity/emberquill/emberquill_baby.png");

    public EmberquillRenderer(EntityRendererProvider.Context context) {
        super(context, ModModelLayers.EMBERQUILL, EmberquillModel::new, "emberquill", 0.7F, 1.0F, false, false);
    }

    @Override
    public Identifier getTextureLocation(EmberquillRenderState state) {
        return state.isBaby ? BABY : super.getTextureLocation(state);
    }

    @Override
    public EmberquillRenderState createRenderState() {
        return new EmberquillRenderState();
    }

    @Override
    public void extractRenderState(EmberquillEntity e, EmberquillRenderState s, float partial) {
        super.extractRenderState(e, s, partial);
        s.leader = e.isLeader();
        s.ridden = e.isVehicle();
        var mc = net.minecraft.client.Minecraft.getInstance();
        s.ownView = s.ridden && mc.options.getCameraType().isFirstPerson() && mc.getCameraEntity() != null && mc.getCameraEntity().getVehicle() == e;
        s.mane = e.mane.get(partial);
        s.call = e.call.get(partial);
        s.crouch = e.crouch.get(partial);
        s.leap = e.leap.get(partial);
        s.bite = e.bite.get(partial);
        s.turn = e.turn.get(partial);
        s.sit = e.sit.get(partial);
        s.groundRight = e.groundRight.get(partial);
        s.groundLeft = e.groundLeft.get(partial);
    }

    @Override
    protected void scale(EmberquillRenderState s, PoseStack pose) {
        float k = s.isBaby ? EmberquillModel.BABY_SIZE : EmberquillModel.SIZE * (s.leader ? 1.1F : 1.0F);
        pose.scale(k, k, k);
    }
}
