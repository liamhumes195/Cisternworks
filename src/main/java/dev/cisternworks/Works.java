package dev.cisternworks;

import com.simibubi.create.api.schematic.nbt.PartialSafeNBT;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.*;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.*;
import java.util.*;
import static dev.cisternworks.Cisternworks.*;
import static dev.cisternworks.Cisternworks.Kind.*;

public final class Works extends BlockEntity implements PartialSafeNBT {
    final Kind kind;
    int feed, waste, dirt, soundTicks;
    boolean clog, used, active;
    List<BlockPos> route;
    long searchAfter;
    int mainsVolume,searches;
    long lastVisit;
    final Deque<UUID> queue=new ArrayDeque<>();
    final Port input=new Port(true),output=new Port(false);
    final ItemStackHandler storage=new ItemStackHandler(1){
        public boolean isItemValid(int slot,ItemStack stack){return kind==TOILET_PAPER_HOLDER&&stack.is(PAPER.get());}
        protected void onContentsChanged(int slot){setChanged();}
    };
    public Works(BlockPos p,BlockState state){
        super(WORKS.get(),p,state);
        kind=((Fixture)state.getBlock()).kind;
    }
    IItemHandler items(Direction side){return kind.machine()||kind==TOILET_PAPER_HOLDER?storage:null;}
    Direction front(){return getBlockState().getValue(Fixture.FACING);}
    int capacity(){return kind==SEPTIC_TANK?32000:kind.machine()?8000:4000;}
    Fluid incoming(){return kind.machine()||kind==SEPTIC_TANK?SEWAGE.get():Fluids.WATER;}
    Fluid outgoing(){return kind.machine()?Fluids.WATER:SEWAGE.get();}
    IFluidHandler port(Direction side){
        if(kind==SEPTIC_TANK)return input;
        if(kind.machine())return side==front().getOpposite()||side==Direction.UP?input:side==front()||side==Direction.DOWN?output:null;
        if(kind.flushable()||kind.tap()||kind==BATHTUB){
            if(side==Direction.DOWN)return output;
            if(side==front().getOpposite()||side==Direction.UP)return input;
        }
        return null;
    }
    final class Port implements IFluidHandler {
        final boolean inlet;
        Port(boolean in){inlet=in;}
        public int getTanks(){return 1;}
        public int getTankCapacity(int tank){return capacity();}
        public FluidStack getFluidInTank(int tank){
            if(tank!=0)return FluidStack.EMPTY;
            int n=inlet?feed:waste;
            return n==0?FluidStack.EMPTY:new FluidStack(inlet?incoming():outgoing(),n);
        }
        public boolean isFluidValid(int tank,FluidStack resource){
            return inlet&&tank==0&&resource.is(incoming())&&resource.getComponentsPatch().isEmpty();
        }
        public int fill(FluidStack resource,FluidAction action){
            if(!isFluidValid(0,resource)||isRemoved())return 0;
            int n=Math.min(resource.getAmount(),capacity()-feed);
            if(n>0&&action.execute()){feed+=n;changed();}
            return n;
        }
        public FluidStack drain(FluidStack resource,FluidAction action){
            return FluidStack.isSameFluidSameComponents(resource,getFluidInTank(0))?drain(resource.getAmount(),action):FluidStack.EMPTY;
        }
        public FluidStack drain(int max,FluidAction action){
            if(isRemoved()||max<=0||inlet&&kind!=SEPTIC_TANK)return FluidStack.EMPTY;
            FluidStack out=getFluidInTank(0);
            if(out.isEmpty())return FluidStack.EMPTY;
            out.setAmount(Math.min(max,out.getAmount()));
            if(action.execute()){if(inlet)feed-=out.getAmount();else waste-=out.getAmount();changed();}
            return out;
        }
    }
    void changed(){
        setChanged();
        if(kind.machine()&&feed>=1000&&level instanceof ServerLevel)wake(20);
    }
    void wake(int ticks){level.scheduleTick(worldPosition,kind.block(),ticks);}
    void stage(int n){
        BlockState s=getBlockState();
        if(s.getValue(Fixture.STAGE)!=n)level.setBlock(worldPosition,s.setValue(Fixture.STAGE,n),3);
    }
    int stage(){return getBlockState().getValue(Fixture.STAGE);}
    boolean occupied(){
        return !level.getEntitiesOfClass(Perch.class,new AABB(worldPosition),p->p.isVehicle()&&p.blockPosition().equals(worldPosition)).isEmpty();
    }
    boolean service(){return clog||dirt>=6;}
    boolean ready(){return !service()&&!used&&feed>=cost()&&waste+cost()<=capacity();}
    int cost(){return kind==INDUSTRIAL_TOILET||kind==URINAL?125:250;}
    boolean sit(LivingEntity entity){
        if(occupied()||entity.isPassenger()||!level.getBlockState(worldPosition.above()).getCollisionShape(level,worldPosition.above()).isEmpty())return false;
        if(kind.toilet()&&!ready()||kind==BATHTUB&&feed<1000)return false;
        Perch perch=new Perch(PERCH.get(),level);
        perch.setPos(worldPosition.getX()+.5,worldPosition.getY()+(kind.toilet()?.54:.32),worldPosition.getZ()+.5);
        if(!level.addFreshEntity(perch)||!entity.startRiding(perch,true)){perch.discard();return false;}
        entity.setYRot(front().toYRot());
        if(kind.toilet()){
            used=true;
            boolean paper=consumePaper(entity);
            dirt+=paper?1:2;
            stage(1);wake(3);setChanged();
            if(entity instanceof Player p)p.getPersistentData().putLong("cisternworks.last",level.getGameTime());
            signal(true);
        }else wake(10);
        return true;
    }
    boolean consumePaper(LivingEntity user){
        for(BlockPos pos:BlockPos.betweenClosed(worldPosition.offset(-2,-1,-2),worldPosition.offset(2,2,2)))
            if(level.hasChunkAt(pos)&&level.getBlockEntity(pos) instanceof Works holder&&holder.kind==TOILET_PAPER_HOLDER&&!holder.storage.extractItem(0,1,false).isEmpty())return true;
        if(user instanceof Player p)for(ItemStack s:p.getInventory().items)
            if(s.is(PAPER.get())){s.consume(1,p);return true;}
        return false;
    }
    void signal(boolean occupied){
        for(BlockPos p:BlockPos.betweenClosed(worldPosition.offset(-4,-1,-4),worldPosition.offset(4,2,4)))
            if(level.hasChunkAt(p)&&level.getBlockEntity(p) instanceof Works w&&w.kind==INDICATOR){w.stage(occupied?1:0);if(occupied)w.wake(20);}
    }
    void play(SoundEvent s,float pitch){level.playSound(null,worldPosition,s,SoundSource.BLOCKS,.8f,pitch);}
    String flush(){
        if(feed<cost())return "dry";
        if(clog||waste+cost()>capacity()){
            // Spill only a whole bucket already in the waste tank. Never replace terrain.
            BlockPos spill=worldPosition.relative(front());
            if(waste>=1000&&level.hasChunkAt(spill)&&level.isEmptyBlock(spill)&&level.getBlockState(spill.below()).isFaceSturdy(level,spill.below(),Direction.UP)){
                level.setBlockAndUpdate(spill,LIQUID.get().defaultBlockState());waste-=1000;
                setChanged();play(SoundEvents.GENERIC_SPLASH,.65f);return "overflow";
            }
            return clog?"clog":"full";
        }
        if(used&&level.random.nextDouble()<CLOG.get()*(kind==GOLDEN_TOILET?.4:1)){
            clog=true;stage(4);setChanged();play(SoundEvents.BUBBLE_COLUMN_BUBBLE_POP,.5f);return "clog";
        }
        feed-=cost();waste+=cost();used=false;
        play(SoundEvents.IRON_TRAPDOOR_CLOSE,1.35f);
        play(SoundEvents.BUCKET_EMPTY,.85f);
        soundTicks=4;wake(3);setChanged();
        return "flushed";
    }
    void clean(){clog=false;dirt=0;stage(0);setChanged();play(SoundEvents.SLIME_BLOCK_PLACE,1.2f);}
    void process(){
        int amount=kind==WATER_FILTER?750:1000;
        if(feed<1000||waste+amount>capacity()||storage.getStackInSlot(0).getCount()>=64){stage(0);return;}
        feed-=1000;waste+=amount;
        storage.setStackInSlot(0,new ItemStack(kind==WATER_FILTER?TURD.get():FERTILIZER.get(),1+storage.getStackInSlot(0).getCount()));
        stage(1);setChanged();wake(kind==WATER_FILTER?60:30);
    }
    void cycle(ServerLevel l){
        if(kind==SEWER_GRATE&&stage()>=2){if(stage()>=4)House.cycle(this);else Waterworks.supply(this);wake(40);return;}
        if(kind.machine()){process();return;}
        if(kind==INDICATOR){
            for(BlockPos p:BlockPos.betweenClosed(worldPosition.offset(-4,-2,-4),worldPosition.offset(4,1,4)))
                if(l.hasChunkAt(p)&&l.getBlockEntity(p) instanceof Works w&&w.kind.toilet()&&w.occupied()){wake(20);return;}
            stage(0);return;
        }
        if(soundTicks>0){
            if(soundTicks==4)play(SoundEvents.GENERIC_SPLASH,.72f);
            if(soundTicks==2)play(SoundEvents.BUCKET_FILL,.68f);
            if(soundTicks==1)play(SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_INSIDE,.88f);
            soundTicks--;wake(5);
        }
        if(kind.toilet()){
            boolean seated=occupied();
            if(seated){stage(clog?4:2);wake(10);}
            else if(stage()==2){stage(1);wake(3);signal(false);}
            else stage(service()?4:used?3:0);
        }
        if(kind.tap()){
            if(!active||feed<25||waste+25>capacity()){active=false;stage(0);setChanged();return;}
            feed-=25;waste+=25;stage(1);setChanged();
            if(l.getGameTime()%40<5)play(SoundEvents.WATER_AMBIENT,1.4f);
            for(LivingEntity e:l.getEntitiesOfClass(LivingEntity.class,new AABB(worldPosition).inflate(.55)))e.clearFire();
            wake(5);
        }
        if(kind==BATHTUB&&occupied()){
            for(Perch p:l.getEntitiesOfClass(Perch.class,new AABB(worldPosition)))if(p.getFirstPassenger() instanceof LivingEntity e&&feed>=1000){
                e.clearFire();if(p.tickCount>100)e.heal(.5f);
            }
            wake(40);
        }
        if(kind==SOAP_DISPENSER||kind==HAND_DRYER)stage(0);
    }
    @Override public void onLoad(){
        super.onLoad();
        if(level instanceof ServerLevel s){
            if(kind.toilet())Visits.track(s,worldPosition,true);
            if(kind.machine()&&feed>=1000||stage()!=0||active)wake(10);
        }
    }
    @Override public void setRemoved(){
        if(level instanceof ServerLevel s&&kind.toilet())Visits.track(s,worldPosition,false);
        super.setRemoved();
    }
    @Override protected void saveAdditional(CompoundTag t,HolderLookup.Provider provider){
        super.saveAdditional(t,provider);
        t.putInt("In",feed);t.putInt("Out",waste);t.putInt("Dirt",dirt);
        t.putBoolean("Clog",clog);t.putBoolean("Used",used);t.putBoolean("On",active);
        t.put("Storage",storage.serializeNBT(provider));

    }
    @Override protected void loadAdditional(CompoundTag t,HolderLookup.Provider provider){
        super.loadAdditional(t,provider);
        feed=Math.clamp(t.getInt("In"),0,capacity());waste=Math.clamp(t.getInt("Out"),0,capacity());
        dirt=t.getInt("Dirt");clog=t.getBoolean("Clog");used=t.getBoolean("Used");active=t.getBoolean("On");

        if(t.contains("Storage"))storage.deserializeNBT(provider,t.getCompound("Storage"));
    }
    @Override public void writeSafe(CompoundTag t,HolderLookup.Provider p){
        // Schematics copy plumbing geometry without duplicating stored resources or locks.
    }
}
