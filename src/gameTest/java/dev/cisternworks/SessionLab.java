package dev.cisternworks;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.*;
import net.minecraft.server.network.CommonListenerCookie;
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
public final class SessionLab {
    // Local Netty channels exercise two distinct player sessions without exposing a public port.
    static ServerPlayer login(ServerLevel l,String name){
        var cookie=CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(),name),false);
        var user=new ServerPlayer(l.getServer(),l,cookie.gameProfile(),cookie.clientInformation());
        var connection=new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(connection);
        l.getServer().getPlayerList().placeNewPlayer(connection,user,cookie);
        user.setGameMode(GameType.SURVIVAL);
        return user;
    }
    static void click(ServerPlayer user,BlockPos pos){
        var hit=new BlockHitResult(Vec3.atCenterOf(pos),Direction.SOUTH,pos,false);
        user.gameMode.useItemOn(user,user.level(),user.getMainHandItem(),InteractionHand.MAIN_HAND,hit);
    }
    @GameTest(template="lab",batch="sessions",timeoutTicks=140)
    public static void survivalSessions(GameTestHelper t){
        var l=t.getLevel();var list=l.getServer().getPlayerList();int old=list.getViewDistance();list.setViewDistance(2);
        var a=login(l,"CwResident");var b=login(l,"CwVisitor");
        try{
            CLOG.set(0d);
            var pos=Lab.at(t,7,2,8);var door=pos.south(3);
            for(var p:BlockPos.betweenClosed(pos.below().west(),door.below().south(2).east()))l.setBlockAndUpdate(p,Blocks.STONE.defaultBlockState());
            var seat=Lab.set(l,pos,PORCELAIN_TOILET);
            var s=DOOR.get().defaultBlockState().setValue(DoorBlock.FACING,Direction.NORTH);
            l.setBlock(door,s,18);l.setBlock(door.above(),s.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER),18);
            a.connection.teleport(pos.getX()+.5,pos.getY(),pos.getZ()+1.5,180,20);
            b.connection.teleport(pos.getX()+.5,pos.getY(),pos.getZ()+4.5,180,20);
            t.assertTrue(a.gameMode.getGameModeForPlayer()==GameType.SURVIVAL&&b.gameMode.getGameModeForPlayer()==GameType.SURVIVAL,"Session mode");
            a.setShiftKeyDown(true);click(a,door);a.setShiftKeyDown(false);click(b,door);
            t.assertTrue(l.getBlockState(door).getValue(Stall.LOCK)&&!l.getBlockState(door).getValue(DoorBlock.OPEN),"Network lock");
            a.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.WATER_BUCKET));click(a,pos);
            t.assertTrue(a.getMainHandItem().is(Items.BUCKET)&&seat.feed==1000,"Bucket not consumed");
            a.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);click(a,pos);
            b.connection.teleport(pos.getX()+1.5,pos.getY(),pos.getZ()+1.5,180,20);
            click(b,pos);
            t.assertTrue(a.isPassenger()&&!b.isPassenger()&&seat.waste==0,"Concurrent riders");
            click(a,pos);
            t.assertTrue(!a.isPassenger()&&seat.waste==250&&seat.feed==750,"Server flush");
            var indicator=Lab.set(l,pos.west(),INDICATOR);
            for(Kind kind:new Kind[]{GOLDEN_TOILET,INDUSTRIAL_TOILET}){
                var other=Lab.set(l,pos,kind);
                a.connection.teleport(pos.getX()+.5,pos.getY(),pos.getZ()+1.5,180,20);
                a.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.WATER_BUCKET));
                click(a,pos);
                t.assertTrue(a.getMainHandItem().is(Items.BUCKET)&&other.feed==1000,"Water cost "+kind);
                a.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                click(a,pos);click(b,pos);
                t.assertTrue(a.isPassenger()&&!b.isPassenger()&&other.waste==0&&indicator.stage()==1,"Occupancy "+kind);
                click(a,pos);
                t.assertTrue(!a.isPassenger()&&other.waste==other.cost()&&other.feed==1000-other.cost(),"Flush "+kind);
            }
            System.out.println("CW two simultaneous embedded survival sessions passed with "+list.getPlayerCount()+" connected");
            t.succeed();
        }finally{
            list.remove(b);list.remove(a);list.setViewDistance(old);
        }
    }
}
