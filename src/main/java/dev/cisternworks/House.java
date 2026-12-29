package dev.cisternworks;

import com.simibubi.create.AllBlocks;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import static dev.cisternworks.Cisternworks.*;
import static dev.cisternworks.Cisternworks.Kind.*;
import static net.minecraft.core.Direction.*;
import static net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.*;

/** A private extension fitted to a bedroom's actual wall, during the feature phase only. */
record House(LevelAccessor level,BlockPos entry,Direction out) {
    BlockPos at(int across,int height,int depth){
        return entry.relative(out,depth).relative(out.getClockWise(),across).above(height);
    }
    void put(int x,int y,int z,BlockState s){level.setBlock(at(x,y,z),s,18);}
    void put(int x,int y,int z,Block b){put(x,y,z,b.defaultBlockState());}
    void place(int x,int y,int z,Kind kind,Direction face){
        put(x,y,z,kind.block().defaultBlockState().setValue(Fixture.FACING,face));
    }
    static boolean wall(BlockState s){
        return s.is(BlockTags.PLANKS)||s.is(BlockTags.LOGS)||s.is(Blocks.COBBLESTONE)||s.is(Blocks.MOSSY_COBBLESTONE)
            ||s.is(Blocks.SANDSTONE)||s.is(Blocks.SMOOTH_SANDSTONE)||s.is(Blocks.CUT_SANDSTONE)||s.is(Blocks.SNOW_BLOCK)
            ||s.is(Blocks.YELLOW_TERRACOTTA)||s.is(Blocks.TERRACOTTA)||s.is(Blocks.ORANGE_TERRACOTTA)||s.is(Blocks.WHITE_TERRACOTTA)||s.is(Blocks.PACKED_ICE)
            ||s.is(Blocks.GLASS_PANE)||s.is(Blocks.GLASS);
    }
    boolean fits(ChunkPos chunk){
        for(int x:new int[]{-2,2})for(int z:new int[]{-1,4})if(!new ChunkPos(at(x,0,z)).equals(chunk))return false;
        if(entry.getY()-4<level.getMinBuildHeight()||entry.getY()+8>=level.getMaxBuildHeight())return false;
        if(!wall(level.getBlockState(entry))||!wall(level.getBlockState(entry.above())))return false;
        for(int y=0;y<=1;y++)if(!level.getBlockState(at(0,y,-1)).isAir())return false;
        if(!level.getBlockState(at(0,-1,-1)).isFaceSturdy(level,at(0,-1,-1),UP))return false;
        for(int x=-2;x<=2;x++)for(int z=1;z<=4;z++)for(int y=-4;y<=8;y++){
            var s=level.getBlockState(at(x,y,z));
            if(s.hasBlockEntity()||!s.getFluidState().isEmpty())return false;
            // Taiga houses have a projecting log eave and shutters beside the bedroom.
            if(z==1&&(s.is(BlockTags.WOODEN_TRAPDOORS)||s.is(BlockTags.LOGS)
                    ||y>=2&&(s.is(BlockTags.STAIRS)||s.is(BlockTags.SLABS)||s.is(BlockTags.PLANKS))))continue;
            if(!Waterworks.natural(s)||y>0&&s.isSolid()||y==-3&&s.isAir())return false;
        }
        return true;
    }
    static int upgrade(LevelAccessor l,ChunkPos cp,String village){return upgrade(l,cp,village,null);}
    static int upgrade(LevelAccessor l,ChunkPos cp,String village,Mains mains){
        var chunk=l.getChunk(cp.x,cp.z);
        int count=0;
        List<BlockPos> used=new ArrayList<>();
        for(int i=0;i<chunk.getSectionsCount();i++){
            var section=chunk.getSection(i);
            if(section.hasOnlyAir()||!section.maybeHas(s->s.getBlock() instanceof BedBlock))continue;
            int bottom=chunk.getSectionYFromSectionIndex(i)*16;
            for(int y=0;y<16;y++)for(int x=0;x<16;x++)for(int z=0;z<16;z++){
                var s=section.getBlockState(x,y,z);
                if(!(s.getBlock() instanceof BedBlock)||s.getValue(BedBlock.PART)!=BedPart.HEAD)continue;
                var bed=new BlockPos(cp.getMinBlockX()+x,bottom+y,cp.getMinBlockZ()+z);
                if(used.stream().anyMatch(p->p.distSqr(bed)<64))continue;
                House h=find(l,bed,cp);
                if(h!=null){h.build(village);
                    if(mains!=null)mains.branch(h.at(0,-3,4));
                    used.add(bed);count++;}
            }
        }
        return count;
    }
    static House find(LevelAccessor l,BlockPos bed,ChunkPos cp){
        for(Direction dir:Direction.Plane.HORIZONTAL)for(int distance=1;distance<=4;distance++)for(int dx:new int[]{0,1,-1,2,-2}){
            BlockPos p=bed.relative(dir,distance).relative(dir.getClockWise(),dx);
            House h=new House(l,p,dir);
            if(!h.fits(cp))continue;
            boolean clear=true;
            for(int n=1;n<distance;n++)if(!l.getBlockState(p.relative(dir,-n)).isAir())clear=false;
            if(clear)return h;
        }
        return null;
    }
    void build(String village){
        Block wall=switch(village){
            case "desert"->Blocks.SMOOTH_SANDSTONE;
            case "savanna"->Blocks.ACACIA_PLANKS;
            case "taiga"->Blocks.SPRUCE_PLANKS;
            case "snowy"->Blocks.SNOW_BLOCK;
            default->Blocks.OAK_PLANKS;
        };
        Block beam=village.equals("desert")?Blocks.CUT_SANDSTONE:Blocks.STRIPPED_SPRUCE_LOG;
        for(int x=-2;x<=2;x++)for(int z=1;z<=4;z++){
            for(int y=-3;y<-1;y++)put(x,y,z,Blocks.STONE_BRICKS);
            put(x,-1,z,TILES.get((x+z)%2==0?DyeColor.CYAN:DyeColor.WHITE).get());
            for(int y=0;y<=2;y++)put(x,y,z,Math.abs(x)==2?(z==4||z==1?beam:y==1?Blocks.GLASS:wall):z==4?wall:Blocks.AIR);
            put(x,3,z,wall);
            if(z==1&&x!=0)for(int y=0;y<=2;y++)put(x,y,1,wall);
        }
        var door=DOOR.get().defaultBlockState().setValue(DoorBlock.FACING,out);
        put(0,0,0,door);put(0,1,0,door.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER));
        put(0,-1,0,wall);put(0,2,1,Blocks.SEA_LANTERN);
        place(0,0,3,PORCELAIN_TOILET,out.getOpposite());
        place(-1,0,3,SINK,out.getOpposite());
        place(1,0,3,TOILET_PAPER_HOLDER,out.getOpposite());
        place(-1,1,2,SOAP_DISPENSER,out.getClockWise());
        place(1,1,2,HAND_DRYER,out.getCounterClockWise());
        // A service cistern below the bathroom connects to the village's common supply.
        for(int z=1;z<=4;z++){
            for(int x=-2;x<=2;x++){
                int top=5-Math.abs(x);
                for(int y=3;y<top;y++)put(x,y,z,wall);
                put(x,top,z,x==0?beam.defaultBlockState():Waterworks.step(Waterworks.stairs(village),x>0?out.getCounterClockWise():out.getClockWise()));
            }
        }
        for(int sign:new int[]{-1,1}){
            put(sign,1,4,Blocks.GLASS);put(sign,2,4,beam);
            put(sign,3,4,beam);
        }
        put(0,-3,4,AllBlocks.FLUID_TANK.get());
        place(1,-1,2,SEWER_GRATE,out);
        put(1,-1,2,level.getBlockState(at(1,-1,2)).setValue(Fixture.STAGE,4));
        place(1,-2,2,SEWAGE_TREATMENT_MACHINE,out.getOpposite());
        var pipes=new HashSet<BlockPos>();
        for(int y=-2;y<=0;y++)pipes.add(at(0,y,4));
        pipes.add(at(-1,0,4));
        for(int x=-1;x<=0;x++)for(int y=-2;y<=-1;y++)pipes.add(at(x,y,3));
        pipes.add(at(1,-2,3));
        for(var p:pipes){
            var state=AllBlocks.FLUID_PIPE.getDefaultState();
            for(Direction dir:Direction.values()){
                var next=p.relative(dir);
                boolean on=pipes.contains(next)&&!(p.getY()<entry.getY()&&dir.getAxis()==out.getAxis()&&!next.equals(at(1,-2,2)))||next.equals(at(0,-3,4))||next.equals(at(1,-2,2))
                        ||next.equals(at(0,0,3))||next.equals(at(-1,0,3));
                state=state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(dir),on);
            }
            if(p.getY()==entry.getY()||p.getY()==entry.getY()-1)state=Waterworks.sealed(state);
            level.setBlock(p,state,18);
        }
    }
    static void cycle(Works grate){
        Level l=grate.getLevel();Direction out=grate.front();
        House h=new House(l,grate.getBlockPos().above().relative(out,-2).relative(out.getClockWise(),-1),out);
        if(!l.hasChunksAt(h.at(-2,-3,0),h.at(2,7,4)))return;
        if(!(l.getBlockEntity(h.at(1,-2,2)) instanceof Works w)||w.kind!=SEWAGE_TREATMENT_MACHINE)return;
        if(grate.stage()==4){
            if(l.getBlockEntity(h.at(1,0,3)) instanceof Works paper&&paper.kind==TOILET_PAPER_HOLDER)
                paper.storage.insertItem(0,new ItemStack(PAPER.get(),24),false);
            grate.stage(5);
        }
        var tankPos=h.at(0,-3,4);
        var tank=l.getCapability(Capabilities.FluidHandler.BLOCK,tankPos,UP);
        if(tank==null)return;
        int fromTower=Mains.deliver(l,grate,tankPos,tank);
        // Backup in an isolated chunk is a slow well, never a second tower.
        if(fromTower==0&&grate.route==null)tank.fill(new FluidStack(Fluids.WATER,250),EXECUTE);
        boolean connected=true;
        for(int y=-2;y<=0;y++)connected&=h.pipe(0,y,4);
        for(int x=0;x>=-1;x--){
            if(!(l.getBlockEntity(h.at(x,0,3)) instanceof Works f)||f.front()!=out.getOpposite()||!(f.kind.toilet()||f.kind.tap()))continue;
            if(connected&&h.pipe(x,0,4)){
                int n=f.input.fill(tank.drain(new FluidStack(Fluids.WATER,500),SIMULATE),SIMULATE);
                if(n>0)f.input.fill(tank.drain(new FluidStack(Fluids.WATER,n),EXECUTE),EXECUTE);
            }
            if(h.pipe(x,-1,3)&&h.pipe(x,-2,3)&&h.pipe(0,-2,3)&&h.pipe(1,-2,3)){
                int n=w.input.fill(f.output.drain(500,SIMULATE),SIMULATE);
                if(n>0)w.input.fill(f.output.drain(n,EXECUTE),EXECUTE);
            }
        }
        int n=tank.fill(w.output.drain(1000,SIMULATE),SIMULATE);
        if(n>0)tank.fill(w.output.drain(n,EXECUTE),EXECUTE);
    }
    boolean pipe(int x,int y,int z){return Waterworks.conduit(level.getBlockState(at(x,y,z)));}
}
