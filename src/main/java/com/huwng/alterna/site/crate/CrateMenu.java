package com.huwng.alterna.site.crate;

import com.huwng.alterna.site.Site;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** One row, as long as the box has room for. */
public class CrateMenu extends AbstractContainerMenu {
    public final int size;
    private final Container box;

    public CrateMenu(int id, Inventory inventory, int size) {
        this(id, inventory, new SimpleContainer(CrateEntity.SLOTS), Math.clamp(size, 1, CrateEntity.SLOTS));
    }

    public CrateMenu(int id, Inventory inventory, Container box, int size) {
        super(Site.CRATE_MENU.get(), id);
        this.box = box;
        this.size = size;
        box.startOpen(inventory.player);
        for (int i = 0; i < size; i++) {
            this.addSlot(new Slot(box, i, this.left() + i * 18, 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return this.container.canPlaceItem(this.getContainerSlot(), stack);
                }
            });
        }
        this.addStandardInventorySlots(inventory, 8, 49);
    }

    /** Where the first one is, so that the row sits in the middle. */
    public int left() {
        return 8 + (CrateEntity.SLOTS - this.size) * 9;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.box.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), before = stack.copy();
        if (index < this.size ? !this.moveItemStackTo(stack, this.size, this.slots.size(), true) : !this.moveItemStackTo(stack, 0, this.size, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return before;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.box.stopOpen(player);
    }
}
