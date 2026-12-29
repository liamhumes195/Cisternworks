package dev.cisternworks;

import java.util.*;
import net.minecraft.commands.Commands;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.npc.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.trading.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.*;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import static dev.cisternworks.Cisternworks.*;

@EventBusSubscriber(modid=ID)
public final class Visits {
    private static final Map<Level,Map<Long,Set<BlockPos>>> INDEX=new WeakHashMap<>();
    static final Map<UUID,Visits> trips=new HashMap<>();
    final BlockPos target;
    final boolean repair;
    BlockPos door;
    long deadline,finish;
    Visits(BlockPos pos,boolean repair,long now){target=pos;this.repair=repair;deadline=now+720;}
    static void track(ServerLevel l,BlockPos p,boolean add){
        var index=INDEX.computeIfAbsent(l,k->new HashMap<>());
        long key=net.minecraft.world.level.ChunkPos.asLong(p);
        if(add)index.computeIfAbsent(key,k->new HashSet<>()).add(p.immutable());
        else if(index.containsKey(key)){
            var set=index.get(key);set.remove(p);if(set.isEmpty())index.remove(key);
        }
    }
    static boolean request(ServerLevel l,Villager v,boolean repair){
        if(v.isPassenger()||v.isSleeping()||v.isBaby()||trips.containsKey(v.getUUID()))return false;
        var index=INDEX.get(l);if(index==null)return false;
        Works best=null;double score=Double.MAX_VALUE;
        for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++){
            var sites=index.get(net.minecraft.world.level.ChunkPos.asLong(v.chunkPosition().x+x,v.chunkPosition().z+z));
            if(sites==null)continue;
            for(BlockPos pos:sites){
                double d=pos.distSqr(v.blockPosition());
                if(d>1024||!l.hasChunkAt(pos)||!(l.getBlockEntity(pos) instanceof Works w))continue;
                if(repair?!w.service():!w.ready()&&!w.occupied())continue;
                if(d>144&&best!=null&&best.getBlockPos().distSqr(v.blockPosition())<=144)continue;
                double rank=d+(d>144?5000:0)+240*(w.queue.size()+(w.occupied()?1:0));
                if(rank<score&&w.queue.size()<4){score=rank;best=w;}
            }
        }
        if(best==null)return false;
        best.queue.add(v.getUUID());
        Visits visit=new Visits(best.getBlockPos(),repair,l.getGameTime());
        trips.put(v.getUUID(),visit);
        double distance=24;
        for(BlockPos p:BlockPos.betweenClosed(visit.target.offset(-4,-1,-4),visit.target.offset(4,1,4))){
            if(!l.hasChunkAt(p))continue;
            var s=l.getBlockState(p);
            if((s.getBlock() instanceof Stall||s.getBlock() instanceof DoorBlock db&&db.type().canOpenByHand())&&s.getValue(DoorBlock.HALF)==DoubleBlockHalf.LOWER&&p.distSqr(visit.target)<distance){
                distance=p.distSqr(visit.target);visit.door=p.immutable();
            }
        }
        return true;
    }
    void door(ServerLevel l,Villager v,boolean open,boolean lock){
        if(door==null||!l.hasChunkAt(door))return;
        var s=l.getBlockState(door);
        if(s.getBlock() instanceof DoorBlock d){
            if(d instanceof Stall){
                if(s.getValue(Stall.LOCK)&&finish==0)return;
                Stall.secure(l,door,lock);
            }
            d.setOpen(v,l,l.getBlockState(door),door,open);
        }
    }
    void end(ServerLevel l,Villager v,Works w){
        if(w!=null)w.queue.remove(v.getUUID());
        if(finish>0){
            if(v.getVehicle() instanceof Perch)v.stopRiding();
            door(l,v,true,false);
            if(door!=null&&l.hasChunkAt(door)&&l.getBlockState(door).getBlock() instanceof Stall stall)l.scheduleTick(door,stall,80);
        }
        v.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);v.getNavigation().stop();
        v.getPersistentData().putLong("cwNext",l.getGameTime()+(finish>0?INTERVAL.get():400)+v.getRandom().nextInt(180));
        trips.remove(v.getUUID());
    }
    void step(ServerLevel l,Villager v,long now){
        Works w=l.hasChunkAt(target)&&l.getBlockEntity(target) instanceof Works block?block:null;
        if(w==null||!w.queue.contains(v.getUUID())||now>deadline||v.isSleeping()||v.isTrading()||v.getBrain().hasMemoryValue(MemoryModuleType.HURT_BY)){
            end(l,v,w);return;
        }
        if(finish>0){
            if(now>=finish||!(v.getVehicle() instanceof Perch)){
                if(v.getVehicle() instanceof Perch){w.flush();w.lastVisit=now;}
                end(l,v,w);
            }
            return;
        }
        boolean wait=!v.getUUID().equals(w.queue.peek())||w.occupied();
        if(!wait&&door!=null&&l.hasChunkAt(door)){
            var s=l.getBlockState(door);
            if(s.is(DOOR.get())&&s.getValue(Stall.LOCK))wait=true;
            if(!wait&&door.closerToCenterThan(v.position(),4))door(l,v,true,false);
        }
        BlockPos aim=wait?(door==null?target.relative(w.front(),3):door.offset(Integer.signum(door.getX()-target.getX()),0,Integer.signum(door.getZ()-target.getZ()))):target.relative(w.front());
        if(!wait&&Vec3.atBottomCenterOf(aim).distanceToSqr(v.position())<1.6){
            if(repair){
                w.clean();if(w.used)w.flush();v.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                end(l,v,w);return;
            }
            if(!w.ready()||!w.sit(v)){end(l,v,w);return;}
            finish=now+65;deadline=finish+40;v.getNavigation().stop();door(l,v,false,true);return;
        }
        if(!aim.closerToCenterThan(v.position(),.85)){
            v.getBrain().setMemory(MemoryModuleType.WALK_TARGET,new WalkTarget(aim,.58f,0));
            if(v.getNavigation().isDone()||!aim.equals(v.getNavigation().getTargetPos()))v.getNavigation().moveTo(aim.getX()+.5,aim.getY(),aim.getZ()+.5,.58);
        }
    }
    @SubscribeEvent public static void tick(EntityTickEvent.Post event){
        var e=event.getEntity();
        if(!(e instanceof Villager||e instanceof ServerPlayer)||!(e.level() instanceof ServerLevel l))return;
        long n=l.getGameTime(),phase=n+e.getId();
        if(e instanceof ServerPlayer p){
            if(phase%200==0&&PLAYERS.get()&&!p.isCreative()&&!p.isSpectator()){
                var data=p.getPersistentData();if(!data.contains("cisternworks.last"))data.putLong("cisternworks.last",n);
                if(n-data.getLong("cisternworks.last")>=INTERVAL.get())Fixture.tell(p,"need");
            }
            return;
        }
        if(phase%10!=0)return;
        Villager v=(Villager)e;
        var trip=trips.get(v.getUUID());
        if(trip!=null){trip.step(l,v,n);return;}
        if(phase%100!=0||!l.isDay()||v.isNoAi()||v.isTrading())return;
        if(v.getVillagerData().getProfession()==PLUMBER.get()&&request(l,v,true))return;
        if(!NEEDS.get())return;
        var data=v.getPersistentData();
        if(!data.contains("cwNext"))data.putLong("cwNext",n+v.getRandom().nextInt(INTERVAL.get()));
        if(n>=data.getLong("cwNext")&&!request(l,v,false))data.putLong("cwNext",n+300);
    }
    @SubscribeEvent public static void leave(EntityLeaveLevelEvent event){
        if(event.getEntity() instanceof Villager v&&event.getLevel() instanceof ServerLevel l){
            Visits trip=trips.get(v.getUUID());
            if(trip!=null)trip.end(l,v,l.hasChunkAt(trip.target)&&l.getBlockEntity(trip.target) instanceof Works w?w:null);
        }
    }
    @SubscribeEvent public static void trades(net.neoforged.neoforge.event.village.VillagerTradesEvent e){
        if(e.getType()!=PLUMBER.get())return;
        Item[] goods={PAPER.get(),PLUNGER.get(),WRENCH.get(),Kind.WATER_FILTER.block().asItem(),Kind.GOLDEN_TOILET.block().asItem()};
        for(int i=1;i<=5;i++){
            int level=i;Item item=goods[i-1];
            e.getTrades().get(i).add((v,r)->new MerchantOffer(new ItemCost(Items.EMERALD,level*level),new ItemStack(item,level==1?16:1),12,level*5,.05f));
            e.getTrades().get(i).add((v,r)->new MerchantOffer(new ItemCost(Items.COPPER_INGOT,10+level),new ItemStack(Items.EMERALD,level),8,level*4,.05f));
        }
    }
    @SubscribeEvent public static void commands(RegisterCommandsEvent e){
        var root=Commands.literal("cisternworks").requires(s->s.hasPermission(2));
        root.then(Commands.literal("status").executes(ctx->{
            var s=ctx.getSource();var index=INDEX.getOrDefault(s.getLevel(),Map.of());
            s.sendSuccess(()->Component.literal(index.values().stream().mapToInt(Set::size).sum()+" loaded toilets, "+trips.size()+" active visits"),false);return 1;
        }));
        root.then(Commands.literal("visit").executes(ctx->{
            var s=ctx.getSource();var l=s.getLevel();int n=0;
            for(var v:l.getEntitiesOfClass(Villager.class,new AABB(BlockPos.containing(s.getPosition())).inflate(24)))if(request(l,v,false))n++;
            final int count=n;s.sendSuccess(()->Component.literal(count+" villagers joined a queue"),true);return n;
        }));
        for(String op:List.of("clog","repair","refill"))root.then(Commands.literal(op).executes(ctx->{
            var p=ctx.getSource().getPlayerOrException();
            var pos=((BlockHitResult)p.pick(8,0,false)).getBlockPos();
            if(p.level().getBlockEntity(pos) instanceof Works w&&w.kind.flushable()){
                if(op.equals("repair"))w.clean();else if(op.equals("refill"))w.feed=w.capacity();else w.clog=true;
                w.setChanged();w.wake(1);return 1;
            }return 0;
        }));
        e.getDispatcher().register(root);
    }
}
