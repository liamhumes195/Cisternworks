package dev.cisternworks;

import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.npc.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.*;
import static dev.cisternworks.Cisternworks.*;
import static dev.cisternworks.Cisternworks.Kind.*;

@GameTestHolder("cisternworks_tests")
@PrefixGameTestTemplate(false)
public class CareLab {
    @GameTest(template="lab",batch="upkeep",timeoutTicks=80)
    public static void maintenance(GameTestHelper t){
        var l=t.getLevel();var p=Lab.at(t,9,3,9);
        var w=Lab.set(l,p,PORCELAIN_TOILET);
        w.feed=4000;w.waste=1000;w.clog=true;
        l.setBlockAndUpdate(p.south().below(),Blocks.BRICKS.defaultBlockState());
        l.setBlockAndUpdate(p.south(),Blocks.GOLD_BLOCK.defaultBlockState());
        t.assertTrue(w.flush().equals("clog")&&w.waste==1000&&l.getBlockState(p.south()).is(Blocks.GOLD_BLOCK),"Unsafe overflow");
        l.removeBlock(p.south(),false);
        t.assertTrue(w.flush().equals("overflow")&&w.waste==0&&l.getBlockState(p.south()).is(LIQUID.get()),"Missing overflow");
        var player=t.makeMockPlayer(GameType.SURVIVAL);player.setPos(Vec3.atCenterOf(p.east()));
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,PLUNGER.toStack());
        w.kind.block().interact(l,p,player,net.minecraft.world.InteractionHand.MAIN_HAND);
        t.assertTrue(!w.clog,"Plunger failed");
        w.dirt=6;t.assertTrue(!w.ready(),"Dirty toilet usable");
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Items.BRUSH));
        w.kind.block().interact(l,p,player,net.minecraft.world.InteractionHand.MAIN_HAND);
        t.assertTrue(w.ready(),"Brush failed");
        var holder=Lab.set(l,p.west(),TOILET_PAPER_HOLDER);
        holder.storage.insertItem(0,new ItemStack(PAPER.get(),2),false);
        t.assertTrue(w.sit(player)&&holder.storage.getStackInSlot(0).getCount()==1&&w.dirt==1,"Paper consumption");
        var tag=w.saveWithFullMetadata(l.registryAccess());
        var restored=new Works(p,w.getBlockState());restored.loadWithComponents(tag,l.registryAccess());
        t.assertTrue(restored.feed==4000&&restored.used&&restored.dirt==1,"Save/load failed");
        var safe=new net.minecraft.nbt.CompoundTag();w.writeSafe(safe,l.registryAccess());
        t.assertTrue(safe.isEmpty(),"Resource duplication");
        player.stopRiding();t.succeed();
    }
    @GameTest(template="lab",batch="automatic",timeoutTicks=850)
    public static void automaticQueue(GameTestHelper t){
        var l=t.getLevel();CLOG.set(0d);l.setDayTime(2000);
        for(int x=4;x<14;x++)for(int z=4;z<15;z++){
            t.setBlock(x,1,z,Blocks.STONE);
            if(x==4||x==13||z==4||z==14)for(int y=2;y<5;y++)t.setBlock(x,y,z,Blocks.STONE);
        }
        var w=Lab.set(l,Lab.at(t,9,2,6),GOLDEN_TOILET);w.feed=4000;w.clog=true;
        var plumber=t.spawn(EntityType.VILLAGER,9,2,9);
        plumber.setVillagerData(plumber.getVillagerData().setProfession(PLUMBER.get()).setLevel(2));
        plumber.getPersistentData().putLong("cwNext",l.getGameTime()+2000);
        var a=t.spawn(EntityType.VILLAGER,7,2,11);
        var b=t.spawn(EntityType.VILLAGER,11,2,11);
        for(var person:new Villager[]{a,b})person.getPersistentData().putLong("cwNext",l.getGameTime()+150);
        boolean[] seen=new boolean[3];
        t.onEachTick(()->{
            if(a.getVehicle() instanceof Perch)seen[0]=true;
            if(b.getVehicle() instanceof Perch)seen[1]=true;
            if(w.queue.size()==2)seen[2]=true;
            t.assertTrue(!a.isPassenger()||!b.isPassenger(),"Concurrent occupancy");
            if(t.getTick()%100==0)System.out.println("CW automatic repair/queue "+w.clog+" "+w.queue.size()+" "+w.waste+" "+plumber.getVillagerData());
            if(w.waste==500&&seen[0]&&seen[1]&&seen[2]&&w.queue.isEmpty()&&!w.clog){
                System.out.println("CW AI scheduler repaired clog and queued two visits");t.succeed();
            }
        });
    }
}
