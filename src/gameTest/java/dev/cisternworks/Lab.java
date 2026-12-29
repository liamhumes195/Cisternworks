package dev.cisternworks;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.pump.PumpBlockEntity;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.*;
import static net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.*;
import static dev.cisternworks.Cisternworks.*;
import static dev.cisternworks.Cisternworks.Kind.*;
import static net.minecraft.core.Direction.*;


@GameTestHolder("cisternworks_tests")
@PrefixGameTestTemplate(false)
public class Lab {
    static BlockPos at(GameTestHelper t,int x,int y,int z){return t.absolutePos(new BlockPos(x,y,z));}
    static Works set(ServerLevel l,BlockPos p,Kind k){
        l.setBlockAndUpdate(p,k.block().defaultBlockState().setValue(Fixture.FACING,SOUTH));
        return (Works)l.getBlockEntity(p);
    }
    @GameTest(template="lab",timeoutTicks=100)
    public static void variants(GameTestHelper t){
        CLOG.set(0d);var l=t.getLevel();
        for(Kind k:new Kind[]{PORCELAIN_TOILET,GOLDEN_TOILET,INDUSTRIAL_TOILET}){
            BlockPos p=at(t,3+k.ordinal()*4,3,8);
            Works w=set(l,p,k);
            var user=t.makeMockPlayer(GameType.SURVIVAL);user.setPos(Vec3.atCenterOf(p.south()));
            t.assertTrue(w.flush().equals("dry"),"Dry bypass "+k);
            var in=l.getCapability(Capabilities.FluidHandler.BLOCK,p,NORTH);
            var out=l.getCapability(Capabilities.FluidHandler.BLOCK,p,DOWN);
            t.assertTrue(in.fill(new FluidStack(SEWAGE.get(),1000),EXECUTE)==0&&out.fill(new FluidStack(Fluids.WATER,250),EXECUTE)==0,"Port contamination");
            t.assertTrue(in.fill(new FluidStack(Fluids.WATER,1000),EXECUTE)==1000,"Water rejected");
            t.assertTrue(w.sit(user)&&user.getVehicle() instanceof Perch&&w.used,"Seat failure "+k);
            t.assertTrue(w.flush().equals("flushed")&&w.feed==1000-w.cost(),"Flush "+k);
            user.stopRiding();
            var sample=out.drain(1000,EXECUTE);
            t.assertTrue(sample.is(SEWAGE.get())&&sample.getAmount()==w.cost(),"Output "+k);
            System.out.println("CW variant "+k+" sewage mB "+sample.getAmount());
        }
        t.succeed();
    }
    @GameTest(template="lab",timeoutTicks=150)
    public static void reclaim(GameTestHelper t){
        var l=t.getLevel();
        var machine=set(l,at(t,5,3,5),SEWAGE_TREATMENT_MACHINE);
        var filter=set(l,at(t,7,3,5),WATER_FILTER);
        for(Works w:new Works[]{machine,filter})w.port(NORTH).fill(new FluidStack(SEWAGE.get(),1000),EXECUTE);
        t.runAfterDelay(50,()->{
            for(Works w:new Works[]{machine,filter}){
                var f=w.port(SOUTH).drain(1000,EXECUTE);
                t.assertTrue(w.feed==0&&f.is(Fluids.WATER)&&f.getAmount()==(w==machine?1000:750),"Bad clean water yield");
                t.assertTrue(w.storage.extractItem(0,1,false).is(w==machine?FERTILIZER.get():TURD.get()),"Missing solid product");
                System.out.println("CW reclaimed "+w.kind+" "+f.getAmount()+" mB water + solids");
            }
            t.succeed();
        });
    }
    static void pipe(ServerLevel l,BlockPos pos,Direction a,Direction b){
        var s=AllBlocks.FLUID_PIPE.getDefaultState();
        for(Direction dir:Direction.values())s=s.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(dir),dir==a||dir==b);
        l.setBlockAndUpdate(pos,s);
    }
    static void pump(ServerLevel l,BlockPos p){
        l.setBlockAndUpdate(p,AllBlocks.MECHANICAL_PUMP.getDefaultState().setValue(BlockStateProperties.FACING,EAST));
        l.setBlockAndUpdate(p.south(),AllBlocks.COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS,Direction.Axis.X));
        l.setBlockAndUpdate(p.south().west(),AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(BlockStateProperties.FACING,EAST));
    }
    @GameTest(template="lab",timeoutTicks=440)
    public static void mechanical(GameTestHelper t){
        var l=t.getLevel();BlockPos toilet=at(t,8,6,8);
        Works w=set(l,toilet,PORCELAIN_TOILET);
        l.setBlockAndUpdate(toilet,PORCELAIN_TOILET.block().defaultBlockState().setValue(Fixture.FACING,EAST));
        BlockPos source=toilet.west(4),sink=toilet.below().east(4);
        for(BlockPos p:new BlockPos[]{source,sink})l.setBlockAndUpdate(p,AllBlocks.FLUID_TANK.getDefaultState());
        var water=l.getCapability(Capabilities.FluidHandler.BLOCK,source,EAST);
        water.fill(new FluidStack(Fluids.WATER,1000),EXECUTE);
        pipe(l,source.east(),WEST,EAST);pipe(l,toilet.west(),WEST,EAST);
        pipe(l,toilet.below(),UP,EAST);pipe(l,toilet.below().east(),WEST,EAST);pipe(l,sink.west(),WEST,EAST);
        pump(l,source.east(2));pump(l,sink.west(2));
        boolean[] flushed={false};
        t.onEachTick(()->{
            var result=l.getCapability(Capabilities.FluidHandler.BLOCK,sink,WEST).getFluidInTank(0);
            var motor=(PumpBlockEntity)l.getBlockEntity(source.east(2));
            if(t.getTick()%50==0)System.out.println("CW pump rpm "+motor.getSpeed()+" water "+w.feed+" waste "+w.waste+" tank "+result);
            if(w.feed>=1000&&!flushed[0]){
                for(int i=0;i<4;i++)w.flush();
                flushed[0]=true;
            }
            if(flushed[0]&&result.is(SEWAGE.get())&&result.getAmount()==1000&&w.waste==0){
                System.out.println("CW Create pumps delivered "+result+" at "+motor.getSpeed()+" rpm");t.succeed();
            }
        });
    }
    @GameTest(template="lab",batch="recycling",timeoutTicks=520)
    public static void pumpAndTreat(GameTestHelper t){
        var l=t.getLevel();BlockPos p=at(t,4,6,8),drain=p.below();
        var toilet=set(l,p,PORCELAIN_TOILET);
        var machinePos=drain.east(4);var clean=drain.east(8);
        var plant=set(l,machinePos,SEWAGE_TREATMENT_MACHINE);
        l.setBlockAndUpdate(machinePos,plant.getBlockState().setValue(Fixture.FACING,EAST));
        l.setBlockAndUpdate(clean,AllBlocks.FLUID_TANK.getDefaultState());
        pipe(l,drain,UP,EAST);
        for(int x:new int[]{1,3,5,7})pipe(l,drain.east(x),WEST,EAST);
        pump(l,drain.east(2));pump(l,drain.east(6));
        var player=t.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(Vec3.atBottomCenterOf(p.south()));
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WATER_BUCKET));
        toilet.kind.block().interact(l,p,player,net.minecraft.world.InteractionHand.MAIN_HAND);
        t.assertTrue(toilet.feed==1000,"No initial bucket");
        for(int i=0;i<4;i++)t.assertTrue(toilet.flush().equals("flushed"),"Initial flush failed");
        t.onEachTick(()->{
            var result=l.getCapability(Capabilities.FluidHandler.BLOCK,clean,WEST).getFluidInTank(0);
            if(t.getTick()%80==0)System.out.println("CW pump and treat "+toilet.waste+" -> "+plant.feed+"/"+plant.waste+" -> "+result);
            if(result.is(Fluids.WATER)&&result.getAmount()==1000){
                t.assertTrue(toilet.waste==0&&plant.feed==0&&plant.waste==0,"Unaccounted fluid");
                var byproduct=plant.storage.getStackInSlot(0);
                t.assertTrue(byproduct.is(FERTILIZER.get())&&byproduct.getCount()==1,"Missing fertilizer");
                System.out.println("CW powered sewage to treatment to Create tank: 1000 mB water and 1 fertilizer");
                t.succeed();
            }
        });
    }
    @GameTest(template="lab",timeoutTicks=650)
    public static void privacy(GameTestHelper t){
        CLOG.set(0d);ServerLevel l=t.getLevel();var pos=at(t,9,2,5);
        for(int x=4;x<=14;x++)for(int z=3;z<=16;z++){
            t.setBlock(x,1,z,Blocks.STONE);
            if(x==4||x==14||z==3||z==16||z==8&&x!=9)for(int y=2;y<=4;y++)t.setBlock(x,y,z,Blocks.BRICKS);
        }
        BlockPos door=pos.south(3);var state=DOOR.get().defaultBlockState().setValue(DoorBlock.FACING,NORTH);
        l.setBlock(door,state,18);l.setBlock(door.above(),state.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER),18);
        var w=set(l,pos,PORCELAIN_TOILET);w.feed=3000;
        var v=t.spawn(EntityType.VILLAGER,9,2,12);
        boolean[] seen={false,false};
        t.runAfterDelay(6,()->t.assertTrue(Visits.request(l,v,false),"No toilet found"));
        t.onEachTick(()->{
            if(t.getTick()%60==0)System.out.println("CW privacy "+v.position()+" target "+pos+" trip "+Visits.trips.get(v.getUUID())+" gate "+l.getBlockState(door)+" visit "+w.lastVisit);
            if(v.getVehicle() instanceof Perch&&w.used&&l.getBlockState(door).getValue(Stall.LOCK)&&!l.getBlockState(door).getValue(DoorBlock.OPEN))seen[0]=true;
            if(!seen[1]&&w.lastVisit>0&&!v.isPassenger()&&w.waste==250){
                t.assertTrue(seen[0],"No locked seated use");seen[1]=true;
                System.out.println("CW villager sat, locked, flushed and dismounted");
                w.clog=true;
                var plumber=t.spawn(EntityType.VILLAGER,9,2,10);
                plumber.setVillagerData(plumber.getVillagerData().setProfession(PLUMBER.get()));
                t.assertTrue(Visits.request(l,plumber,true),"No repair target");
            }
            if(seen[1]&&!w.clog){System.out.println("CW plumber repaired");t.succeed();}
        });
    }
}
