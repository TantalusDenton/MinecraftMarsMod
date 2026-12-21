package com.tantalus.marsmodterra.matter;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.*;
public final class ResearchMenu extends AbstractContainerMenu {
    private final ResearchBlockEntity be;
    private final ContainerData data;
    public ResearchMenu(int id,Inventory inv,ResearchBlockEntity be) {
        super(ResearchContent.MENU.get(),id); this.be=be;
        data=inv.player.level().isClientSide?new SimpleContainerData(6):be.data;
        IItemHandler handler=be==null?new ItemStackHandler(9):be.inventory();
        for(int slot=0;slot<6;slot++) addSlot(new SlotItemHandler(handler,slot,18+(slot%3)*18,101+(slot/3)*18));
        addSlot(new SlotItemHandler(handler,6,190,101));
        addSlot(new SlotItemHandler(handler,7,140,119) { @Override public boolean mayPlace(ItemStack s) { return false; } });
        addSlot(new SlotItemHandler(handler,8,190,119) { @Override public boolean mayPlace(ItemStack s) { return false; } });
        for(int row=0;row<3;row++) for(int col=0;col<9;col++) addSlot(new Slot(inv,col+row*9+9,32+col*18,157+row*18));
        for(int col=0;col<9;col++) addSlot(new Slot(inv,col,32+col*18,215));
        addDataSlots(data);
    }
    public ResearchPrograms.Program program() { return ResearchPrograms.get(data.get(0)); }
    public int energy() { return (data.get(3)<<16)|(data.get(2)&65535); }
    public int progress() { return data.get(1); }
    public boolean running() { return data.get(4)!=0; }
    public boolean sealed() { return data.get(5)!=0; }
    @Override public boolean clickMenuButton(Player player,int id) {
        if(be==null || player.level().isClientSide || !stillValid(player)) return false;
        switch(id) {
            case 0 -> be.select(ResearchPrograms.index(be.program().id())-1);
            case 1 -> be.select(ResearchPrograms.index(be.program().id())+1);
            case 2 -> be.start();
            case 3 -> be.seal(!be.sealed());
            case 4 -> be.abort();
            default -> { return false; }
        }
        player.displayClientMessage(net.minecraft.network.chat.Component.literal(be.status()),false);
        broadcastChanges(); return true;
    }
    @Override public boolean stillValid(Player player) {
        return be==null?player.level().isClientSide:stillValid(ContainerLevelAccess.create(be.getLevel(),be.getBlockPos()),player,ResearchContent.FABRICATOR.get());
    }
    @Override public ItemStack quickMoveStack(Player player,int index) {
        if(index==6 && be!=null && be.running()) return ItemStack.EMPTY;
        if(index>=7 && index<9 && be!=null) be.settleOutput();
        var slot=slots.get(index); if(!slot.hasItem()) return ItemStack.EMPTY;
        var source=slot.getItem(); var copy=source.copy();
        if(index<9) { if(!moveItemStackTo(source,9,45,true)) return ItemStack.EMPTY; }
        else if(source.is(ResearchContent.CORE.get())) { if(!moveItemStackTo(source,6,7,false)) return ItemStack.EMPTY; }
        else if(!moveItemStackTo(source,0,6,false)) return ItemStack.EMPTY;
        if(source.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
        return copy;
    }
}
