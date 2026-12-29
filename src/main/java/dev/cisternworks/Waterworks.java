package dev.cisternworks;

import com.simibubi.create.AllBlocks;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import static net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.*;
import static dev.cisternworks.Cisternworks.*;
import static dev.cisternworks.Cisternworks.Kind.*;
import static net.minecraft.core.Direction.*;

public class Waterworks extends Feature<NoneFeatureConfiguration> {
    public Waterworks(){super(NoneFeatureConfiguration.CODEC);}
    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c){
        if(!VILLAGES.get())return false;
        WorldGenLevel l=c.level();
        var chunk=l.getChunk(c.origin());
        var structures=l.registryAccess().registryOrThrow(Registries.STRUCTURE);
        String village=null;
        ChunkPos start=null;
        for(var entry:chunk.getAllReferences().entrySet()){
            var id=structures.getKey(entry.getKey());
            if(id!=null&&id.getNamespace().equals("minecraft")&&id.getPath().startsWith("village_")&&!entry.getValue().isEmpty()){
                village=id.getPath().substring(8);start=new ChunkPos(entry.getValue().iterator().nextLong());break;
            }
        }
        if(village==null)return false;
        var cp=chunk.getPos();
        var network=new Mains(l,cp,start);
        if(cp.equals(start))network.tower(village);
        int houses=HOUSES.get()?House.upgrade(l,cp,village,network):0;
        if(houses==0&&!cp.equals(start)&&c.random().nextInt(100)<FREQUENCY.get()){
            int x=cp.getMinBlockX(),z=cp.getMinBlockZ();
            int y=l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x+7,z+6)-1;
            BlockPos site=new BlockPos(x,y,z);
            if(build(l,site,village,true)){
                // Only the central village hub gets an elevated tank. Other utilities retain a ground-level reservoir.
                for(int u=9;u<=14;u++)for(int v=1;v<=5;v++)for(int h=2;h<=10;h++)l.setBlock(site.offset(u,h,v),Blocks.AIR.defaultBlockState(),18);
                for(int u=10;u<=14;u++)for(int v=1;v<=5;v++)l.setBlock(site.offset(u,1,v),Blocks.STONE_BRICKS.defaultBlockState(),18);
                l.setBlock(site.offset(10,1,3),AllBlocks.FLUID_TANK.getDefaultState(),18);
                for(int i=11;i<=12;i++)l.setBlock(site.offset(i,1,1),Blocks.STONE_BRICKS.defaultBlockState(),18);
                for(int v=1;v<=2;v++){
                    var s=AllBlocks.FLUID_PIPE.getDefaultState();
                    for(var side:Direction.values())s=s.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side),side==SOUTH||side==(v==1?WEST:NORTH));
                    l.setBlock(site.offset(10,1,v),sealed(s),18);
                }
                // Leave the new gallery's inspection path open beside the service riser.
                l.setBlock(site.offset(10,-2,3),Blocks.AIR.defaultBlockState(),18);
                l.setBlock(site.offset(11,-2,3),hanging(),18);
                l.setBlock(site.offset(10,-5,3),Blocks.STONE_BRICKS.defaultBlockState(),18);
                network.utilityBranch(site.offset(10,1,3));
            }
        }
        network.lay();
        return true;
    }
    static boolean natural(BlockState s){
        return s.isAir()||s.is(BlockTags.DIRT)||s.is(BlockTags.BASE_STONE_OVERWORLD)||s.is(BlockTags.SAND)
            ||s.is(Blocks.SANDSTONE)||s.is(Blocks.GRAVEL)||s.is(Blocks.SNOW_BLOCK)||s.is(Blocks.SNOW)
            ||s.is(Blocks.SHORT_GRASS)||s.is(Blocks.TALL_GRASS)||s.is(BlockTags.FLOWERS)||s.is(Blocks.FERN)
            ||s.is(Blocks.DEAD_BUSH)||s.is(Blocks.PACKED_ICE)||s.is(Blocks.PODZOL);
    }
    static boolean build(LevelAccessor l,BlockPos origin,String village,boolean check){
        if(check){
            if(origin.getY()-5<l.getMinBuildHeight()||origin.getY()+10>=l.getMaxBuildHeight())return false;
            // Never cross a chunk boundary. Reject the entire footprint before the first edit.
            for(int x=1;x<=14;x++)for(int z=1;z<=11;z++){
                for(int y=-5;y<=10;y++){
                    var s=l.getBlockState(origin.offset(x,y,z));
                    if(!natural(s)||s.hasBlockEntity()||!s.getFluidState().isEmpty()||(y==-2&&s.isAir())||(y>=3&&s.isSolid()))return false;
                }
            }
        }
        var b=new Site(l,origin);
        Block wood=switch(village){case "savanna"->Blocks.ACACIA_PLANKS;case "desert"->Blocks.SMOOTH_SANDSTONE;case "taiga","snowy"->Blocks.SPRUCE_PLANKS;default->Blocks.OAK_PLANKS;};
        Block trim=village.equals("desert")?Blocks.CUT_SANDSTONE:Blocks.STRIPPED_SPRUCE_LOG;
        Block roof=village.equals("desert")?Blocks.RED_SANDSTONE:Blocks.DEEPSLATE_TILES;
        for(int x=1;x<=14;x++)for(int z=1;z<=11;z++){
            for(int y=-2;y<0;y++)b.put(x,y,z,Blocks.STONE_BRICKS);
            for(int y=1;y<=4;y++)b.put(x,y,z,Blocks.AIR);
            b.put(x,0,z,Blocks.COBBLESTONE);
        }
        for(int x=1;x<=7;x++)for(int z=1;z<=10;z++){
            b.put(x,0,z,z<5?TILES.get((x+z)%2==0?DyeColor.WHITE:DyeColor.CYAN).get():wood);
            for(int y=1;y<=4;y++){
                boolean edge=x==1||x==7;
                if(edge||z==1||z==10||z==5)b.put(x,y,z,edge&&(z==1||z==10||z==5)?trim:
                        y==2&&((edge&&(z==3||z==7))||(z==10&&(x==2||x==6)))?Blocks.GLASS:wood);
            }
            b.put(x,5,z,roof);
            if(x>=2&&x<=6)b.put(x,6,z,roof);
            if(x>=3&&x<=5)b.put(x,7,z,roof);
        }
        b.door(4,5,DOOR.get());b.door(4,10,Blocks.SPRUCE_DOOR);
        b.fixture(2,1,2,PORCELAIN_TOILET,SOUTH);
        b.fixture(3,1,2,TOILET_PAPER_HOLDER,SOUTH);
        b.fixture(4,1,2,SINK,SOUTH);b.fixture(5,1,2,SOAP_DISPENSER,SOUTH);
        b.fixture(6,1,2,SHOWER,SOUTH);
        b.put(6,2,2,SHOWER.block().defaultBlockState().setValue(Fixture.STAGE,5).setValue(Fixture.FACING,SOUTH));
        b.fixture(6,1,4,BATHTUB,WEST);
        b.fixture(3,2,6,INDICATOR,SOUTH);
        b.fixture(2,2,4,HAND_DRYER,EAST);
        b.put(4,4,3,Blocks.SEA_LANTERN);b.put(4,4,8,Blocks.SEA_LANTERN);
        for(int z=7;z<=8;z++)b.put(2,1,z,Blocks.CYAN_BED.defaultBlockState().setValue(BedBlock.FACING,NORTH).setValue(BedBlock.PART,z==7?BedPart.HEAD:BedPart.FOOT));
        b.put(6,1,8,Blocks.CRAFTING_TABLE);b.put(6,1,7,Blocks.BARREL);b.put(6,2,7,Blocks.LANTERN);
        for(int x=10;x<=14;x++)for(int z=6;z<=10;z++){
            for(int y=1;y<=3;y++)if(x==10||x==14||z==6||z==10)b.put(x,y,z,y==2&&z==8?Blocks.GLASS:wood);
            b.put(x,4,z,Blocks.CUT_COPPER);
        }
        b.door(12,10,Blocks.SPRUCE_DOOR);
        b.fixture(12,1,7,SEWAGE_TREATMENT_MACHINE,SOUTH);
        b.fixture(13,1,7,WATER_FILTER,SOUTH);
        b.fixture(11,1,7,SEPTIC_TANK,SOUTH);
        b.put(12,3,8,Blocks.SEA_LANTERN);
        for(int x=10;x<=14;x++)for(int z=1;z<=5;z++){
            if((x==10||x==14)&&(z==1||z==5))for(int y=1;y<6;y++)b.put(x,y,z,trim);
            b.put(x,6,z,Blocks.CUT_COPPER);
            b.put(x,9,z,Blocks.CUT_COPPER);
            for(int y=7;y<=8;y++)b.put(x,y,z,(x==10||x==14||z==1||z==5)?Blocks.CYAN_STAINED_GLASS:Blocks.WATER);
        }
        b.put(12,6,3,AllBlocks.FLUID_TANK.get());
        for(int x=2;x<=13;x++)for(int z=1;z<=9;z++){
            b.put(x,-5,z,Blocks.DEEPSLATE_BRICKS);
            for(int y=-4;y<=-1;y++)b.put(x,y,z,x==2||x==13||z==1||z==9||y==-1?Blocks.STONE_BRICKS:Blocks.AIR);
        }
        b.fixture(9,0,8,MANHOLE_COVER,NORTH);
        b.fixture(3,0,8,MANHOLE_COVER,NORTH);
        for(int y=-4;y<0;y++)b.put(3,y,8,Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING,NORTH));
        for(int y=-4;y<0;y++)b.put(9,y,8,Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING,NORTH));
        b.fixture(9,0,4,SEWER_GRATE,NORTH);b.put(9,-1,4,Blocks.AIR);
        b.put(5,-5,5,Blocks.SEA_LANTERN);b.put(10,-5,5,Blocks.SEA_LANTERN);
        for(int x=2;x<=12;x++){
            b.pipe(x,1,1);b.pipe(x,-2,2);
        }
        for(int x:new int[]{2,4,6}){b.pipe(x,0,2);b.pipe(x,-1,2);}
        for(int z=2;z<=3;z++)b.pipe(12,1,z);
        for(int y=2;y<=5;y++)b.pipe(12,y,3);
        for(int z=3;z<=6;z++)b.pipe(12,-2,z);
        for(int y=-1;y<=1;y++)b.pipe(12,y,6);
        finish(b,village,wood,trim);
        // A marked grate operates the gravity-fed circuit. No creative power sources.
        b.put(9,0,4,SEWER_GRATE.block().defaultBlockState().setValue(Fixture.STAGE,2));
        return true;
    }
    static Block stairs(String style){
        return switch(style){
            case "desert" -> Blocks.SANDSTONE_STAIRS;
            case "savanna" -> Blocks.ACACIA_STAIRS;
            case "taiga","snowy" -> Blocks.DEEPSLATE_TILE_STAIRS;
            default -> Blocks.SPRUCE_STAIRS;
        };
    }
    static BlockState step(Block block,Direction facing){
        return block.defaultBlockState().setValue(StairBlock.FACING,facing);
    }
    static BlockState hanging(){return Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING,true);}
    static void finish(Site b,String style,Block wood,Block trim){
        Block slope=stairs(style);
        boolean desert=style.equals("desert"),snow=style.equals("snowy");
        Block ridge=desert?Blocks.CUT_SANDSTONE:Blocks.DARK_OAK_PLANKS;
        Block frame=desert?Blocks.CHISELED_SANDSTONE:Blocks.SPRUCE_LOG;
        Block flower=desert?Blocks.POTTED_CACTUS:snow?Blocks.POTTED_SPRUCE_SAPLING:Blocks.POTTED_POPPY;
        // Projecting gables with inset attic windows and a ridge cap.
        for(int z=1;z<=11;z++){
            for(int x=1;x<=7;x++){
                int h=8-Math.abs(4-x);
                for(int y=5;y<h;y++)b.put(x,y,z,(z==1||z==10)?wood:Blocks.AIR);
                if(x==4)b.put(x,h,z,ridge);
                else b.put(x,h,z,step(slope,x<4?EAST:WEST));
                if(snow)b.put(x,h+1,z,Blocks.SNOW);
            }
            for(int x:new int[]{1,7})b.put(x,4,z,frame);
        }
        for(int z:new int[]{1,10}){
            for(int x=2;x<=6;x++)b.put(x,4,z,frame);
            b.put(4,5,z,Blocks.GLASS);b.put(4,6,z,frame);
        }
        for(int x:new int[]{2,6}){
            b.put(x,1,11,Blocks.SPRUCE_PLANKS);
            b.put(x,2,11,x==2?flower:Blocks.POTTED_CORNFLOWER);
            for(int i:new int[]{x-1,x+1})b.put(i,2,11,Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.FACING,SOUTH).setValue(TrapDoorBlock.OPEN,true));
        }
        b.put(4,4,11,step(slope,NORTH));b.put(4,3,11,hanging());
        b.put(4,0,11,step(desert?Blocks.SANDSTONE_STAIRS:Blocks.COBBLESTONE_STAIRS,NORTH));
        // Treatment shed, two-tone roof and a vent stack.
        for(int x=10;x<=14;x++){
            for(int z=6;z<=11;z++){
                int top=6-Math.abs(12-x);
                for(int y=4;y<top;y++)b.put(x,y,z,z==6||z==10?wood:Blocks.AIR);
                if(x==12)b.put(x,top,z,Blocks.CUT_COPPER);
                else b.put(x,top,z,step(Blocks.CUT_COPPER_STAIRS,x<12?EAST:WEST));
            }
        }
        for(int x:new int[]{10,14})for(int z:new int[]{6,10})for(int y=1;y<=3;y++)b.put(x,y,z,frame);
        b.put(12,4,10,Blocks.GLASS);b.put(12,3,11,Blocks.CUT_COPPER_SLAB);b.put(12,2,11,Blocks.AIR);
        for(int y=4;y<=7;y++)b.put(13,y,8,Blocks.BRICKS);
        b.put(13,8,8,Blocks.BRICK_SLAB);
        for(int x:new int[]{11,13}){
            b.put(x,1,11,Blocks.BARREL);
            b.put(x,2,11,x==11?Blocks.LANTERN:flower);
        }
        b.put(12,0,11,step(Blocks.STONE_BRICK_STAIRS,NORTH));
        for(int z=1;z<=11;z++)for(int x=8;x<=9;x++)
            if(!(x==9&&(z==8||z==4)))b.put(x,0,z,(z+x)%4==0?Blocks.GRAVEL:desert?Blocks.SANDSTONE:Blocks.DIRT_PATH);
        for(int x=5;x<=11;x++)b.put(x,0,11,desert?Blocks.SMOOTH_SANDSTONE:Blocks.DIRT_PATH);
        // The service ladder is on the west face so it remains reachable from the path.
        for(int x:new int[]{10,14})for(int z:new int[]{1,5}){
            for(int y=0;y<=1;y++)b.put(x,y,z,Blocks.STONE_BRICKS);
            for(int y=2;y<=5;y++)b.put(x,y,z,trim);
            for(int y=7;y<=8;y++)b.put(x,y,z,frame);
            b.put(x,10,z,Blocks.LANTERN);
        }
        for(int i=1;i<=3;i++){
            for(int x:new int[]{10,14})b.put(x,5,i+1,frame);
            for(int z:new int[]{1,5})b.put(i+10,5,z,frame);
        }
        for(int x:new int[]{10,14}){
            b.put(x,4,2,step(slope,NORTH).setValue(StairBlock.HALF,Half.TOP));
            b.put(x,4,4,step(slope,SOUTH).setValue(StairBlock.HALF,Half.TOP));
            b.put(x,4,3,hanging());
        }
        for(int y=1;y<=9;y++)b.put(9,y,5,Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING,WEST));
        for(int z=2;z<=4;z++)for(int x=11;x<=13;x++)b.put(x,10,z,Blocks.CUT_COPPER_SLAB);
        // Brick sewer gallery with service lights, arches and a drained inspection channel.
        for(int x=3;x<=12;x++){
            for(int z:new int[]{3,7}){
                if(x%4==0&&x!=12)for(int y=-4;y<=-2;y++)b.put(x,y,z,Blocks.CHISELED_STONE_BRICKS);
                else if(x%4==2)b.put(x,-2,z,hanging());
            }
            if(x%3==0)b.put(x,-4,1,Blocks.MOSSY_STONE_BRICKS);
            b.put(x,-5,4,Blocks.CUT_COPPER);
            b.put(x,-5,6,Blocks.CUT_COPPER);
            if(x%4==0)b.put(x,-5,5,Blocks.SEA_LANTERN);
            if(x%3==0)b.put(x,-3,1,Blocks.SEA_LANTERN);
        }
        // Keep the riser and ladder unobstructed.
        b.connect();
    }
    record Site(LevelAccessor l,BlockPos o,Set<BlockPos> pipes){
        Site(LevelAccessor l,BlockPos o){this(l,o,new HashSet<>());}
        void put(int x,int y,int z,Block b){put(x,y,z,b.defaultBlockState());}
        void put(int x,int y,int z,BlockState s){l.setBlock(o.offset(x,y,z),s,2|16);}
        void fixture(int x,int y,int z,Kind k,Direction f){put(x,y,z,k.block().defaultBlockState().setValue(Fixture.FACING,f));}
        void door(int x,int z,Block door){
            var s=door.defaultBlockState().setValue(DoorBlock.FACING,NORTH);
            put(x,1,z,s);put(x,2,z,s.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER));
        }
        void pipe(int x,int y,int z){pipes.add(o.offset(x,y,z));}
        void connect(){
            for(var p:pipes){
                var s=AllBlocks.FLUID_PIPE.getDefaultState();
                for(Direction d:Direction.values()){
                    var next=p.relative(d);var b=l.getBlockState(next);
                    boolean connect=pipes.contains(next)||AllBlocks.FLUID_TANK.has(b)||b.getBlock() instanceof Fixture f&&(f.kind.flushable()||f.kind.tap()||f.kind.machine())&&(d==UP||d==SOUTH);
                    s=s.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d),connect);
                }
                if(p.getY()==o.getY()+1&&p.getZ()==o.getZ()+1&&p.getX()<=o.getX()+7||p.getY()==o.getY()&&p.getZ()==o.getZ()+2)
                    s=sealed(s);
                l.setBlock(p,s,18);
            }
        }
    }
    static BlockState sealed(BlockState pipe){
        var encased=AllBlocks.ENCASED_FLUID_PIPE.getDefaultState();
        for(Direction side:Direction.values())encased=encased.setValue(
                com.simibubi.create.content.fluids.pipes.EncasedPipeBlock.FACING_TO_PROPERTY_MAP.get(side),
                pipe.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side)));
        return encased;
    }
    static boolean conduit(BlockState state){return AllBlocks.FLUID_PIPE.has(state)||AllBlocks.ENCASED_FLUID_PIPE.has(state);}
    static void supply(Works grate){
        var l=grate.getLevel();var o=grate.getBlockPos().offset(-9,0,-4);
        if(!l.hasChunksAt(o,o.offset(14,9,11)))return;
        boolean shared=AllBlocks.FLUID_TANK.has(l.getBlockState(o.offset(10,1,3)));
        var tankPos=o.offset(shared?10:12,shared?1:6,3);
        var tank=l.getCapability(Capabilities.FluidHandler.BLOCK,tankPos,DOWN);
        if(tank==null||!(l.getBlockEntity(o.offset(12,1,7)) instanceof Works plant)||plant.kind!=SEWAGE_TREATMENT_MACHINE)return;
        if(grate.stage()==2){
            if(l.getBlockEntity(o.offset(3,1,2)) instanceof Works holder&&holder.kind==TOILET_PAPER_HOLDER)holder.storage.insertItem(0,new ItemStack(PAPER.get(),32),false);
            grate.stage(3);
        }
        if(shared){if(Mains.deliver(l,grate,tankPos,tank)==0&&grate.route==null)tank.fill(new FluidStack(Fluids.WATER,250),EXECUTE);}
        else if(l.getFluidState(o.offset(12,7,3)).is(Fluids.WATER))tank.fill(new FluidStack(Fluids.WATER,500),EXECUTE);
        for(int x:new int[]{2,4,6}){
            if(!(l.getBlockEntity(o.offset(x,1,2)) instanceof Works w)||w.front()!=SOUTH||!(w.kind.tap()||w.kind.toilet()))continue;
            boolean in=true,out=true;
            for(int i=x;i<=12;i++){
                if(!shared||i<=10)in&=conduit(l.getBlockState(o.offset(i,1,1)));
                out&=conduit(l.getBlockState(o.offset(i,-2,2)));
            }
            if(!shared)for(int i=1;i<=5;i++)in&=conduit(l.getBlockState(o.offset(12,i,3)));
            in&=conduit(l.getBlockState(o.offset(shared?10:12,1,2)));
            for(int i=-1;i<=0;i++)out&=conduit(l.getBlockState(o.offset(x,i,2)));
            for(int i=3;i<=6;i++)out&=conduit(l.getBlockState(o.offset(12,-2,i)));
            for(int i=-1;i<=1;i++)out&=conduit(l.getBlockState(o.offset(12,i,6)));
            if(in){
                int amount=w.input.fill(tank.drain(new FluidStack(Fluids.WATER,500),SIMULATE),SIMULATE);
                if(amount>0)w.input.fill(tank.drain(new FluidStack(Fluids.WATER,amount),EXECUTE),EXECUTE);
            }
            if(out){
                int amount=plant.input.fill(w.output.drain(500,SIMULATE),SIMULATE);
                if(amount>0)plant.input.fill(w.output.drain(amount,EXECUTE),EXECUTE);
            }
        }
        int n=tank.fill(plant.output.drain(1000,SIMULATE),SIMULATE);
        if(n>0)tank.fill(plant.output.drain(n,EXECUTE),EXECUTE);
    }
}
