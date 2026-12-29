package dev.cisternworks;

import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.level.*;
import static dev.cisternworks.Cisternworks.*;

/** Inspect Minecraft's own newly generated village chunks without placing or editing blocks. */
final class Natural {
    static volatile BlockPos village,annex,district,tower;
    static final java.util.List<BlockPos> meters=new java.util.ArrayList<>();
    static volatile boolean done;
    static void survey(ServerLevel l,ServerPlayer p){
        for(int pass=1;pass<4;pass++){
            BlockPos locate=l.findNearestMapStructure(StructureTags.VILLAGE,new BlockPos(650+pass*1400,64,800),20,false);
            if(locate==null)continue;
            village=locate;
            System.out.println("CW natural village "+locate);
            int references=0;
            var center=new ChunkPos(locate);
            BlockPos found=null,site=null;
            for(int i=0;i<49;i++){
                var chunk=l.getChunk(center.x+i%7-3,center.z+i/7-3);
                if(!chunk.getAllReferences().isEmpty())references++;
                for(var pos:chunk.getBlockEntitiesPos()){
                    var s=chunk.getBlockState(pos);
                    if(com.simibubi.create.AllBlocks.FLUID_TANK.has(s)&&chunk.getFluidState(pos.above()).is(net.minecraft.world.level.material.Fluids.WATER)){
                        tower=pos.immutable();System.out.println("CW central tower "+tower);
                    }
                    if(s.is(Kind.SEWER_GRATE.block())){
                        meters.add(pos.immutable());
                        int stage=s.getValue(Fixture.STAGE);
                        if(stage>=4)found=pos.immutable();else if(stage>=2)site=pos.immutable();
                        System.out.println("CW natural utilities "+pos+" stage "+stage);
                    }
                }
            }
            System.out.println("CW natural village annex="+found+" district="+site+" chunks with references="+references);
            if((found!=null&&tower!=null)||pass==3){
                annex=found;district=site;
                BlockPos centerPoint=found!=null?found:site;if(centerPoint==null)break;
                p.connection.teleport(centerPoint.getX()+14,centerPoint.getY()+14,centerPoint.getZ()+19,142,30);
                if(found!=null||pass>=2){
                    for(var m:meters){
                        if(!l.hasChunkAt(m)||!(l.getBlockEntity(m) instanceof Works g)||g.stage()<2)continue;
                        var inlet=g.stage()>=4?m.below(3).relative(g.front(),2).relative(g.front().getClockWise(),-1):m.offset(1,0,-1);
                        var path=Mains.trace(l,inlet);
                        System.out.println("CW survey route "+m+" start "+inlet+" connection="+(path==null?"none":path.size()));
                    }
                    break;
                }
            }
        }
        done=true;
    }
    static void report(ServerLevel l){
        if(annex==null)return;
        var grate=(Works)l.getBlockEntity(annex);
        var toilet=annex.above().relative(grate.front()).relative(grate.front().getClockWise(),-1);
        if(l.getBlockEntity(toilet) instanceof Works w){
            System.out.println("CW natural house "+toilet+" available water="+w.feed+" waste="+w.waste);
            if(w.ready()&&!w.occupied()&&w.feed>=1000){
                for(int n=0;n<4;n++)w.flush();
                System.out.println("CW natural house flushed mB "+w.waste);
            }
        }
    }
    static void check(ServerLevel l){
        for(var p:meters)if(l.hasChunkAt(p)&&l.getBlockEntity(p) instanceof Works grate)
            System.out.println("CW gravity connection "+p+" mB from tower "+grate.mainsVolume+" path "+(grate.route==null?"none":grate.route.getLast()));
        if(annex!=null&&l.getBlockEntity(annex.below()) instanceof Works w)
            System.out.println("CW natural treatment solids="+w.storage.getStackInSlot(0)+" residual sewage="+w.feed+" clean mB="+w.waste);
    }
}
