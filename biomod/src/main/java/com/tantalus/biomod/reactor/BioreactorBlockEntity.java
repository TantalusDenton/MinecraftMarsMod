package com.tantalus.biomod.reactor;

import com.tantalus.biomod.cell.CellBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;

import java.util.ArrayList;
import java.util.List;

/** Runs one selected bioreaction at a time. Its only energy store is ATP. */
public final class BioreactorBlockEntity extends BlockEntity implements MenuProvider {
    public static final int CATALYST = 6, FIRST_OUTPUT = 7, SLOTS = 11, ATP_MAX = 1000;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOTS) {
        @Override protected void onContentsChanged(int slot) { setChanged(); }
    };
    /** Hoppers may fill feeds and the catalyst and may only take products. */
    private final LazyOptional<IItemHandler> automation = LazyOptional.of(() -> new IItemHandler() {
        @Override public int getSlots() { return SLOTS; }
        @Override public ItemStack getStackInSlot(int slot) { return inventory.getStackInSlot(slot); }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return isItemValid(slot, stack) ? inventory.insertItem(slot, stack, simulate) : stack;
        }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot >= FIRST_OUTPUT ? inventory.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }
        @Override public int getSlotLimit(int slot) { return inventory.getSlotLimit(slot); }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return slot < CATALYST; }
    });

    private ResourceLocation selected;
    private int atp, progress;
    private boolean enabled, paid;

    public final ContainerData data = new ContainerData() {
        @Override public int get(int i) {
            return switch (i) {
                case 0 -> selectedIndex();
                case 1 -> atp;
                case 2 -> progress;
                case 3 -> enabled ? 1 : 0;
                default -> problem().ordinal();
            };
        }
        @Override public void set(int i, int value) {}
        @Override public int getCount() { return 5; }
    };

    /** Why the selected reaction is not running, shown in the menu. */
    public enum Problem { NONE, FEED, CATALYST, ATP, ATP_FULL, LIGHT, AIR, OUTPUT }

    public BioreactorBlockEntity(BlockPos pos, BlockState state) { super(ReactorContent.ENTITY.get(), pos, state); }

    public ItemStackHandler inventory() { return inventory; }
    public int atp() { return atp; }
    public void setAtp(int n) { atp = Math.max(0, Math.min(ATP_MAX, n)); setChanged(); }
    public boolean enabled() { return enabled; }

    public BioreactionRecipe reaction() {
        if (level == null) return null;
        List<BioreactionRecipe> all = ReactorContent.reactions(level);
        for (BioreactionRecipe r : all) if (r.getId().equals(selected)) return r;
        return all.isEmpty() ? null : all.get(0);
    }

    private int selectedIndex() { return level == null ? 0 : Math.max(0, ReactorContent.reactions(level).indexOf(reaction())); }

    public void select(int index) {
        List<BioreactionRecipe> all = ReactorContent.reactions(level);
        if (all.isEmpty() || paid) return;
        selected = all.get(Math.floorMod(index, all.size())).getId();
        enabled = false;
        setChanged();
    }

    public void step(int delta) { select(selectedIndex() + delta); }

    public boolean select(ResourceLocation id) {
        List<BioreactionRecipe> all = ReactorContent.reactions(level);
        for (int i = 0; i < all.size(); i++) if (all.get(i).getId().equals(id)) { select(i); return id.equals(selected); }
        return false;
    }

    public void toggle() { enabled = !enabled; setChanged(); }

    private int[] plan(BioreactionRecipe r) {
        int[] used = new int[BioreactionRecipe.INPUTS];
        for (var feed : r.feeds()) {
            int left = feed.count();
            for (int i = 0; i < used.length && left > 0; i++) {
                ItemStack stack = inventory.getStackInSlot(i);
                if (!feed.ingredient().test(stack)) continue;
                int n = Math.min(left, stack.getCount() - used[i]);
                used[i] += n;
                left -= n;
            }
            if (left > 0) return null;
        }
        return used;
    }

    public Problem problem() {
        BioreactionRecipe r = reaction();
        if (r == null) return Problem.FEED;
        if (!r.catalyst().isEmpty() && !r.catalyst().test(inventory.getStackInSlot(CATALYST))) return Problem.CATALYST;
        if (r.light() && brightness() < 9) return Problem.LIGHT;
        if (r.aerated() && !touchesAir()) return Problem.AIR;
        if (paid) return Problem.NONE;
        if (plan(r) == null) return Problem.FEED;
        if (atp + r.atp() < 0) return Problem.ATP;
        if (atp + r.atp() > ATP_MAX) return Problem.ATP_FULL;
        return Problem.NONE;
    }

    private int brightness() {
        int best = 0;
        for (Direction d : Direction.values()) best = Math.max(best, level.getMaxLocalRawBrightness(worldPosition.relative(d)));
        return best;
    }

    private boolean touchesAir() {
        for (Direction d : Direction.values()) if (level.getBlockState(worldPosition.relative(d)).isAir()) return true;
        return false;
    }

    public void tick() {
        if (level == null) return;
        if (level.getGameTime() % 20 == 0) collectAtp();
        boolean running = false;
        if (enabled && problem() == Problem.NONE) {
            BioreactionRecipe r = reaction();
            if (!paid) start(r);
            running = true;
            if (progress < r.ticks()) progress++;
            if (progress >= r.ticks()) running = finish(r);
            setChanged();
        }
        if (getBlockState().getValue(BioreactorBlock.RUNNING) != running)
            level.setBlock(worldPosition, getBlockState().setValue(BioreactorBlock.RUNNING, running), 3);
    }

    private final List<ItemStack> returned = new ArrayList<>();

    private void start(BioreactionRecipe r) {
        int[] used = plan(r);
        for (int i = 0; i < used.length; i++) {
            if (used[i] == 0) continue;
            ItemStack taken = inventory.extractItem(i, used[i], false);
            if (taken.hasCraftingRemainingItem()) returned.add(ItemHandlerHelper.copyStackWithSize(taken.getCraftingRemainingItem(), taken.getCount()));
        }
        if (r.atp() < 0) atp += r.atp();
        paid = true;
        progress = 0;
    }

    /** Delivers products, or waits without losing them while the outputs are full. */
    private boolean finish(BioreactionRecipe r) {
        ItemStackHandler trial = new ItemStackHandler(BioreactionRecipe.OUTPUTS);
        for (int i = 0; i < trial.getSlots(); i++) trial.setStackInSlot(i, inventory.getStackInSlot(FIRST_OUTPUT + i).copy());
        List<ItemStack> products = new ArrayList<>(r.results());
        // A gas that leaves in a bucket uses the bucket that came in.
        for (ItemStack container : returned) {
            int filled = r.results().stream().filter(s -> s.getCraftingRemainingItem().is(container.getItem())).mapToInt(ItemStack::getCount).sum();
            if (container.getCount() > filled) products.add(ItemHandlerHelper.copyStackWithSize(container, container.getCount() - filled));
        }
        for (ItemStack product : products) if (!ItemHandlerHelper.insertItemStacked(trial, product.copy(), false).isEmpty()) return false;
        for (int i = 0; i < trial.getSlots(); i++) inventory.setStackInSlot(FIRST_OUTPUT + i, trial.getStackInSlot(i));
        if (r.atp() > 0) atp = Math.min(ATP_MAX, atp + r.atp());
        ItemStack catalyst = inventory.getStackInSlot(CATALYST);
        // Catalysts are not consumed, but enzyme molecules slowly wear out.
        if (catalyst.isDamageableItem() && catalyst.hurt(1, level.random, null)) inventory.setStackInSlot(CATALYST, ItemStack.EMPTY);
        returned.clear();
        paid = false;
        progress = 0;
        return true;
    }

    /** Neighbouring living cells and mitochondria share surplus ATP. */
    private void collectAtp() {
        for (Direction d : Direction.values()) {
            if (atp >= ATP_MAX || !(level.getBlockEntity(worldPosition.relative(d)) instanceof CellBlockEntity cell)) continue;
            int n = Math.min(10, Math.min(ATP_MAX - atp, cell.atp() - 40));
            if (n > 0 && cell.spendAtp(n)) setAtp(atp + n);
        }
    }

    @Override public Component getDisplayName() { return Component.translatable("block.biomod.bioreactor"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) { return new BioreactorMenu(id, inventory, this); }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Inventory", inventory.serializeNBT());
        if (selected != null) tag.putString("Reaction", selected.toString());
        tag.putInt("ATP", atp);
        tag.putInt("Progress", progress);
        tag.putBoolean("Enabled", enabled);
        tag.putBoolean("Paid", paid);
        var list = new net.minecraft.nbt.ListTag();
        returned.forEach(s -> list.add(s.save(new CompoundTag())));
        tag.put("Returned", list);
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        CompoundTag items = tag.getCompound("Inventory").copy();
        items.putInt("Size", SLOTS);
        inventory.deserializeNBT(items);
        selected = tag.contains("Reaction") ? ResourceLocation.tryParse(tag.getString("Reaction")) : null;
        atp = Math.max(0, Math.min(ATP_MAX, tag.getInt("ATP")));
        progress = tag.getInt("Progress");
        enabled = tag.getBoolean("Enabled");
        paid = tag.getBoolean("Paid");
        returned.clear();
        tag.getList("Returned", 10).forEach(t -> returned.add(ItemStack.of((CompoundTag) t)));
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        return cap == ForgeCapabilities.ITEM_HANDLER && !isRemoved() ? automation.cast() : super.getCapability(cap, side);
    }

    @Override public void invalidateCaps() { super.invalidateCaps(); automation.invalidate(); }
}
