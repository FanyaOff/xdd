package net.minecraft.data.worldgen;

import com.google.common.collect.ImmutableList;
import com.mojang.datafixers.util.Pair;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.pools.alias.PoolAliasBinding;
import net.minecraft.world.level.levelgen.structure.pools.alias.PoolAliasBindings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;

public class TrialChambersStructurePools {
  public static final ResourceKey<StructureTemplatePool> START = Pools.createKey("trial_chambers/chamber/end");
  
  public static final ResourceKey<StructureTemplatePool> HALLWAY_FALLBACK = Pools.createKey("trial_chambers/hallway/fallback");
  
  public static final List<PoolAliasBinding> ALIAS_BINDINGS = (List<PoolAliasBinding>)ImmutableList.builder()
    .add(PoolAliasBinding.randomGroup(WeightedList.<List<PoolAliasBinding>>builder()
        .add(List.of(
            PoolAliasBinding.direct(spawner("contents/ranged"), spawner("ranged/skeleton")), 
            PoolAliasBinding.direct(spawner("contents/slow_ranged"), spawner("slow_ranged/skeleton"))))
        
        .add(List.of(
            PoolAliasBinding.direct(spawner("contents/ranged"), spawner("ranged/stray")), 
            PoolAliasBinding.direct(spawner("contents/slow_ranged"), spawner("slow_ranged/stray"))))
        
        .add(List.of(
            PoolAliasBinding.direct(spawner("contents/ranged"), spawner("ranged/poison_skeleton")), 
            PoolAliasBinding.direct(spawner("contents/slow_ranged"), spawner("slow_ranged/poison_skeleton"))))
        
        .build()))
    
    .add(PoolAliasBinding.random(spawner("contents/melee"), WeightedList.<String>builder()
        .add(spawner("melee/zombie"))
        .add(spawner("melee/husk"))
        .add(spawner("melee/spider"))
        .build()))
    
    .add(PoolAliasBinding.random(spawner("contents/small_melee"), WeightedList.<String>builder()
        .add(spawner("small_melee/slime"))
        .add(spawner("small_melee/cave_spider"))
        .add(spawner("small_melee/silverfish"))
        .add(spawner("small_melee/baby_zombie"))
        .build()))
    
    .build();
  
  public static String spawner(String alias) {
    return "trial_chambers/spawner/" + alias;
  }
  
  public static void bootstrap(BootstrapContext<StructureTemplatePool> context) {
    HolderGetter<StructureTemplatePool> pools = context.lookup(Registries.TEMPLATE_POOL);
    Holder<StructureTemplatePool> empty = pools.getOrThrow(Pools.EMPTY);
    Holder<StructureTemplatePool> hallwayFallback = pools.getOrThrow(HALLWAY_FALLBACK);
    HolderGetter<StructureProcessorList> processorLists = context.lookup(Registries.PROCESSOR_LIST);
    Holder<StructureProcessorList> trialChambersCopperBulbDegradation = processorLists.getOrThrow(ProcessorLists.TRIAL_CHAMBERS_COPPER_BULB_DEGRADATION);
    context.register(START, new StructureTemplatePool(empty, 
          
          List.of(
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/end_1", trialChambersCopperBulbDegradation), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/end_2", trialChambersCopperBulbDegradation), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "trial_chambers/chamber/entrance_cap", new StructureTemplatePool(empty, 
          
          List.of(
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/entrance_cap", trialChambersCopperBulbDegradation), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "trial_chambers/chambers/end", new StructureTemplatePool(hallwayFallback, 
          
          List.of(
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/chamber_1", trialChambersCopperBulbDegradation), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/assembly", trialChambersCopperBulbDegradation), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/eruption", trialChambersCopperBulbDegradation), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/slanted", trialChambersCopperBulbDegradation), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "trial_chambers/corridor", new StructureTemplatePool(empty, 
          
          List.of(
            
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/second_plate"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/intersection/intersection_1", trialChambersCopperBulbDegradation), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/intersection/intersection_2", trialChambersCopperBulbDegradation), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/intersection/intersection_3", trialChambersCopperBulbDegradation), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/first_plate"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/atrium_1", trialChambersCopperBulbDegradation), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/entrance_1", trialChambersCopperBulbDegradation), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/entrance_2", trialChambersCopperBulbDegradation), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/entrance_3", trialChambersCopperBulbDegradation), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "trial_chambers/chamber/addon", new StructureTemplatePool(empty, 
          
          List.of(
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/addon/full_stacked_walkway"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/addon/full_stacked_walkway_2"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/addon/full_corner_column"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/addon/grate_bridge"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/addon/hanging_platform"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/addon/short_grate_platform"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/addon/short_platform"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/addon/lower_staircase_down"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/addon/walkway_with_bridge_1"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/addon/c1_breeze"), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "trial_chambers/chamber/assembly", new StructureTemplatePool(empty, 
          
          List.of(
            
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/assembly/full_column"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/assembly/cover_1"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/assembly/cover_2"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/assembly/cover_3"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/assembly/cover_4"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/assembly/cover_5"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/assembly/cover_6"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/assembly/cover_7"), Integer.valueOf(5)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/assembly/platform_1"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/assembly/spawner_1"), Integer.valueOf(1)), 
            
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/assembly/hanging_1"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/assembly/hanging_2"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/assembly/hanging_3"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/assembly/hanging_4"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/assembly/hanging_5"), Integer.valueOf(4)), 
            
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/assembly/left_staircase_1"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/assembly/left_staircase_2"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/assembly/left_staircase_3"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/assembly/right_staircase_1"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/assembly/right_staircase_2"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/assembly/right_staircase_3"), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "trial_chambers/chamber/eruption", new StructureTemplatePool(empty, 
          
          List.of(
            
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/eruption/center_1"), Integer.valueOf(1)), 

            
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/eruption/breeze_slice_1"), Integer.valueOf(1)), 
            
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/eruption/slice_1"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/eruption/slice_2"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/eruption/slice_3"), Integer.valueOf(1)), 
            
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/eruption/quadrant_1"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/eruption/quadrant_2"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/eruption/quadrant_3"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/eruption/quadrant_4"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/eruption/quadrant_5"), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "trial_chambers/chamber/slanted", new StructureTemplatePool(empty, 
          
          List.of(
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/slanted/center"), Integer.valueOf(1)), 
            
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/slanted/hallway_1"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/slanted/hallway_2"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/slanted/hallway_3"), Integer.valueOf(1)), 
            
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/slanted/quadrant_1"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/slanted/quadrant_2"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/slanted/quadrant_3"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/slanted/quadrant_4"), Integer.valueOf(1)), 
            
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/slanted/ramp_1"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/slanted/ramp_2"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/slanted/ramp_3"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/slanted/ramp_4"), Integer.valueOf(1)), 
            
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/slanted/ominous_upper_arm_1"), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "trial_chambers/chamber/pedestal", new StructureTemplatePool(empty, 
          
          List.of(
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/pedestal/center_1"), Integer.valueOf(1)), 
            
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/pedestal/slice_1"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/pedestal/slice_2"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/pedestal/slice_3"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/pedestal/slice_4"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/pedestal/slice_5"), Integer.valueOf(3)), 
            
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/pedestal/ominous_slice_1"), Integer.valueOf(1)), 
            
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/pedestal/quadrant_1"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/pedestal/quadrant_2"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/pedestal/quadrant_3"), Integer.valueOf(1)), 
            
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/slanted/quadrant_1"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/slanted/quadrant_2"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/slanted/quadrant_3"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/slanted/quadrant_4"), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "trial_chambers/corridor/slices", new StructureTemplatePool(empty, 
          
          List.of(
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/straight_1", trialChambersCopperBulbDegradation), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/straight_2", trialChambersCopperBulbDegradation), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/straight_3", trialChambersCopperBulbDegradation), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/straight_4", trialChambersCopperBulbDegradation), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/straight_5", trialChambersCopperBulbDegradation), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/straight_6", trialChambersCopperBulbDegradation), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/straight_7", trialChambersCopperBulbDegradation), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/straight_8", trialChambersCopperBulbDegradation), Integer.valueOf(2))), StructureTemplatePool.Projection.RIGID));
    context.register(HALLWAY_FALLBACK, new StructureTemplatePool(empty, 
          
          List.of(
            Pair.of(StructurePoolElement.single("trial_chambers/hallway/rubble"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/hallway/rubble_chamber"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/hallway/rubble_thin"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/hallway/rubble_chamber_thin"), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "trial_chambers/hallway", new StructureTemplatePool(hallwayFallback, 
          
          List.of(
            
            Pair.of(StructurePoolElement.single("trial_chambers/hallway/corridor_connector_1"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/hallway/upper_hallway_connector", trialChambersCopperBulbDegradation), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/hallway/lower_hallway_connector", trialChambersCopperBulbDegradation), Integer.valueOf(1)), 
            
            Pair.of(StructurePoolElement.single("trial_chambers/hallway/rubble"), Integer.valueOf(1)), 

            
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/chamber_1", trialChambersCopperBulbDegradation), Integer.valueOf(150)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/chamber_2", trialChambersCopperBulbDegradation), Integer.valueOf(150)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/chamber_4", trialChambersCopperBulbDegradation), Integer.valueOf(150)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/chamber_8", trialChambersCopperBulbDegradation), Integer.valueOf(150)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/assembly", trialChambersCopperBulbDegradation), Integer.valueOf(150)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/eruption", trialChambersCopperBulbDegradation), Integer.valueOf(150)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/slanted", trialChambersCopperBulbDegradation), Integer.valueOf(150)), 
            Pair.of(StructurePoolElement.single("trial_chambers/chamber/pedestal", trialChambersCopperBulbDegradation), Integer.valueOf(150)), 

            
            Pair.of(StructurePoolElement.single("trial_chambers/hallway/rubble_chamber", trialChambersCopperBulbDegradation), Integer.valueOf(10)), 
            Pair.of(StructurePoolElement.single("trial_chambers/hallway/rubble_chamber_thin", trialChambersCopperBulbDegradation), Integer.valueOf(1)), 

            
            Pair.of(StructurePoolElement.single("trial_chambers/hallway/cache_1", trialChambersCopperBulbDegradation), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/hallway/left_corner", trialChambersCopperBulbDegradation), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/hallway/right_corner", trialChambersCopperBulbDegradation), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/hallway/corner_staircase", trialChambersCopperBulbDegradation), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/hallway/corner_staircase_down", trialChambersCopperBulbDegradation), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/hallway/long_straight_staircase", trialChambersCopperBulbDegradation), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/hallway/long_straight_staircase_down", trialChambersCopperBulbDegradation), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/hallway/straight", trialChambersCopperBulbDegradation), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/hallway/straight_staircase", trialChambersCopperBulbDegradation), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/hallway/straight_staircase_down", trialChambersCopperBulbDegradation), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/hallway/trapped_staircase", trialChambersCopperBulbDegradation), Integer.valueOf(1)), 

            
            Pair.of(StructurePoolElement.single("trial_chambers/hallway/encounter_1", trialChambersCopperBulbDegradation), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/hallway/encounter_2", trialChambersCopperBulbDegradation), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/hallway/encounter_3", trialChambersCopperBulbDegradation), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/hallway/encounter_4", trialChambersCopperBulbDegradation), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/hallway/encounter_5", trialChambersCopperBulbDegradation), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "trial_chambers/corridors/addon/lower", new StructureTemplatePool(empty, 
          
          List.of(
            Pair.of(StructurePoolElement.empty(), Integer.valueOf(8)), 
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/addon/staircase"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/addon/wall"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/addon/ladder_to_middle"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/addon/arrow_dispenser"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/addon/bridge_lower"), Integer.valueOf(2))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "trial_chambers/corridors/addon/middle", new StructureTemplatePool(empty, 
          
          List.of(
            Pair.of(StructurePoolElement.empty(), Integer.valueOf(8)), 
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/addon/open_walkway"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/addon/walled_walkway"), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "trial_chambers/corridors/addon/middle_upper", new StructureTemplatePool(empty, 
          
          List.of(
            Pair.of(StructurePoolElement.empty(), Integer.valueOf(6)), 
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/addon/open_walkway_upper"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/addon/chandelier_upper"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/addon/decoration_upper"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/addon/head_upper"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/addon/reward_upper"), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "trial_chambers/atrium", new StructureTemplatePool(empty, 
          
          List.of(
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/atrium/bogged_relief"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/atrium/breeze_relief"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/atrium/spiral_relief"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/atrium/spider_relief"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/atrium/grand_staircase_1"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/atrium/grand_staircase_2"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/atrium/grand_staircase_3"), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "trial_chambers/decor", new StructureTemplatePool(empty, 
          
          List.of(
            Pair.of(StructurePoolElement.empty(), Integer.valueOf(22)), 
            Pair.of(StructurePoolElement.single("trial_chambers/decor/empty_pot"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.single("trial_chambers/decor/dead_bush_pot"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.single("trial_chambers/decor/undecorated_pot"), Integer.valueOf(10)), 
            Pair.of(StructurePoolElement.single("trial_chambers/decor/flow_pot"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/decor/guster_pot"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/decor/scrape_pot"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/decor/candle_1"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/decor/candle_2"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/decor/candle_3"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/decor/candle_4"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/decor/barrel"), Integer.valueOf(2))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "trial_chambers/decor/disposal", new StructureTemplatePool(empty, 
          
          List.of(
            Pair.of(StructurePoolElement.single("trial_chambers/decor/disposal"), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "trial_chambers/decor/bed", new StructureTemplatePool(empty, 
          
          List.of(
            Pair.of(StructurePoolElement.single("trial_chambers/decor/white_bed"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.single("trial_chambers/decor/light_gray_bed"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.single("trial_chambers/decor/gray_bed"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.single("trial_chambers/decor/black_bed"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.single("trial_chambers/decor/brown_bed"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.single("trial_chambers/decor/red_bed"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.single("trial_chambers/decor/orange_bed"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.single("trial_chambers/decor/yellow_bed"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.single("trial_chambers/decor/lime_bed"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.single("trial_chambers/decor/green_bed"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.single("trial_chambers/decor/cyan_bed"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.single("trial_chambers/decor/light_blue_bed"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.single("trial_chambers/decor/blue_bed"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.single("trial_chambers/decor/purple_bed"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.single("trial_chambers/decor/magenta_bed"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.single("trial_chambers/decor/pink_bed"), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "trial_chambers/entrance", new StructureTemplatePool(empty, 
          
          List.of(
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/addon/display_1"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/addon/display_2"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/corridor/addon/display_3"), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "trial_chambers/decor/chamber", new StructureTemplatePool(empty, 
          
          List.of(
            Pair.of(StructurePoolElement.empty(), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.single("trial_chambers/decor/undecorated_pot"), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "trial_chambers/reward/all", new StructureTemplatePool(empty, 
          
          List.of(
            Pair.of(StructurePoolElement.single("trial_chambers/reward/vault"), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "trial_chambers/reward/ominous_vault", new StructureTemplatePool(empty, 
          
          List.of(
            Pair.of(StructurePoolElement.single("trial_chambers/reward/ominous_vault"), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "trial_chambers/reward/contents/default", new StructureTemplatePool(empty, 
          
          List.of(
            Pair.of(StructurePoolElement.single("trial_chambers/reward/vault"), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "trial_chambers/chests/supply", new StructureTemplatePool(empty, 
          
          List.of(
            Pair.of(StructurePoolElement.single("trial_chambers/chests/connectors/supply"), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "trial_chambers/chests/contents/supply", new StructureTemplatePool(empty, 
          
          List.of(
            Pair.of(StructurePoolElement.single("trial_chambers/chests/supply"), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "trial_chambers/spawner/ranged", new StructureTemplatePool(empty, 
          
          List.of(
            Pair.of(StructurePoolElement.single("trial_chambers/spawner/connectors/ranged"), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "trial_chambers/spawner/slow_ranged", new StructureTemplatePool(empty, 
          
          List.of(
            Pair.of(StructurePoolElement.single("trial_chambers/spawner/connectors/slow_ranged"), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "trial_chambers/spawner/melee", new StructureTemplatePool(empty, 
          
          List.of(
            Pair.of(StructurePoolElement.single("trial_chambers/spawner/connectors/melee"), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "trial_chambers/spawner/small_melee", new StructureTemplatePool(empty, 
          
          List.of(
            Pair.of(StructurePoolElement.single("trial_chambers/spawner/connectors/small_melee"), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "trial_chambers/spawner/breeze", new StructureTemplatePool(empty, 
          
          List.of(
            Pair.of(StructurePoolElement.single("trial_chambers/spawner/connectors/breeze"), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "trial_chambers/spawner/all", new StructureTemplatePool(empty, 
          
          List.of(
            Pair.of(StructurePoolElement.single("trial_chambers/spawner/connectors/ranged"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/spawner/connectors/melee"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/spawner/connectors/small_melee"), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "trial_chambers/spawner/contents/breeze", new StructureTemplatePool(empty, 
          
          List.of(
            Pair.of(StructurePoolElement.single("trial_chambers/spawner/breeze/breeze"), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "trial_chambers/dispensers/chamber", new StructureTemplatePool(empty, 
          
          List.of(
            Pair.of(StructurePoolElement.empty(), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/dispensers/chamber"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/dispensers/wall_dispenser"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.single("trial_chambers/dispensers/floor_dispenser"), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    PoolAliasBindings.registerTargetsAsPools(context, empty, ALIAS_BINDINGS);
  }
}
