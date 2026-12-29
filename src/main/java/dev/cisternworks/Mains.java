package dev.cisternworks;

import com.simibubi.create.AllBlocks;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import static net.minecraft.core.Direction.*;
import static net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.*;

/** Village supply. Each feature invocation writes just its own chunk's share of the mains. */
final class Mains {
    final WorldGenLevel level;
    final ChunkPos here,center;
    final int y;
    final Set<BlockPos> pipes=new HashSet<>(),tanks=new HashSet<>(),sleeves=new HashSet<>();
    BlockPos tower;
    Mains(WorldGenLevel l,ChunkPos chunk,ChunkPos start){
        level=l;here=chunk;center=start;
        y=Math.max(l.getMinBuildHeight()+6,l.getSeaLevel()-12);
        int x=here.getMinBlockX(),z=here.getMinBlockZ();
        for(int i=0;i<16;i++){
            pipes.add(new BlockPos(x+i,y,z+8));
            if(here.x==center.x)pipes.add(new BlockPos(x+8,y,z+i));
        }
    }
    void branch(BlockPos tank){
        if(tank.getY()<=y)return;
        tanks.add(tank);
        for(int i=y;i<tank.getY();i++)pipes.add(new BlockPos(tank.getX(),i,tank.getZ()));
        int line=here.getMinBlockZ()+8;
        for(int z=Math.min(tank.getZ(),line);z<=Math.max(tank.getZ(),line);z++)pipes.add(new BlockPos(tank.getX(),y,z));
    }
    // Isolate the utility shed's vertical inlet where it passes the gallery and the waste line.
    void utilityBranch(BlockPos tank){
        branch(tank);
        for(int depth=1;depth<=6;depth++)sleeves.add(tank.below(depth));
    }
    void tower(String style){
        if(!center.equals(here))return;
        for(int z:new int[]{8,3,12,6,10})for(int x:new int[]{8,3,12,6,10}){
            int wx=here.getMinBlockX()+x,wz=here.getMinBlockZ()+z;
            int wy=level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,wx,wz)-1;
            var p=new BlockPos(wx,wy,wz);
            if(wy<=y+4||wy>=level.getMaxBuildHeight()-12||!open(p))continue;
            tower=p;
            Block frame=style.equals("desert")?Blocks.CUT_SANDSTONE:style.equals("savanna")?Blocks.STRIPPED_ACACIA_LOG:Blocks.STRIPPED_SPRUCE_LOG;
            for(int u=-2;u<=2;u++)for(int v=-2;v<=2;v++){
                boolean post=Math.abs(u)==2&&Math.abs(v)==2,edge=Math.abs(u)==2||Math.abs(v)==2;
                for(int h=-2;h<=0;h++)put(u,h,v,h==0?Blocks.STONE_BRICKS:Blocks.COBBLESTONE);
                for(int h=1;h<=5;h++)put(u,h,v,post?h==1?Blocks.CHISELED_STONE_BRICKS:frame:h==5&&edge?frame:Blocks.AIR);
                put(u,6,v,Blocks.CUT_COPPER);
                for(int h=7;h<=8;h++)put(u,h,v,post?frame:edge?Blocks.CYAN_STAINED_GLASS:Blocks.WATER);
                put(u,9,v,Blocks.CUT_COPPER);
                if(post)put(u,10,v,Blocks.LANTERN);
                else if(!edge)put(u,10,v,Blocks.CUT_COPPER_SLAB);
            }
            for(int s:new int[]{-2,2}){
                for(int x1:new int[]{-1,1})level.setBlock(p.offset(x1,4,s),Waterworks.step(Waterworks.stairs(style),x1<0?WEST:EAST)
                    .setValue(StairBlock.HALF,net.minecraft.world.level.block.state.properties.Half.TOP),18);
                level.setBlock(p.offset(0,4,s),Waterworks.hanging(),18);
            }
            for(int h=1;h<=9;h++)level.setBlock(p.offset(-3,h,-2),Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING,WEST),18);
            put(0,6,0,AllBlocks.FLUID_TANK.get());
            put(1,1,1,Blocks.BARREL);put(1,2,1,Blocks.POTTED_POPPY);
            branch(p.above(6));return;
        }
    }
    void put(int x,int h,int z,Block b){level.setBlock(tower.offset(x,h,z),b.defaultBlockState(),18);}
    boolean open(BlockPos base){
        for(int x=-3;x<=2;x++)for(int z=-2;z<=2;z++)for(int h=-2;h<=10;h++){
            var state=level.getBlockState(base.offset(x,h,z));
            if(!Waterworks.natural(state)||state.hasBlockEntity()||!state.getFluidState().isEmpty()||h>=2&&state.isSolid()||h==-2&&state.isAir())return false;
        }
        return true;
    }
    void lay(){
        pipes.removeIf(p->{
            var s=level.getBlockState(p);
            if(s.is(Blocks.WATER)||s.is(net.neoforged.neoforge.common.Tags.Blocks.ORES)&&!s.hasBlockEntity())return false;
            return s.hasBlockEntity()||!s.getFluidState().isEmpty()||
                !(Waterworks.natural(s)||s.is(Blocks.STONE_BRICKS)||s.is(Blocks.COBBLESTONE)||s.is(Blocks.DEEPSLATE)||s.is(Blocks.TUFF)
                  ||s.is(Blocks.ANDESITE)||s.is(Blocks.DIORITE)||s.is(Blocks.GRANITE)||s.is(Blocks.DIRT_PATH)||s.is(Blocks.COAL_ORE)||s.is(Blocks.IRON_ORE)||s.is(Blocks.COPPER_ORE));
        });
        for(var p:pipes){
            var state=AllBlocks.FLUID_PIPE.getDefaultState();
            for(var side:Direction.values()){
                var next=p.relative(side);
                boolean boundary=p.getY()==y&&!new ChunkPos(next).equals(here)
                    &&(side.getAxis()==Direction.Axis.X&&p.getZ()==here.getMinBlockZ()+8||
                        side.getAxis()==Direction.Axis.Z&&here.x==center.x&&p.getX()==here.getMinBlockX()+8);
                state=state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side),boundary||pipes.contains(next)||tanks.contains(next));
            }
            if(level.getBlockState(p).is(Blocks.WATER))state=state.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED,true);
            if(p.equals(tower)||sleeves.contains(p))state=Waterworks.sealed(state);
            level.setBlock(p,state,18);
        }
    }
    static boolean openSide(BlockState s,Direction side){
        if(AllBlocks.FLUID_PIPE.has(s))return s.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side));
        return AllBlocks.ENCASED_FLUID_PIPE.has(s)&&s.getValue(com.simibubi.create.content.fluids.pipes.EncasedPipeBlock.FACING_TO_PROPERTY_MAP.get(side));
    }
    // Gravity is independent of Create pump pressure. Only transfer through continuous, loaded, reciprocal pipe connections.
    static int deliver(Level l,Works grate,BlockPos sink,IFluidHandler target){
        if(!l.hasChunkAt(sink)||!AllBlocks.FLUID_TANK.has(l.getBlockState(sink)))return 0;
        if(target.fill(new FluidStack(Fluids.WATER,1000),SIMULATE)==0)return 0;
        if(grate.route==null||!intact(l,grate.route)){
            if(l.getGameTime()<grate.searchAfter)return 0;
            grate.searchAfter=l.getGameTime()+(grate.searches++<6?65:400);
            grate.route=trace(l,sink.below());
        }
        var path=grate.route;
        if(path==null)return 0;
        BlockPos source=path.getLast().above();
        if(!l.hasChunkAt(source)||!l.getFluidState(source.above()).is(Fluids.WATER))return 0;
        var supply=l.getCapability(Capabilities.FluidHandler.BLOCK,source,DOWN);
        if(supply==null)return 0;
        supply.fill(new FluidStack(Fluids.WATER,1000),EXECUTE);
        int n=target.fill(supply.drain(new FluidStack(Fluids.WATER,1000),SIMULATE),SIMULATE);
        if(n>0){
            target.fill(supply.drain(new FluidStack(Fluids.WATER,n),EXECUTE),EXECUTE);
            grate.mainsVolume+=n;
        }
        return n;
    }
    static boolean intact(Level l,List<BlockPos> path){
        for(int i=0;i<path.size();i++){
            var pos=path.get(i);if(!l.hasChunkAt(pos))return false;
            var s=l.getBlockState(pos);
            for(int j:new int[]{i-1,i+1}){
                var to=j<0||j>=path.size()?pos.above():path.get(j);
                if(!openSide(s,Direction.fromDelta(to.getX()-pos.getX(),to.getY()-pos.getY(),to.getZ()-pos.getZ())))return false;
            }
        }
        return true;
    }
    static List<BlockPos> trace(Level l,BlockPos start){
        if(!l.hasChunkAt(start)||!openSide(l.getBlockState(start),UP))return null;
        var prev=new HashMap<BlockPos,BlockPos>();
        var q=new ArrayDeque<BlockPos>();q.add(start);prev.put(start,null);
        while(!q.isEmpty()&&prev.size()<1200){
            var p=q.removeFirst();var s=l.getBlockState(p);
            for(var side:Direction.values()){
                if(!openSide(s,side))continue;
                var n=p.relative(side);
                if(prev.containsKey(n)||!l.hasChunkAt(n))continue;
                var next=l.getBlockState(n);
                if(side==UP&&AllBlocks.FLUID_TANK.has(next)&&l.getFluidState(n.above()).is(Fluids.WATER)){
                    var path=new ArrayList<BlockPos>();
                    for(var step=p;step!=null;step=prev.get(step))path.add(step);
                    Collections.reverse(path);return path;
                }
                if(openSide(next,side.getOpposite())){prev.put(n,p);q.add(n);}
            }
        }
        return null;
    }
}
