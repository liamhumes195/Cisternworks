package dev.cisternworks;

import net.minecraft.core.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;

public final class Stall extends DoorBlock {
    static final BooleanProperty LOCK=BooleanProperty.create("locked");
    Stall(){
        super(BlockSetType.IRON,Properties.of().strength(2).noOcclusion().sound(SoundType.METAL));
        registerDefaultState(defaultBlockState().setValue(LOCK,false));
    }
    protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){super.createBlockStateDefinition(b);b.add(LOCK);}
    static void secure(Level l,BlockPos pos,boolean lock){
        for(BlockPos p:new BlockPos[]{pos,pos.above()}){
            BlockState s=l.getBlockState(p);
            if(s.is(Cisternworks.DOOR.get()))l.setBlock(p,s.setValue(LOCK,lock).setValue(OPEN,false),2);
        }
    }
    protected void tick(BlockState s,net.minecraft.server.level.ServerLevel l,BlockPos p,net.minecraft.util.RandomSource r){if(!s.getValue(LOCK))setOpen(null,l,s,p,false);}
    protected void neighborChanged(BlockState s,Level l,BlockPos p,Block block,BlockPos from,boolean moving){}
    protected InteractionResult useWithoutItem(BlockState state,Level l,BlockPos pos,Player player,BlockHitResult hit){
        BlockPos p=state.getValue(HALF)==DoubleBlockHalf.UPPER?pos.below():pos;
        if(!l.isClientSide){
            boolean locked=l.getBlockState(p).getValue(LOCK);
            Direction facing=state.getValue(FACING);
            double dx=player.getX()-p.getX()-.5,dz=player.getZ()-p.getZ()-.5;
            boolean inside=dx*facing.getStepX()+dz*facing.getStepZ()>0;
            if(player.isShiftKeyDown()&&(inside||player.isCreative())){
                secure(l,p,!locked);Fixture.tell(player,locked?"vacant":"locked");
            }else if(!locked)setOpen(player,l,l.getBlockState(p),p,!state.getValue(OPEN));
            else Fixture.tell(player,"locked");
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
}
