package dev.cisternworks;

import net.minecraft.client.*;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import java.nio.file.*;
import static dev.cisternworks.Cisternworks.*;
import static dev.cisternworks.Cisternworks.Kind.*;
import static net.minecraft.core.Direction.*;

@EventBusSubscriber(modid=ID,value=Dist.CLIENT)
public final class Showroom {
    static int ticks,wait,naturalTicks;
    static boolean creating;
    static volatile boolean seated;
    static net.minecraft.world.entity.npc.Villager resident;
    static void start(Minecraft mc){
        creating=true;
        var settings=new LevelSettings("Cisternworks survey",GameType.CREATIVE,false,net.minecraft.world.Difficulty.NORMAL,true,new GameRules(),WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel("CisternworksSurvey"+System.currentTimeMillis(),settings,
            new net.minecraft.world.level.levelgen.WorldOptions(12345L,true,false),access->{
                var normal=net.minecraft.world.level.levelgen.presets.WorldPresets.createNormalWorldDimensions(access);
                var plains=access.registryOrThrow(net.minecraft.core.registries.Registries.BIOME).getHolderOrThrow(net.minecraft.world.level.biome.Biomes.PLAINS);
                var noise=access.registryOrThrow(net.minecraft.core.registries.Registries.NOISE_SETTINGS).getHolderOrThrow(net.minecraft.world.level.levelgen.NoiseGeneratorSettings.OVERWORLD);
                return normal.replaceOverworldGenerator(access,new net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator(new net.minecraft.world.level.biome.FixedBiomeSource(plains),noise));
            },mc.screen);
    }
    static BlockPos o=new BlockPos(0,175,0);
    static final Path shots=Path.of("../dist/screenshots");
    static void setup(ServerLevel l,ServerPlayer player){
        player.setGameMode(GameType.SPECTATOR);
        l.setDayTime(2200);l.setWeatherParameters(20000,0,false,false);
        l.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false,l.getServer());
        for(int x=-26;x<36;x++)for(int z=-20;z<38;z++)l.setBlock(o.offset(x,-1,z),Blocks.GRASS_BLOCK.defaultBlockState(),18);
        Waterworks.build(l,o,"plains",false);
        for(int x=-12;x<=-2;x++)for(int z=2;z<=10;z++){
            var p=o.offset(x,0,z);
            l.setBlock(p,TILES.get((x+z)%2==0?net.minecraft.world.item.DyeColor.WHITE:net.minecraft.world.item.DyeColor.LIGHT_GRAY).get().defaultBlockState(),18);
            for(int y=1;y<=5;y++)l.setBlock(p.above(y),(z==2||x==-12||x==-2?y==4?Blocks.SMOOTH_QUARTZ:y==5?Blocks.SPRUCE_PLANKS:TILES.get(net.minecraft.world.item.DyeColor.CYAN).get():Blocks.AIR).defaultBlockState(),18);
        }
        for(int x=-11;x<=-3;x++){
            var p=o.offset(x,3,2);
            l.setBlock(p,x%3==0?Blocks.SEA_LANTERN.defaultBlockState():Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS,Direction.Axis.X),18);
        }
        for(int i=0;i<3;i++){
            var s=Lab.set(l,o.offset(-9+i*2,1,3),Kind.values()[i]);
            s.feed=4000;
        }
        for(int x:new int[]{-10,-8,-6})Lab.set(l,o.offset(x,1,3),TOILET_PAPER_HOLDER);
        var sink=Lab.set(l,o.offset(-4,1,3),SINK);sink.feed=4000;sink.active=true;sink.wake(2);
        Lab.set(l,o.offset(-3,1,3),SOAP_DISPENSER);
        var shower=Lab.set(l,o.offset(-11,1,3),SHOWER);shower.feed=4000;shower.active=true;shower.wake(2);
        l.setBlock(shower.getBlockPos().above(),shower.getBlockState().setValue(Fixture.STAGE,5),18);
        Lab.set(l,o.offset(-11,1,5),BATHTUB).stage(1);
        player.connection.teleport(-6.7,176.5,8.5,178,14);
    }
    static void camera(Minecraft mc,double x,double y,double z,float yaw,float pitch){
        var id=mc.player.getUUID();var server=mc.getSingleplayerServer();
        server.execute(()->server.getPlayerList().getPlayer(id).connection.teleport(x,y,z,yaw,pitch));
    }
    static void shot(Minecraft mc,String name)throws Exception{
        Files.createDirectories(shots);
        try(var frame=Screenshot.takeScreenshot(mc.getMainRenderTarget())){frame.writeToFile(shots.resolve(name+".png"));}
        System.out.println("CW screenshot "+name+" FPS "+mc.getFps());
    }
    static void pose(Minecraft mc,double x,double y,double z,float yaw,float pitch){
        mc.options.hideGui=true;
        if(mc.screen instanceof net.minecraft.client.gui.screens.ChatScreen)mc.setScreen(null);
        mc.gui.getChat().clearMessages(false);
        mc.player.moveTo(x,y,z,yaw,pitch);mc.player.setDeltaMovement(0,0,0);
        mc.player.yRotO=yaw;mc.player.xRotO=pitch;
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post e)throws Exception{
        if(!Boolean.getBoolean("cisternworks.capture"))return;
        var mc=Minecraft.getInstance();
        if(mc.level==null||mc.player==null||mc.getSingleplayerServer()==null){
            if(!creating&&mc.getOverlay()==null&&mc.screen instanceof net.minecraft.client.gui.screens.TitleScreen)start(mc);
            if(++wait==4800)mc.stop();
            return;
        }
        if(!creating)return;
        if(ticks==108&&(mc.level.getBlockState(o.offset(-9,1,3)).getBlock()!=PORCELAIN_TOILET.block()||!mc.levelRenderer.isSectionCompiled(o.offset(-9,1,3)))&&wait++<1600)return;
        ticks++;
        var id=mc.player.getUUID();var server=mc.getSingleplayerServer();
        if(ticks==1){
            mc.options.hideGui=true;mc.options.renderDistance().set(6);mc.options.simulationDistance().set(5);
            mc.options.graphicsMode().set(GraphicsStatus.FAST);mc.options.cloudStatus().set(CloudStatus.OFF);
            mc.options.framerateLimit().set(50);mc.options.fov().set(64);mc.options.pauseOnLostFocus=false;
            mc.options.setCameraType(CameraType.FIRST_PERSON);mc.options.save();
            server.execute(()->setup(server.overworld(),server.getPlayerList().getPlayer(id)));
        }
        if(ticks==60)mc.setScreen(null);
        if(ticks>=120&&ticks<=145)pose(mc,-6.7,176.5,8.5,178,14);
        if(ticks==145)shot(mc,"fixtures");
        if(ticks==150)camera(mc,-3.8,175.8,6.8,136,17);
        if(ticks>=178&&ticks<=195)pose(mc,-3.8,175.8,6.8,136,17);
        if(ticks==195)shot(mc,"porcelain-brass-steel");
        if(ticks==202)camera(mc,21,185,22,139,26);
        if(ticks>=227&&ticks<=245)pose(mc,21,185,22,139,26);
        if(ticks==245)shot(mc,"waterworks");
        if(ticks==250)camera(mc,4.5,175.4,4.8,180,17);
        if(ticks>=266&&ticks<=281)pose(mc,4.5,175.4,4.8,180,17);
        if(ticks==281)shot(mc,"washroom");
        if(ticks==285){
            camera(mc,4.14,175.85,4.74,144,11);
            server.execute(()->{
                var l=server.overworld();
                resident=net.minecraft.world.entity.EntityType.VILLAGER.create(l);resident.moveTo(2.5,176,3.5,0,0);
                l.addFreshEntity(resident);System.out.println("CW preview villager visits "+Visits.request(l,resident,false));
            });
        }
        if(ticks>=300&&ticks<=349){
            pose(mc,4.14,175.85,4.74,144,11);
            server.execute(()->seated=resident!=null&&resident.getVehicle() instanceof Perch);
            if((ticks==318||ticks==329||ticks==342)&&seated)shot(mc,ticks==329?"villager":"sitting-"+ticks);
        }
        if(ticks==360)camera(mc,4.8,171.55,6.8,-135,2);
        if(ticks>=380&&ticks<=400)pose(mc,4.8,171.55,6.8,-135,2);
        if(ticks==400)shot(mc,"underground");
        if(ticks==405)camera(mc,11.4,171.4,4.3,111,-4);
        if(ticks>=430&&ticks<=445)pose(mc,11.4,171.4,4.3,111,-4);
        if(ticks==445)shot(mc,"sewer-line");
        if(ticks==452)camera(mc,-6.65,176.1,8.25,180,12);
        if(ticks>=474&&ticks<=505)pose(mc,-6.65,176.1,8.25,180,12);
        if(ticks==505)shot(mc,"fixtures");
        if(ticks==512){
            camera(mc,8.8,176.6,6.59,-19,49);
            server.execute(()->{
                if(server.overworld().getBlockEntity(o.offset(9,0,8)) instanceof Works cover)cover.stage(1);
            });
        }
        if(ticks>=526&&ticks<=545)pose(mc,8.8,176.6,6.59,-19,49);
        if(ticks==545)shot(mc,"manhole");
        if(ticks==550)server.execute(()->{
            var p=server.getPlayerList().getPlayer(id);var l=server.overworld();
            p.setGameMode(GameType.SURVIVAL);p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,net.minecraft.world.item.ItemStack.EMPTY);
            p.connection.teleport(-8.5,176,5.5,180,26);
            CLOG.set(0d);
        });
        if(ticks==580||ticks==620){
            var pos=o.offset(-9,1,3);
            var h=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos),SOUTH,pos,false);
            System.out.println("CW survival client click "+mc.gameMode.useItemOn(mc.player,net.minecraft.world.InteractionHand.MAIN_HAND,h));
        }
        if(ticks==604)System.out.println("CW survival client mounted="+(mc.player.getVehicle() instanceof Perch));
        if(ticks==655)server.execute(()->{
            var p=server.getPlayerList().getPlayer(id);var l=server.overworld();
            var seat=(Works)l.getBlockEntity(o.offset(-9,1,3));
            System.out.println("CW survival client sewage="+seat.waste+" seated="+p.isPassenger()+" water="+seat.feed);
            p.stopRiding();p.setGameMode(GameType.SPECTATOR);
            Natural.survey(l,p);
        });
        if(Natural.done){
            naturalTicks++;
            var v=Natural.annex!=null?Natural.annex:Natural.district;
            if(v!=null){
                if(naturalTicks==5)camera(mc,v.getX()+14,v.getY()+14,v.getZ()+19,142,30);
                if(naturalTicks==211)server.execute(()->Natural.report(server.overworld()));
                if(naturalTicks>=130&&naturalTicks<=160)pose(mc,v.getX()+14,v.getY()+14,v.getZ()+19,142,30);
                if(naturalTicks==160)shot(mc,"natural-village");
                if(naturalTicks==170)camera(mc,v.getX()-13,v.getY()+9,v.getZ()-15,-40,22);
                if(naturalTicks>=220&&naturalTicks<=245)pose(mc,v.getX()-13,v.getY()+9,v.getZ()-15,-40,22);
                if(naturalTicks==245)shot(mc,"natural-village-west");
                if(naturalTicks==393)server.execute(()->Natural.check(server.overworld()));
                if(naturalTicks==265)camera(mc,v.getX()+8,v.getY()+6,v.getZ()-10,36,23);
                if(naturalTicks>=300&&naturalTicks<=325)pose(mc,v.getX()+8,v.getY()+6,v.getZ()-10,36,23);
                if(naturalTicks==325)shot(mc,"village-house");
            }
            var tower=Natural.tower;
            if(tower!=null){
                if(naturalTicks==335)camera(mc,tower.getX()-11,tower.getY()+1,tower.getZ()+4,-110,21);
                if(naturalTicks>=408&&naturalTicks<=434)pose(mc,tower.getX()-11,tower.getY()+1,tower.getZ()+4,-110,21);
                if(naturalTicks==434)shot(mc,"central-tower");
                if(naturalTicks==445)camera(mc,tower.getX()+20,tower.getY()+14,tower.getZ()+20,135,31);
                if(naturalTicks>=510&&naturalTicks<=535)pose(mc,tower.getX()+20,tower.getY()+14,tower.getZ()+20,135,31);
                if(naturalTicks==535)shot(mc,"village-overview");
            }
            if(naturalTicks==530)server.execute(()->Natural.check(server.overworld()));
            if(naturalTicks==550||v==null){mc.options.hideGui=false;System.out.println("CW client complete");mc.stop();}
        }
    }
}
