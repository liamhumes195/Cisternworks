package dev.cisternworks;

import com.google.common.collect.ImmutableSet;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.*;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.fluids.*;
import net.neoforged.neoforge.registries.*;

@Mod(Cisternworks.ID)
public final class Cisternworks {
    public static final String ID="cisternworks";
    static ResourceLocation id(String name){return ResourceLocation.fromNamespaceAndPath(ID,name);}
    static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(ID);
    static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(ID);
    static final DeferredRegister<BlockEntityType<?>> ENTITIES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,ID);
    static final DeferredRegister<EntityType<?>> RIDES=DeferredRegister.create(Registries.ENTITY_TYPE,ID);
    static final DeferredRegister<FluidType> TYPES=DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES,ID);
    static final DeferredRegister<Fluid> FLUIDS=DeferredRegister.create(Registries.FLUID,ID);
    static final DeferredRegister<CreativeModeTab> TABS=DeferredRegister.create(Registries.CREATIVE_MODE_TAB,ID);
    static final DeferredRegister<PoiType> POIS=DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE,ID);
    static final DeferredRegister<VillagerProfession> JOBS=DeferredRegister.create(Registries.VILLAGER_PROFESSION,ID);
    static final DeferredRegister<net.minecraft.world.level.levelgen.feature.Feature<?>> FEATURES=DeferredRegister.create(Registries.FEATURE,ID);
    static final Supplier<Waterworks> DISTRICT=FEATURES.register("waterworks",Waterworks::new);

    static final Supplier<FluidType> TYPE=TYPES.register("sewage",()->new FluidType(FluidType.Properties.create()
            .descriptionId("fluid.cisternworks.sewage").density(1150).viscosity(1850).canConvertToSource(false).canHydrate(false)){});
    static final Supplier<BaseFlowingFluid> SEWAGE=FLUIDS.register("sewage",()->new BaseFlowingFluid.Source(properties()));
    static final Supplier<BaseFlowingFluid> FLOW=FLUIDS.register("flowing_sewage",()->new BaseFlowingFluid.Flowing(properties()));
    static final DeferredBlock<LiquidBlock> LIQUID=BLOCKS.register("sewage",()->new LiquidBlock(SEWAGE.get(),BlockBehaviour.Properties.ofFullCopy(Blocks.WATER)));
    static final DeferredItem<BucketItem> BUCKET=ITEMS.register("sewage_bucket",()->new BucketItem(SEWAGE.get(),new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    static BaseFlowingFluid.Properties properties(){
        return new BaseFlowingFluid.Properties(TYPE,SEWAGE,FLOW).bucket(BUCKET).block(LIQUID).tickRate(10).slopeFindDistance(3);
    }
    static final DeferredItem<Item> PAPER=ITEMS.registerSimpleItem("toilet_paper");
    static final DeferredItem<Item> TURD=ITEMS.registerSimpleItem("turd");
    static final DeferredItem<Item> WRENCH=ITEMS.registerSimpleItem("plumbing_wrench",new Item.Properties().stacksTo(1));
    static final DeferredItem<Item> PLUNGER=ITEMS.registerSimpleItem("plunger",new Item.Properties().stacksTo(1));
    static final DeferredItem<BoneMealItem> FERTILIZER=ITEMS.register("fertilizer",()->new BoneMealItem(new Item.Properties()));
    enum Kind {
        PORCELAIN_TOILET,GOLDEN_TOILET,INDUSTRIAL_TOILET,URINAL,SINK,BATHTUB,SHOWER,
        SEPTIC_TANK,WATER_FILTER,SEWAGE_TREATMENT_MACHINE,TOILET_PAPER_HOLDER,INDICATOR,
        SOAP_DISPENSER,HAND_DRYER,SEWER_GRATE,MANHOLE_COVER;
        String key(){return name().toLowerCase(Locale.ROOT);}
        boolean toilet(){return ordinal()<=2;}
        boolean flushable(){return toilet()||this==URINAL;}
        boolean tap(){return this==SINK||this==SHOWER;}
        boolean machine(){return this==WATER_FILTER||this==SEWAGE_TREATMENT_MACHINE;}
        Fixture block(){return PARTS.get(this).get();}
    }
    static final Map<Kind,DeferredBlock<Fixture>> PARTS=new EnumMap<>(Kind.class);
    static final Map<DyeColor,DeferredBlock<Block>> TILES=new EnumMap<>(DyeColor.class);
    static final DeferredBlock<Stall> DOOR=BLOCKS.register("bathroom_stall_door",Stall::new);
    static final DeferredBlock<Block> WASTE=BLOCKS.registerSimpleBlock("turd_block",BlockBehaviour.Properties.of().strength(.5f).sound(SoundType.MUD));
    static {
        for(Kind k:Kind.values()){
            PARTS.put(k,BLOCKS.register(k.key(),()->new Fixture(k)));
            ITEMS.registerSimpleBlockItem(PARTS.get(k));
        }
        for(DyeColor dye:DyeColor.values()){
            var tile=BLOCKS.registerSimpleBlock(dye.getName()+"_bathroom_tiles",BlockBehaviour.Properties.of().strength(1.5f).sound(SoundType.STONE));
            TILES.put(dye,tile);
            ITEMS.registerSimpleBlockItem(tile);
        }
        ITEMS.registerSimpleBlockItem(DOOR);
        ITEMS.registerSimpleBlockItem(WASTE);
        TABS.register("plumbing",()->CreativeModeTab.builder().title(Component.translatable("tab.cisternworks"))
                .icon(()->new ItemStack(Kind.PORCELAIN_TOILET.block())).displayItems((params,out)->ITEMS.getEntries().forEach(i->out.accept(i.get()))).build());
    }
    static final Supplier<BlockEntityType<Works>> WORKS=ENTITIES.register("works",()->BlockEntityType.Builder.of(Works::new,
            PARTS.values().stream().map(Supplier::get).toArray(Block[]::new)).build(null));
    static final Supplier<EntityType<Perch>> PERCH=RIDES.register("perch",()->EntityType.Builder.<Perch>of(Perch::new,MobCategory.MISC)
            .sized(.16f,.1f).noSummon().clientTrackingRange(8).build(id("perch").toString()));
    static final Supplier<PoiType> BENCH=POIS.register("treatment",()->new PoiType(Set.copyOf(Kind.SEWAGE_TREATMENT_MACHINE.block().getStateDefinition().getPossibleStates()),1,1));
    static final Supplier<VillagerProfession> PLUMBER=JOBS.register("plumber",()->new VillagerProfession("plumber",
            h->h.value()==BENCH.get(),h->h.value()==BENCH.get(),ImmutableSet.of(),ImmutableSet.of(),SoundEvents.BUCKET_EMPTY));

    static final ModConfigSpec.Builder CONFIG=new ModConfigSpec.Builder();
    static final ModConfigSpec.BooleanValue VILLAGES=CONFIG.define("generateVillageWaterworks",true);
    static final ModConfigSpec.BooleanValue HOUSES=CONFIG.define("upgradeVanillaHouses",true);
    static final ModConfigSpec.IntValue FREQUENCY=CONFIG.defineInRange("villageSiteChancePercent",65,0,100);
    static final ModConfigSpec.BooleanValue NEEDS=CONFIG.define("villagerNeeds",true);
    static final ModConfigSpec.BooleanValue PLAYERS=CONFIG.define("playerNeeds",false);
    static final ModConfigSpec.IntValue INTERVAL=CONFIG.defineInRange("needIntervalTicks",12000,200,240000);
    static final ModConfigSpec.DoubleValue CLOG=CONFIG.defineInRange("clogProbability",.035,0,1);
    static final ModConfigSpec SPEC=CONFIG.build();

    public Cisternworks(IEventBus bus,ModContainer container){
        for(var register:List.of(BLOCKS,ITEMS,ENTITIES,RIDES,TYPES,FLUIDS,TABS,POIS,JOBS,FEATURES)) register.register(bus);
        container.registerConfig(ModConfig.Type.COMMON,SPEC);
        bus.addListener(Cisternworks::capabilities);
    }
    private static void capabilities(RegisterCapabilitiesEvent event){
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK,WORKS.get(),Works::port);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK,WORKS.get(),Works::items);
    }
}
