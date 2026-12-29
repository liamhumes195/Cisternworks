package dev.cisternworks.mixin;
import dev.cisternworks.Perch;

import net.minecraft.client.model.VillagerModel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Vanilla's villager model only handles walking. Limit the seated pose to our mount. */
@Mixin(VillagerModel.class)
abstract class VillagerPose {
    @Inject(method="setupAnim",at=@At("TAIL"))
    private void cisternworks$seated(Entity entity,float stride,float power,float age,float yaw,float pitch,CallbackInfo ci){
        if(!(entity.getVehicle() instanceof Perch))return;
        var root=((VillagerModel<?>)(Object)this).root();
        var left=root.getChild("left_leg");
        var right=root.getChild("right_leg");
        left.xRot=right.xRot=-1.36f;
        left.yRot=-.13f;
        right.yRot=.13f;
    }
}
