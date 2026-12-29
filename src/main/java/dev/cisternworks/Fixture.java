package dev.cisternworks;

import com.simibubi.create.api.schematic.state.SchematicStateFilter;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.fluids.FluidStack;
import static net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.*;
import static dev.cisternworks.Cisternworks.*;
import static dev.cisternworks.Cisternworks.Kind.*;

public class Fixture extends Block implements EntityBlock,SchematicStateFilter {
    static final DirectionProperty FACING=BlockStateProperties.HORIZONTAL_FACING;
    static final IntegerProperty STAGE=IntegerProperty.create("stage",0,5);
    final Kind kind;
    Fixture(Kind k){
        super(Properties.of().strength(1.8f).noOcclusion().sound(k.machine()?SoundType.COPPER:SoundType.STONE));
        kind=k;
        registerDefaultState(defaultBlockState().setValue(FACING,Direction.NORTH).setValue(STAGE,0));
    }
    protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACING,STAGE);}
    public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new Works(p,s);}
    public BlockState filterStates(BlockEntity be,BlockState state){return state.setValue(STAGE,kind==SHOWER&&state.getValue(STAGE)==5?5:0);}
    public BlockState getStateForPlacement(BlockPlaceContext c){
        if(kind==SHOWER&&(!c.getLevel().isEmptyBlock(c.getClickedPos().above())||c.getClickedPos().getY()+1>=c.getLevel().getMaxBuildHeight()))return null;
        return defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite());
    }
    public void setPlacedBy(Level l,BlockPos p,BlockState s,LivingEntity e,ItemStack item){
        if(kind==SHOWER)l.setBlockAndUpdate(p.above(),s.setValue(STAGE,5));
    }
    protected BlockState rotate(BlockState s,Rotation r){return s.setValue(FACING,r.rotate(s.getValue(FACING)));}
    protected BlockState mirror(BlockState s,Mirror m){return rotate(s,m.getRotation(s.getValue(FACING)));}
    protected void onRemove(BlockState s,Level l,BlockPos p,BlockState next,boolean moving){
        if(!next.is(this)){
            if(l.getBlockEntity(p) instanceof Works w&&!l.isClientSide)Containers.dropItemStack(l,p.getX()+.5,p.getY()+.5,p.getZ()+.5,w.storage.getStackInSlot(0));
            super.onRemove(s,l,p,next,moving);
            if(kind==SHOWER){
                BlockPos other=s.getValue(STAGE)==5?p.below():p.above();
                if(l.getBlockState(other).is(this)&&(l.getBlockState(other).getValue(STAGE)==5)!=(s.getValue(STAGE)==5))l.removeBlock(other,false);
            }
        }
    }
    protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){
        if(kind.toilet())return Shapes.or(box(2,0,2,14,9,15),wall(s,4,16));
        return switch(kind){
            case URINAL,SINK->wall(s,12,15);
            case SHOWER->s.getValue(STAGE)==5?Shapes.or(wall(s,3,16),box(4,12,4,12,16,12)):Shapes.or(wall(s,3,16),box(0,0,0,16,2,16));
            case BATHTUB->box(0,0,0,16,10,16);
            case INDICATOR,TOILET_PAPER_HOLDER,SOAP_DISPENSER,HAND_DRYER->wall(s,5,15);
            case SEWER_GRATE,MANHOLE_COVER->s.getValue(STAGE)==1?wall(s,2,16):box(0,14,0,16,16,16);
            default->Shapes.block();
        };
    }
    private VoxelShape wall(BlockState s,int d,int h){
        return switch(s.getValue(FACING)){
            case NORTH->box(1,0,16-d,15,h,16);
            case SOUTH->box(1,0,0,15,h,d);
            case WEST->box(16-d,0,1,16,h,15);
            default->box(0,0,1,d,h,15);
        };
    }
    protected void tick(BlockState s,ServerLevel l,BlockPos p,RandomSource r){
        if(l.getBlockEntity(p) instanceof Works w&&!(kind==SHOWER&&w.stage()==5))w.cycle(l);
    }
    public void animateTick(BlockState s,Level l,BlockPos p,RandomSource r){
        if(s.getValue(STAGE)==1&&kind.tap())
            for(int i=0;i<6;i++)l.addParticle(ParticleTypes.FALLING_WATER,p.getX()+.35+r.nextDouble()*.3,p.getY()+(kind==SHOWER?1.74:.76),p.getZ()+.35+r.nextDouble()*.3,0,-.2,0);
    }
    static void tell(Player p,String key,Object... args){p.displayClientMessage(Component.translatable("msg.cisternworks."+key,args),true);}
    protected ItemInteractionResult useItemOn(ItemStack stack,BlockState state,Level l,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        if(stack.isEmpty())return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if(!stack.is(WRENCH.get())&&!stack.is(PAPER.get())&&!stack.is(PLUNGER.get())&&!stack.is(Items.WATER_BUCKET)&&!stack.is(BUCKET.get())&&!stack.is(Items.BUCKET)&&!stack.is(Items.BRUSH))
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        if(!l.isClientSide)interact(l,pos,player,hand);
        return ItemInteractionResult.sidedSuccess(l.isClientSide);
    }
    protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,Player player,BlockHitResult hit){
        if(!l.isClientSide)interact(l,p,player,InteractionHand.MAIN_HAND);
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
    void interact(Level l,BlockPos p,Player player,InteractionHand hand){
        if(kind==SHOWER&&l.getBlockState(p).getValue(STAGE)==5)p=p.below();
        if(!(l.getBlockEntity(p) instanceof Works w))return;
        ItemStack held=player.getItemInHand(hand);
        boolean sneak=player.isShiftKeyDown();
        if(held.is(WRENCH.get())){
            if(sneak&&!w.occupied()){
                l.setBlockAndUpdate(p,rotate(w.getBlockState(),Rotation.CLOCKWISE_90));
                if(kind==SHOWER&&l.getBlockState(p.above()).is(this))l.setBlockAndUpdate(p.above(),rotate(l.getBlockState(p.above()),Rotation.CLOCKWISE_90));
                l.invalidateCapabilities(p);
            }
            tell(player,"status",w.feed,w.waste,w.dirt,w.storage.getStackInSlot(0).getCount());return;
        }
        if(held.is(PLUNGER.get())&&kind.flushable()){
            w.clog=false;w.play(SoundEvents.SLIME_BLOCK_BREAK,1);w.wake(1);w.setChanged();tell(player,"clear");return;
        }
        if(held.is(Items.BRUSH)&&kind.flushable()){w.dirt=0;w.wake(1);w.setChanged();tell(player,"clean");return;}
        if((held.is(Items.WATER_BUCKET)||held.is(BUCKET.get()))&&w.port(Direction.UP)!=null){
            FluidStack f=new FluidStack(held.is(BUCKET.get())?SEWAGE.get():net.minecraft.world.level.material.Fluids.WATER,1000);
            if(w.input.fill(f,SIMULATE)==1000){
                w.input.fill(f,EXECUTE);if(!player.isCreative())player.setItemInHand(hand,new ItemStack(Items.BUCKET));
                if(kind==BATHTUB)w.stage(1);w.play(SoundEvents.BUCKET_EMPTY,1);
            }else tell(player,"reject");
            return;
        }
        if(held.is(Items.BUCKET)){
            var port=kind==SEPTIC_TANK?w.input:w.output;
            if(port.drain(1000,SIMULATE).getAmount()==1000){
                var fluid=port.drain(1000,EXECUTE);
                player.setItemInHand(hand,ItemUtils.createFilledResult(held,player,new ItemStack(fluid.getFluid().getBucket())));
                w.play(SoundEvents.BUCKET_FILL,1);
            }else tell(player,"bucket");
            return;
        }
        if(kind==TOILET_PAPER_HOLDER&&held.is(PAPER.get())){
            int n=held.getCount()-w.storage.insertItem(0,held.copy(),false).getCount();
            held.consume(n,player);tell(player,"paper",w.storage.getStackInSlot(0).getCount());return;
        }
        if(!held.isEmpty())return;
        if(kind.flushable()){
            if(w.occupied()&&(!(player.getVehicle() instanceof Perch perch)||!perch.blockPosition().equals(p))){tell(player,"busy");return;}
            if(sneak||w.used||kind==URINAL||w.occupied()){
                if(kind==URINAL&&w.ready()){w.used=true;w.dirt++;w.setChanged();player.getPersistentData().putLong("cisternworks.last",l.getGameTime());}
                String result=w.flush();tell(player,result);
                if(result.equals("flushed")&&player.getVehicle() instanceof Perch)player.stopRiding();
            }else if(!w.sit(player))tell(player,w.service()?w.clog?"clog":"dirty":w.feed<w.cost()?"dry":"blocked");
            else tell(player,"sit");
        }else if(kind.tap()){
            if(w.feed<25||w.waste+25>w.capacity()){tell(player,"blocked");return;}
            w.active=!w.active;w.stage(w.active?1:0);w.wake(1);w.setChanged();
        }else if(kind==BATHTUB){
            if(sneak&&w.feed>=1000&&w.waste+1000<=w.capacity()){w.feed-=1000;w.waste+=1000;w.stage(w.feed>=1000?1:0);w.setChanged();}
            else if(!w.sit(player))tell(player,"bath");
        }else if(kind.machine()||kind==TOILET_PAPER_HOLDER){
            if(w.storage.getStackInSlot(0).isEmpty())tell(player,"status",w.feed,w.waste,w.dirt,0);
            else player.getInventory().placeItemBackInInventory(w.storage.extractItem(0,64,false));
        }else if(kind==MANHOLE_COVER){
            w.stage(w.stage()==0?1:0);w.play(SoundEvents.IRON_TRAPDOOR_OPEN,.75f);
        }else if(kind==SOAP_DISPENSER||kind==HAND_DRYER){
            if(kind==SOAP_DISPENSER)player.removeEffect(net.minecraft.world.effect.MobEffects.POISON);
            else player.setTicksFrozen(0);
            w.play(kind==HAND_DRYER?SoundEvents.FIRE_EXTINGUISH:SoundEvents.SLIME_BLOCK_PLACE,1.4f);w.stage(1);w.wake(24);
        }else if(kind==INDICATOR)tell(player,w.stage()==1?"busy":"vacant");
        else tell(player,"status",w.feed,w.waste,w.dirt,0);
    }
}
