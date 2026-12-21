package com.tantalus.marsmodterra.matter;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.*;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.*;
import net.minecraftforge.items.*;
/** Finite-feed, pre-paid jobs. Unloaded time cannot finish jobs or renew particle lifetimes. */
public final class ResearchBlockEntity extends BlockEntity implements MenuProvider {
    private int selected,progress,paidFe;
    private String job="";
    private boolean sealed;
    private long completed;
    private final ItemStackHandler inventory=new ItemStackHandler(9) {
        @Override public boolean isItemValid(int slot,ItemStack stack) {
            return slot<6 || slot==6 && stack.is(ResearchContent.CORE.get());
        }
        @Override protected void onContentsChanged(int slot) { setChanged(); }
        @Override public ItemStack extractItem(int slot,int amount,boolean simulate) {
            if(slot==6 && running()) return ItemStack.EMPTY;
            if(slot>=7 && !simulate) settleOutput();
            return super.extractItem(slot,amount,simulate);
        }
    };
    private final EnergyStorage energy=new EnergyStorage(5000000,100000,0) {
        @Override public int receiveEnergy(int n,boolean simulate) {
            int received=super.receiveEnergy(Math.max(0,n),simulate); if(!simulate && received>0) setChanged(); return received;
        }
    };
    private LazyOptional<IItemHandler> items=LazyOptional.of(()->inventory);
    private LazyOptional<IEnergyStorage> power=LazyOptional.of(()->energy);
    public final ContainerData data=new ContainerData() {
        @Override public int get(int i) {
            return switch(i) { case 0->selected; case 1->progress; case 2->energy()&65535; case 3->energy()>>>16; case 4->running()?1:0; case 5->sealed?1:0; default->0; };
        }
        @Override public void set(int i,int n) {}
        @Override public int getCount() { return 6; }
    };
    public ResearchBlockEntity(BlockPos pos,BlockState state) { super(ResearchContent.ENTITY.get(),pos,state); }
    public IItemHandler inventory() { return inventory; }
    public int energy() { return energy.getEnergyStored(); }
    public void charge(int n) {
        energy.deserializeNBT(IntTag.valueOf((int)Math.min(5000000L,energy()+(long)Math.max(0,n)))); setChanged();
    }
    public long completed() { return completed; }
    public boolean running() { return !job.isEmpty(); }
    public int progress() { return progress; }
    public boolean sealed() { return sealed; }
    public ResearchPrograms.Program program() { return ResearchPrograms.get(selected); }
    public boolean select(int index) {
        if(running()) return false;
        selected=Math.floorMod(index,ResearchPrograms.all().size()); setChanged(); return true;
    }
    public void seal(boolean value) { sealed=value; if(!value) abort(); setChanged(); }
    public void abort() { job=""; progress=paidFe=0; setChanged(); } // Consumed feed and FE are never refunded.
    private int[] plan(ResearchPrograms.Program p) {
        int[] used=new int[6];
        for(var feed:p.feeds()) {
            int remaining=feed.count();
            for(int slot=0;slot<6 && remaining>0;slot++) if(feed.matches(inventory.getStackInSlot(slot))) {
                int n=Math.min(remaining,inventory.getStackInSlot(slot).getCount()-used[slot]);
                used[slot]+=n; remaining-=n;
            }
            if(remaining>0) return null;
        }
        return used;
    }
    public boolean canStart() {
        var p=program(); settleOutput();
        if(running() || !sealed || energy()<p.fe() || !inventory.getStackInSlot(7).isEmpty()
            || p.beam() && !inventory.getStackInSlot(6).is(ResearchContent.CORE.get())) return false;
        int[] used=plan(p); if(used==null) return false;
        int buckets=0;
        for(int i=0;i<6;i++) if(inventory.getStackInSlot(i).is(Items.WATER_BUCKET)) buckets+=used[i];
        var returns=inventory.getStackInSlot(8);
        return buckets==0 || (returns.isEmpty() || returns.is(Items.BUCKET)) && returns.getCount()+buckets<=16;
    }
    public boolean start() {
        if(!(level instanceof ServerLevel) || !canStart()) return false;
        var p=program(); int[] used=plan(p); int buckets=0;
        for(int slot=0;slot<6;slot++) {
            if(inventory.getStackInSlot(slot).is(Items.WATER_BUCKET)) buckets+=used[slot];
            inventory.extractItem(slot,used[slot],false);
        }
        if(buckets>0) {
            var returned=inventory.getStackInSlot(8);
            if(returned.isEmpty()) inventory.setStackInSlot(8,new ItemStack(Items.BUCKET,buckets)); else returned.grow(buckets);
        }
        energy.deserializeNBT(IntTag.valueOf(energy()-p.fe()));
        job=p.id(); paidFe=p.fe(); progress=0; setChanged(); return true;
    }
    public void tick() {
        if(!(level instanceof ServerLevel server)) return;
        if(server.getGameTime()%20==0) settleOutput();
        if(!running()) return;
        var p=program();
        if(!sealed || !job.equals(p.id()) || paidFe!=p.fe() || p.beam() && !inventory.getStackInSlot(6).is(ResearchContent.CORE.get())) { abort(); return; }
        if(progress<p.ticks()) { progress++; setChanged(); }
        if(progress<p.ticks() || !inventory.getStackInSlot(7).isEmpty()) return;
        long now=AntimatterCapsuleItem.clock(server);
        ItemStack result;
        if(p.route().equals("muon")) {
            var kind=MuonModel.Kind.valueOf(p.output());
            var state=new MuonState(kind,p.amount(),now,MuonConfig.MEAN_TICKS.get());
            boolean delivered=false;
            for(Direction direction:Direction.values()) if(level.hasChunkAt(worldPosition.relative(direction))
                && level.getBlockEntity(worldPosition.relative(direction)) instanceof MuonChamberBlockEntity target
                && target.insert(state)) { delivered=true; break; }
            if(!delivered) return; // No muons exist until a prepared receiver accepts the beam.
            result=MuonContent.sample(state); // Zero-charge receipt, active charge belongs to receiver.
        } else if(p.route().equals("quark")) {
            var kind=QuarkMatterModel.Kind.valueOf(p.output()); long deadline=now+QuarkMatterConfig.lifetime(kind);
            boolean delivered=false;
            for(Direction direction:Direction.values()) if(level.hasChunkAt(worldPosition.relative(direction))
                && level.getBlockEntity(worldPosition.relative(direction)) instanceof QuarkChamberBlockEntity target
                && target.insert(kind,p.amount(),deadline)) { delivered=true; break; }
            if(!delivered) return;
            result=new ItemStack(QuarkMatterContent.SAMPLES.get(kind).get());
            result.getOrCreateTag().putLong("Baryons",0); result.getOrCreateTag().putBoolean("Hadronized",true);
        } else result=createItem(p,now);
        var receipt=result.getOrCreateTag();
        receipt.putString("ProductionProgram",p.id()); receipt.putInt("ProductionFE",paidFe);
        receipt.putDouble("ProductionInputJ",paidFe*ResearchPrograms.JOULES_PER_FE);
        receipt.putDouble("MinimumCreationJ",p.minimumCreationJ());
        receipt.putLong("FeedBaryons",p.feedBaryons()); receipt.putLong("ProductBaryons",p.productBaryons());
        // Clear pending ownership before making the output available to a hopper/player.
        job=""; progress=paidFe=0; completed++;
        inventory.setStackInSlot(7,result); setChanged();
    }
    private ItemStack createItem(ResearchPrograms.Program p,long now) {
        var item=net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(p.output()));
        ItemStack result;
        if(item instanceof IsotopeSampleItem isotope) {
            result=IsotopeContent.cell(isotope.definition().id(),p.amount()); result.getOrCreateTag().putLong("LastTick",now);
        } else if(item instanceof AntimatterCapsuleItem capsule) {
            result=new ItemStack(item); result.getOrCreateTag().putLong("Particles",p.amount());
            result.getOrCreateTag().putLong("SupportUntil",now+AntimatterConfig.CAPSULE_TICKS.get());
            result.getOrCreateTag().putDouble("PairCounterpartKg",p.amount()*capsule.species().massKg);
        } else {
            result=new ItemStack(item);
            if(item==DenseMatterContent.NUCLEAR_REFERENCE.get()) result.getOrCreateTag().putLong("Baryons",p.amount());
        }
        return result;
    }
    public void settleOutput() {
        if(!(level instanceof ServerLevel server)) return;
        var output=inventory.getStackInSlot(7);
        if(output.getItem() instanceof AntimatterCapsuleItem capsule) capsule.settle(output,server,worldPosition);
        if(output.getItem() instanceof IsotopeSampleItem) IsotopeSampleItem.update(output,AntimatterCapsuleItem.clock(server));
    }
    @Override public Component getDisplayName() { return Component.translatable("block.marsmodterra.research_fabricator"); }
    @Override public AbstractContainerMenu createMenu(int id,Inventory inv,Player player) { settleOutput(); return new ResearchMenu(id,inv,this); }
    public String status() {
        return program().label()+" | "+energy()+" FE | "+(running()?(progress>=program().ticks()?"Waiting for prepared receiver":"Processing "+progress+"/"+program().ticks()):sealed?"Sealed; ready for feed":"Unsealed")
            +" | "+program().inputs()+" | "+program().fe()+" FE; "+(program().beam()?"beam core, 10^8 K collision-target approximation":"sample preparation");
    }
    @Override protected void saveAdditional(CompoundTag t) {
        super.saveAdditional(t); t.put("Inventory",inventory.serializeNBT()); t.putInt("FE",energy());
        t.putInt("Selected",selected); t.putString("Job",job); t.putInt("Progress",progress); t.putInt("PaidFE",paidFe);
        t.putBoolean("Sealed",sealed); t.putLong("Completed",completed);
    }
    @Override public void load(CompoundTag t) {
        super.load(t);
        var savedInventory=t.getCompound("Inventory").copy(); savedInventory.putInt("Size",9);
        inventory.deserializeNBT(savedInventory);
        selected=Math.floorMod(t.getInt("Selected"),ResearchPrograms.all().size()); job=t.getString("Job");
        progress=t.getInt("Progress"); paidFe=t.getInt("PaidFE"); sealed=t.getBoolean("Sealed");
        completed=Math.max(0,Math.min(1000000000000L,t.getLong("Completed")));
        energy.deserializeNBT(IntTag.valueOf(Math.max(0,Math.min(5000000,t.getInt("FE")))));
        if(running() && (!job.equals(program().id()) || paidFe!=program().fe() || progress<0 || progress>program().ticks())) abort();
    }
    @Override public <T> LazyOptional<T> getCapability(Capability<T> cap,Direction side) {
        if(cap==ForgeCapabilities.ITEM_HANDLER) return items.cast();
        if(cap==ForgeCapabilities.ENERGY) return power.cast();
        return super.getCapability(cap,side);
    }
    @Override public void invalidateCaps() { super.invalidateCaps(); items.invalidate(); power.invalidate(); }
    @Override public void reviveCaps() { super.reviveCaps(); items=LazyOptional.of(()->inventory); power=LazyOptional.of(()->energy); }
}
