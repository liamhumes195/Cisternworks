package dev.cisternworks;

import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.gametest.*;
import static dev.cisternworks.Cisternworks.*;
import static dev.cisternworks.Cisternworks.Kind.*;

@GameTestHolder("cisternworks_tests")
@PrefixGameTestTemplate(false)
public class SurvivalLab {
    @GameTest(template="lab",batch="fixtures",timeoutTicks=120)
    public static void fixtures(GameTestHelper t){
        var l=t.getLevel();var p=Lab.at(t,7,3,7);
        var user=t.makeMockPlayer(GameType.SURVIVAL);
        var hand=InteractionHand.MAIN_HAND;
        java.util.function.BiConsumer<Works,ItemStack> click=(w,item)->{
            user.setPos(Vec3.atBottomCenterOf(w.getBlockPos().south()));
            user.setItemInHand(hand,item);
            w.kind.block().interact(l,w.getBlockPos(),user,hand);
        };
        var septic=Lab.set(l,p,SEPTIC_TANK);
        click.accept(septic,BUCKET.toStack());
        t.assertTrue(septic.feed==1000&&user.getMainHandItem().is(Items.BUCKET),"Septic fill");
        click.accept(septic,new ItemStack(Items.BUCKET));
        t.assertTrue(septic.feed==0&&user.getMainHandItem().is(BUCKET.get()),"Septic withdrawal");
        var urinal=Lab.set(l,p.west(),URINAL);
        CLOG.set(0d);
        click.accept(urinal,new ItemStack(Items.WATER_BUCKET));click.accept(urinal,ItemStack.EMPTY);
        t.assertTrue(urinal.feed==875&&urinal.waste==125,"Urinal volume");
        var tub=Lab.set(l,p.east(),BATHTUB);
        click.accept(tub,new ItemStack(Items.WATER_BUCKET));click.accept(tub,ItemStack.EMPTY);
        t.assertTrue(user.getVehicle() instanceof Perch,"Bath seating");
        user.stopRiding();user.setShiftKeyDown(true);
        click.accept(tub,ItemStack.EMPTY);user.setShiftKeyDown(false);
        t.assertTrue(tub.waste==1000&&tub.feed==0,"Tub drain");
        var soap=Lab.set(l,p.east(2),SOAP_DISPENSER);
        var dryer=Lab.set(l,p.west(2),HAND_DRYER);
        user.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON,160));
        user.setTicksFrozen(50);
        click.accept(soap,ItemStack.EMPTY);click.accept(dryer,ItemStack.EMPTY);
        t.assertTrue(!user.hasEffect(net.minecraft.world.effect.MobEffects.POISON)&&user.getTicksFrozen()==0&&soap.stage()==1&&dryer.stage()==1,"Hand care");
        var taps=new Works[]{Lab.set(l,p.east(3),SINK),Lab.set(l,p.west(3),SHOWER)};
        for(var tap:taps){
            click.accept(tap,new ItemStack(Items.WATER_BUCKET));click.accept(tap,ItemStack.EMPTY);
            t.assertTrue(tap.active&&tap.stage()==1,"Tap start");
        }
        t.runAfterDelay(36,()->{
            for(var tap:taps){
                t.assertTrue(tap.waste>0&&tap.feed+tap.waste==1000,"Tap conservation");
                click.accept(tap,ItemStack.EMPTY);
                t.assertTrue(!tap.active&&tap.stage()==0,"Tap stop");
            }
            t.assertTrue(soap.stage()==0&&dryer.stage()==0,"Accessory reset");
            System.out.println("CW survival fixtures: septic bucket, urinal, bath, soap, dryer, sink, shower passed");
            t.succeed();
        });
    }
    @GameTest(template="lab",batch="survival",timeoutTicks=120)
    public static void twoUsers(GameTestHelper t){
        CLOG.set(0d);
        var l=t.getLevel();var p=Lab.at(t,10,3,8);
        var a=t.makeMockPlayer(GameType.SURVIVAL);var b=t.makeMockPlayer(GameType.SURVIVAL);
        a.setPos(Vec3.atBottomCenterOf(p.south()));b.setPos(Vec3.atBottomCenterOf(p.south(4)));
        var door=p.south(3);var block=DOOR.get();
        l.setBlockAndUpdate(door.below(),Blocks.STONE.defaultBlockState());
        l.setBlock(door,block.defaultBlockState(),18);
        l.setBlock(door.above(),block.defaultBlockState().setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER),18);
        var hit=new BlockHitResult(Vec3.atCenterOf(door),Direction.NORTH,door,false);
        a.setShiftKeyDown(true);
        block.useWithoutItem(l.getBlockState(door),l,door,a,hit);
        t.assertTrue(l.getBlockState(door.above()).getValue(Stall.LOCK),"Inside lock failed");
        b.setShiftKeyDown(true);block.useWithoutItem(l.getBlockState(door),l,door,b,hit);
        t.assertTrue(l.getBlockState(door).getValue(Stall.LOCK)&&!l.getBlockState(door).getValue(DoorBlock.OPEN),"Lock bypass from outside");
        block.useWithoutItem(l.getBlockState(door),l,door,a,hit);
        a.setShiftKeyDown(false);b.setShiftKeyDown(false);
        block.useWithoutItem(l.getBlockState(door),l,door,b,hit);
        t.assertTrue(l.getBlockState(door).getValue(DoorBlock.OPEN),"Lock did not release");
        var w=Lab.set(l,p,INDUSTRIAL_TOILET);
        a.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.WATER_BUCKET));
        w.kind.block().interact(l,p,a,InteractionHand.MAIN_HAND);
        t.assertTrue(w.feed==1000&&a.getMainHandItem().is(Items.BUCKET),"Survival water cost");
        a.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        w.kind.block().interact(l,p,a,InteractionHand.MAIN_HAND);
        w.kind.block().interact(l,p,b,InteractionHand.MAIN_HAND);
        t.assertTrue(a.isPassenger()&&!b.isPassenger()&&w.waste==0,"Privacy breach");
        w.kind.block().interact(l,p,a,InteractionHand.MAIN_HAND);
        t.assertTrue(w.waste==125&&!a.isPassenger(),"Survival flush failed");
        var lid=Lab.set(l,p.east(3),MANHOLE_COVER);
        lid.kind.block().interact(l,lid.getBlockPos(),a,InteractionHand.MAIN_HAND);
        t.assertTrue(lid.stage()==1&&l.noCollision(a,new AABB(lid.getBlockPos()).deflate(.2,0,.2)),"Manhole not passable");
        System.out.println("CW two survival mock players: lock, exclusion, water cost, flush, open manhole OK");
        t.succeed();
    }
}
