package dev.cisternworks;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class Perch extends Entity {
    public Perch(EntityType<? extends Perch> t,Level l){super(t,l);noPhysics=true;setInvisible(true);}
    protected void defineSynchedData(SynchedEntityData.Builder builder){}
    protected void readAdditionalSaveData(CompoundTag t){}
    protected void addAdditionalSaveData(CompoundTag t){}
    protected Vec3 getPassengerAttachmentPoint(Entity e,EntityDimensions size,float scale){return e instanceof net.minecraft.world.entity.npc.Villager?new Vec3(0,-.47,0):Vec3.ZERO;}
    public void tick(){
        super.tick();
        if(getFirstPassenger() instanceof net.minecraft.world.entity.npc.Villager v&&level().getBlockEntity(blockPosition()) instanceof Works w){
            v.setYBodyRot(w.front().toYRot());
            v.setYRot(w.front().toYRot());
        }
        if(!level().isClientSide&&(!isVehicle()||!(level().getBlockEntity(blockPosition()) instanceof Works w)||!(w.kind.toilet()||w.kind==Cisternworks.Kind.BATHTUB)))discard();
    }
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger){
        if(level().getBlockEntity(blockPosition()) instanceof Works w){
            var where=blockPosition().relative(w.front());
            if(level().noCollision(passenger,passenger.getDimensions(Pose.STANDING).makeBoundingBox(Vec3.atBottomCenterOf(where))))return Vec3.atBottomCenterOf(where);
        }
        return super.getDismountLocationForPassenger(passenger);
    }
}
