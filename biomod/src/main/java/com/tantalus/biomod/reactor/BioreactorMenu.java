package com.tantalus.biomod.reactor;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

import java.util.List;

public final class BioreactorMenu extends AbstractContainerMenu {
    private final BioreactorBlockEntity reactor;
    private final ContainerData data;
    private final Level level;

    public BioreactorMenu(int id, Inventory inventory, BioreactorBlockEntity reactor) {
        super(ReactorContent.MENU.get(), id);
        this.reactor = reactor;
        this.level = inventory.player.level();
        data = reactor == null ? new SimpleContainerData(5) : reactor.data;
        IItemHandler items = reactor == null ? new ItemStackHandler(BioreactorBlockEntity.SLOTS) : reactor.inventory();
        for (int i = 0; i < 6; i++) addSlot(new SlotItemHandler(items, i, 14 + i % 3 * 18, 102 + i / 3 * 18));
        addSlot(new SlotItemHandler(items, BioreactorBlockEntity.CATALYST, 94, 111));
        for (int i = 0; i < 4; i++) addSlot(new SlotItemHandler(items, BioreactorBlockEntity.FIRST_OUTPUT + i, 148 + i % 2 * 18, 102 + i / 2 * 18) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++)
            addSlot(new Slot(inventory, col + row * 9 + 9, 32 + col * 18, 158 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 32 + col * 18, 216));
        addDataSlots(data);
    }

    public BioreactionRecipe reaction() {
        List<BioreactionRecipe> all = ReactorContent.reactions(level);
        return all.isEmpty() ? null : all.get(Math.floorMod(data.get(0), all.size()));
    }
    public int index() { return data.get(0); }
    public int count() { return ReactorContent.reactions(level).size(); }
    public int atp() { return data.get(1); }
    public int progress() { return data.get(2); }
    public boolean enabled() { return data.get(3) != 0; }
    public BioreactorBlockEntity.Problem problem() {
        var all = BioreactorBlockEntity.Problem.values();
        return all[Math.floorMod(data.get(4), all.length)];
    }

    @Override public boolean clickMenuButton(Player player, int id) {
        if (reactor == null) return false;
        switch (id) {
            case 0 -> reactor.step(-1);
            case 1 -> reactor.step(1);
            case 2 -> reactor.toggle();
            default -> { return false; }
        }
        return true;
    }

    @Override public boolean stillValid(Player player) {
        return reactor == null || stillValid(ContainerLevelAccess.create(level, reactor.getBlockPos()), player, ReactorContent.BIOREACTOR.get());
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack source = slot.getItem(), copy = source.copy();
        int own = BioreactorBlockEntity.SLOTS;
        if (index < own) {
            if (!moveItemStackTo(source, own, own + 36, true)) return ItemStack.EMPTY;
        } else {
            BioreactionRecipe r = reaction();
            boolean catalyst = r != null && !r.catalyst().isEmpty() && r.catalyst().test(source) && !slots.get(BioreactorBlockEntity.CATALYST).hasItem();
            if (!(catalyst && moveItemStackTo(source, BioreactorBlockEntity.CATALYST, BioreactorBlockEntity.CATALYST + 1, false))
                    && !moveItemStackTo(source, 0, BioreactorBlockEntity.CATALYST, false)) return ItemStack.EMPTY;
        }
        if (source.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
        return copy;
    }
}
