package dev.cisternworks;

import net.createmod.ponder.api.registration.*;
import net.createmod.ponder.api.scene.*;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.*;
import static dev.cisternworks.Cisternworks.*;

@EventBusSubscriber(modid=ID,value=Dist.CLIENT)
public final class Client implements PonderPlugin {
    @SubscribeEvent public static void renders(EntityRenderersEvent.RegisterRenderers e){
        e.registerEntityRenderer(PERCH.get(),NoopRenderer::new);
    }
    @SubscribeEvent public static void fluids(RegisterClientExtensionsEvent e){
        e.registerFluidType(new IClientFluidTypeExtensions(){
            public ResourceLocation getStillTexture(){return id("block/sewage_still");}
            public ResourceLocation getFlowingTexture(){return id("block/sewage_flow");}
        },TYPE.get());
    }
    @SubscribeEvent public static void setup(FMLClientSetupEvent e){e.enqueueWork(()->PonderIndex.addPlugin(new Client()));}
    public String getModId(){return ID;}
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper){
        helper.forComponents(id("porcelain_toilet"),id("golden_toilet"),id("industrial_toilet"),id("urinal"),id("septic_tank"))
            .addStoryBoard("plumbing",Client::plumbing);
        helper.forComponents(id("water_filter"),id("sewage_treatment_machine"),id("sewage_bucket"),id("fertilizer"))
            .addStoryBoard("treatment",Client::treatment);
    }
    static void plumbing(SceneBuilder s,SceneBuildingUtil u){
        s.title("plumbing","Connecting a toilet");s.configureBasePlate(0,0,7);s.showBasePlate();s.idle(10);
        s.world().showSection(u.select().position(2,3,3),Direction.DOWN);s.idle(12);
        s.world().showSection(u.select().fromTo(3,3,3,6,3,3),Direction.WEST);
        s.overlay().showText(80).text("Pump clean water into the rear or top.").pointAt(u.vector().centerOf(3,3,3));s.idle(90);
        s.world().showSection(u.select().fromTo(2,1,3,6,2,3),Direction.UP);
        s.overlay().showText(80).text("Pump sewage out underneath to a septic tank.").pointAt(u.vector().centerOf(2,2,3));s.idle(90);
        s.overlay().showText(90).text("Power both pumps. Sit, then right-click again to flush.").pointAt(u.vector().centerOf(2,3,3));s.idle(100);
    }
    static void treatment(SceneBuilder s,SceneBuildingUtil u){
        s.title("treatment","Reclaiming water");s.configureBasePlate(0,0,7);s.showBasePlate();s.idle(10);
        s.world().showSection(u.select().fromTo(0,1,3,3,1,3),Direction.DOWN);
        s.overlay().showText(80).text("Feed a bucket of sewage into the back of the machine.").pointAt(u.vector().centerOf(2,1,3));s.idle(90);
        s.world().showSection(u.select().fromTo(4,1,3,6,1,3),Direction.DOWN);
        s.overlay().showText(90).text("Pump clean water from the front. Collect fertilizer by hand or hopper.").pointAt(u.vector().centerOf(4,1,3));s.idle(100);
        s.overlay().showText(90).text("A basic filter gives 750 mB and solid waste instead.").pointAt(u.vector().centerOf(3,1,3));s.idle(100);
    }
}
