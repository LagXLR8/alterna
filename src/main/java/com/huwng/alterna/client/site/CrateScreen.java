package com.huwng.alterna.client.site;

import com.huwng.alterna.site.crate.CrateMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** The screen of a small chest, with only as many slots in its row as the box has. */
final class CrateScreen extends AbstractContainerScreen<CrateMenu> {
    private static final Identifier CHEST = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png"), SLOT = Identifier.withDefaultNamespace("container/slot");

    CrateScreen(CrateMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 132);
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial) {
        super.extractBackground(graphics, mouseX, mouseY, partial);
        int x = (this.width - this.imageWidth) / 2, y = (this.height - this.imageHeight) / 2;
        graphics.blit(RenderPipelines.GUI_TEXTURED, CHEST, x, y, 0.0F, 0.0F, this.imageWidth, 35, 256, 256);
        graphics.blit(RenderPipelines.GUI_TEXTURED, CHEST, x, y + 35, 0.0F, 126.0F, this.imageWidth, 96, 256, 256);
        if (this.menu.size == 9) return;
        graphics.fill(x + 7, y + 17, x + 169, y + 35, 0xFFC6C6C6);
        for (int i = 0; i < this.menu.size; i++) graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT, x + this.menu.left() - 1 + i * 18, y + 17, 18, 18);
    }
}
