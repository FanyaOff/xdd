package net.minecraft.data.worldgen;

import com.google.common.collect.ImmutableList;
import com.mojang.datafixers.util.Pair;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.placement.VillagePlacements;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;

public class DesertVillagePools {
  public static final ResourceKey<StructureTemplatePool> START = Pools.createKey("village/desert/town_centers");
  
  private static final ResourceKey<StructureTemplatePool> TERMINATORS_KEY = Pools.createKey("village/desert/terminators");
  
  private static final ResourceKey<StructureTemplatePool> ZOMBIE_TERMINATORS_KEY = Pools.createKey("village/desert/zombie/terminators");
  
  public static void bootstrap(BootstrapContext<StructureTemplatePool> context) {
    HolderGetter<PlacedFeature> placedFeatures = context.lookup(Registries.PLACED_FEATURE);
    Holder<PlacedFeature> patchCactusVillage = placedFeatures.getOrThrow(VillagePlacements.PATCH_CACTUS_VILLAGE);
    Holder<PlacedFeature> pileHayVillage = placedFeatures.getOrThrow(VillagePlacements.PILE_HAY_VILLAGE);
    HolderGetter<StructureProcessorList> processorLists = context.lookup(Registries.PROCESSOR_LIST);
    Holder<StructureProcessorList> zombieDesert = processorLists.getOrThrow(ProcessorLists.ZOMBIE_DESERT);
    Holder<StructureProcessorList> farmDesert = processorLists.getOrThrow(ProcessorLists.FARM_DESERT);
    HolderGetter<StructureTemplatePool> pools = context.lookup(Registries.TEMPLATE_POOL);
    Holder<StructureTemplatePool> empty = pools.getOrThrow(Pools.EMPTY);
    Holder<StructureTemplatePool> terminators = pools.getOrThrow(TERMINATORS_KEY);
    Holder<StructureTemplatePool> zombieTerminators = pools.getOrThrow(ZOMBIE_TERMINATORS_KEY);
    context.register(START, new StructureTemplatePool(empty, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/desert/town_centers/desert_meeting_point_1"), Integer.valueOf(98)), 
            Pair.of(StructurePoolElement.legacy("village/desert/town_centers/desert_meeting_point_2"), Integer.valueOf(98)), 
            Pair.of(StructurePoolElement.legacy("village/desert/town_centers/desert_meeting_point_3"), Integer.valueOf(49)), 
            Pair.of(StructurePoolElement.legacy("village/desert/zombie/town_centers/desert_meeting_point_1", zombieDesert), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/desert/zombie/town_centers/desert_meeting_point_2", zombieDesert), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/desert/zombie/town_centers/desert_meeting_point_3", zombieDesert), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "village/desert/streets", new StructureTemplatePool(terminators, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/desert/streets/corner_01"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.legacy("village/desert/streets/corner_02"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.legacy("village/desert/streets/straight_01"), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.legacy("village/desert/streets/straight_02"), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.legacy("village/desert/streets/straight_03"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.legacy("village/desert/streets/crossroad_01"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.legacy("village/desert/streets/crossroad_02"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.legacy("village/desert/streets/crossroad_03"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.legacy("village/desert/streets/square_01"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.legacy("village/desert/streets/square_02"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.legacy("village/desert/streets/turn_01"), Integer.valueOf(3))), StructureTemplatePool.Projection.TERRAIN_MATCHING));
    Pools.register(context, "village/desert/zombie/streets", new StructureTemplatePool(zombieTerminators, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/desert/zombie/streets/corner_01"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.legacy("village/desert/zombie/streets/corner_02"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.legacy("village/desert/zombie/streets/straight_01"), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.legacy("village/desert/zombie/streets/straight_02"), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.legacy("village/desert/zombie/streets/straight_03"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.legacy("village/desert/zombie/streets/crossroad_01"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.legacy("village/desert/zombie/streets/crossroad_02"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.legacy("village/desert/zombie/streets/crossroad_03"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.legacy("village/desert/zombie/streets/square_01"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.legacy("village/desert/zombie/streets/square_02"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.legacy("village/desert/zombie/streets/turn_01"), Integer.valueOf(3))), StructureTemplatePool.Projection.TERRAIN_MATCHING));
    Pools.register(context, "village/desert/houses", new StructureTemplatePool(terminators, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_small_house_1"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_small_house_2"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_small_house_3"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_small_house_4"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_small_house_5"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_small_house_6"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_small_house_7"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_small_house_8"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_medium_house_1"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_medium_house_2"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_butcher_shop_1"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_tool_smith_1"), Integer.valueOf(2)), new Pair[] { 
              Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_fletcher_house_1"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_shepherd_house_1"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_armorer_1"), Integer.valueOf(1)), 
              Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_fisher_1"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_tannery_1"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_cartographer_house_1"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_library_1"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_mason_1"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_weaponsmith_1"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_temple_1"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_temple_2"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_large_farm_1", farmDesert), Integer.valueOf(11)), 
              Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_farm_1", farmDesert), Integer.valueOf(4)), 
              Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_farm_2", farmDesert), Integer.valueOf(4)), 
              Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_animal_pen_1"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_animal_pen_2"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.empty(), Integer.valueOf(5)) }), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "village/desert/zombie/houses", new StructureTemplatePool(zombieTerminators, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/desert/zombie/houses/desert_small_house_1", zombieDesert), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/desert/zombie/houses/desert_small_house_2", zombieDesert), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/desert/zombie/houses/desert_small_house_3", zombieDesert), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/desert/zombie/houses/desert_small_house_4", zombieDesert), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/desert/zombie/houses/desert_small_house_5", zombieDesert), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/desert/zombie/houses/desert_small_house_6", zombieDesert), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/desert/zombie/houses/desert_small_house_7", zombieDesert), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/desert/zombie/houses/desert_small_house_8", zombieDesert), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/desert/zombie/houses/desert_medium_house_1", zombieDesert), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/desert/zombie/houses/desert_medium_house_2", zombieDesert), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_butcher_shop_1", zombieDesert), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_tool_smith_1", zombieDesert), Integer.valueOf(2)), new Pair[] { 
              Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_fletcher_house_1", zombieDesert), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_shepherd_house_1", zombieDesert), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_armorer_1", zombieDesert), Integer.valueOf(1)), 
              Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_fisher_1", zombieDesert), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_tannery_1", zombieDesert), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_cartographer_house_1", zombieDesert), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_library_1", zombieDesert), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_mason_1", zombieDesert), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_weaponsmith_1", zombieDesert), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_temple_1", zombieDesert), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_temple_2", zombieDesert), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_large_farm_1", zombieDesert), Integer.valueOf(7)), 
              Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_farm_1", zombieDesert), Integer.valueOf(4)), 
              Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_farm_2", zombieDesert), Integer.valueOf(4)), 
              Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_animal_pen_1", zombieDesert), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/desert/houses/desert_animal_pen_2", zombieDesert), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.empty(), Integer.valueOf(5)) }), StructureTemplatePool.Projection.RIGID));
    context.register(TERMINATORS_KEY, new StructureTemplatePool(empty, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/desert/terminators/terminator_01"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/desert/terminators/terminator_02"), Integer.valueOf(1))), StructureTemplatePool.Projection.TERRAIN_MATCHING));
    context.register(ZOMBIE_TERMINATORS_KEY, new StructureTemplatePool(empty, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/desert/terminators/terminator_01"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/desert/zombie/terminators/terminator_02"), Integer.valueOf(1))), StructureTemplatePool.Projection.TERRAIN_MATCHING));
    Pools.register(context, "village/desert/decor", new StructureTemplatePool(empty, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/desert/desert_lamp_1"), Integer.valueOf(10)), 
            Pair.of(StructurePoolElement.feature(patchCactusVillage), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.feature(pileHayVillage), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.empty(), Integer.valueOf(10))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "village/desert/zombie/decor", new StructureTemplatePool(empty, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/desert/desert_lamp_1", zombieDesert), Integer.valueOf(10)), 
            Pair.of(StructurePoolElement.feature(patchCactusVillage), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.feature(pileHayVillage), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.empty(), Integer.valueOf(10))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "village/desert/villagers", new StructureTemplatePool(empty, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/desert/villagers/nitwit"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/desert/villagers/baby"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/desert/villagers/unemployed"), Integer.valueOf(10))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "village/desert/camel", new StructureTemplatePool(empty, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/desert/camel_spawn"), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "village/desert/zombie/villagers", new StructureTemplatePool(empty, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/desert/zombie/villagers/nitwit"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/desert/zombie/villagers/unemployed"), Integer.valueOf(10))), StructureTemplatePool.Projection.RIGID));
  }
}
