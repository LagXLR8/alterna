package com.huwng.alterna.client.fauna;

import com.huwng.alterna.client.ModModelLayers;
import com.huwng.alterna.entity.ant.HoneypotAntEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public class HoneypotAntRenderer extends FaunaRenderer<HoneypotAntEntity, HoneypotAntRenderState, HoneypotAntModel> {
    public HoneypotAntRenderer(EntityRendererProvider.Context context) {
        super(context, ModModelLayers.HONEYPOT_ANT, HoneypotAntModel::new, "honeypot_ant", 0.6F, 0.75F, true, true);
    }

    @Override
    public HoneypotAntRenderState createRenderState() {
        return new HoneypotAntRenderState();
    }

    @Override
    public void extractRenderState(HoneypotAntEntity e, HoneypotAntRenderState s, float partial) {
        super.extractRenderState(e, s, partial);
        s.honey = e.honeyAnim.get(partial);
        s.bite = e.biteAnim.get(partial);
        s.sip = e.sipAnim.get(partial);
    }
}
