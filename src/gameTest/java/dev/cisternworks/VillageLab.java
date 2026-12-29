package dev.cisternworks;

import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
import net.neoforged.neoforge.gametest.*;
import static dev.cisternworks.Cisternworks.*;
import static dev.cisternworks.Cisternworks.Kind.*;

@GameTestHolder("cisternworks_tests")
@PrefixGameTestTemplate(false)
public class VillageLab {
    static BlockPos base(GameTestHelper t){
        var p=t.absolutePos(new BlockPos(0,7,0));
        return new BlockPos((p.getX()+15)&~15,p.getY(),(p.getZ()+15)&~15);
    }
    static void ground(ServerLevel l,BlockPos o){
        for(BlockPos pos:BlockPos.betweenClosed(o.below(5),o.offset(15,0,15)))l.setBlock(pos,Blocks.DIRT.defaultBlockState(),18);
    }
    static void house(GameTestHelper t,String style){
        var l=t.getLevel();var o=base(t);ground(l,o);
        var path="village/"+style+"/houses/"+style+"_small_house_1";
        var template=l.getStructureManager().get(ResourceLocation.withDefaultNamespace(path)).orElseThrow();
        var start=o.offset(5,0,5);
        template.placeInWorld(l,start,start,new StructurePlaceSettings().setIgnoreEntities(true),l.random,18);
        var cp=new ChunkPos(o);
        boolean ok=House.upgrade(l,cp,style)>0;
        if(!ok){
            for(int z=0;z<16;z++){
                String line="";for(int x=0;x<16;x++){
                    var b=l.getBlockState(o.offset(x,1,z));
                    line+=b.getBlock() instanceof BedBlock?"B":b.isAir()?".":House.wall(b)?"#":"?";
                }
                System.out.println("CW layout "+style+" "+line);
            }
        }
        t.assertTrue(ok,"No upgrade in "+style);
        Works seat=null,plant=null;
        for(BlockPos p:BlockPos.betweenClosed(o.below(3),o.offset(15,5,15))){
            if(l.getBlockEntity(p) instanceof Works w){
                if(w.kind.toilet())seat=w;
                if(w.kind==SEWAGE_TREATMENT_MACHINE)plant=w;
            }
        }
        t.assertTrue(seat!=null&&plant!=null,"Missing plumbing");
        Works toilet=seat,machine=plant;
        var behind=seat.getBlockPos().relative(seat.front().getOpposite());
        t.assertTrue(com.simibubi.create.AllBlocks.ENCASED_FLUID_PIPE.has(l.getBlockState(behind))&&
            com.simibubi.create.AllBlocks.ENCASED_FLUID_PIPE.has(l.getBlockState(seat.getBlockPos().below())),"Exposed pipe opening "+style);
        t.runAfterDelay(155,()->{
            System.out.println("CW house "+style+" tank to toilet "+toilet.feed);
            t.assertTrue(toilet.feed>=1000,"Tower disconnected "+style);
            for(int i=0;i<4;i++)toilet.flush();
        });
        t.runAfterDelay(315,()->{
            System.out.println("CW house "+style+" waste "+toilet.waste+" plant "+machine.feed+" fertilizer "+machine.storage.getStackInSlot(0));
            t.assertTrue(toilet.waste==0&&machine.storage.getStackInSlot(0).is(FERTILIZER.get()),"Broken sewer "+style);
            t.succeed();
        });
    }
    @GameTest(template="village",timeoutTicks=350,batch="houses") public static void plains(GameTestHelper t){house(t,"plains");}
    @GameTest(template="village",timeoutTicks=350,batch="houses") public static void desert(GameTestHelper t){house(t,"desert");}
    @GameTest(template="village",timeoutTicks=350,batch="houses") public static void savanna(GameTestHelper t){house(t,"savanna");}
    @GameTest(template="village",timeoutTicks=350,batch="houses") public static void taiga(GameTestHelper t){house(t,"taiga");}
    @GameTest(template="village",timeoutTicks=350,batch="houses") public static void snowy(GameTestHelper t){house(t,"snowy");}
    @GameTest(template="village",timeoutTicks=210,batch="houses")
    public static void district(GameTestHelper t){
        var l=t.getLevel();var o=base(t);ground(l,o);
        var p=o.offset(4,1,6);l.setBlockAndUpdate(p,Blocks.DIAMOND_BLOCK.defaultBlockState());
        t.assertTrue(!Waterworks.build(l,o,"plains",true)&&l.getBlockState(p).is(Blocks.DIAMOND_BLOCK),"Blocked site overwritten");
        l.removeBlock(p,false);
        t.assertTrue(Waterworks.build(l,o,"plains",true),"Failed district");
        for(int x:new int[]{3,9}){
            t.assertTrue(l.getBlockState(o.offset(x,0,8)).is(MANHOLE_COVER.block()),"No access lid");
            for(int y=-4;y<0;y++)t.assertTrue(l.getBlockState(o.offset(x,y,8)).is(Blocks.LADDER),"Broken ladder");
        }
        t.runAfterDelay(160,()->{
            var fixture=(Works)l.getBlockEntity(o.offset(2,1,2));
            System.out.println("CW village tower mB "+fixture.feed);
            t.assertTrue(fixture.feed>0,"No gravity supply");t.succeed();
        });
    }
}
