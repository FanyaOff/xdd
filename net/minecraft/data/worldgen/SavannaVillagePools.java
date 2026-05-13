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

public class SavannaVillagePools {
  public static final ResourceKey<StructureTemplatePool> START = Pools.createKey("village/savanna/town_centers");
  
  private static final ResourceKey<StructureTemplatePool> TERMINATORS_KEY = Pools.createKey("village/savanna/terminators");
  
  private static final ResourceKey<StructureTemplatePool> ZOMBIE_TERMINATORS_KEY = Pools.createKey("village/savanna/zombie/terminators");
  
  public static void bootstrap(BootstrapContext<StructureTemplatePool> context) {
    HolderGetter<PlacedFeature> placedFeatures = context.lookup(Registries.PLACED_FEATURE);
    Holder<PlacedFeature> acaciaVillage = placedFeatures.getOrThrow(VillagePlacements.ACACIA_VILLAGE);
    Holder<PlacedFeature> pileHayVillage = placedFeatures.getOrThrow(VillagePlacements.PILE_HAY_VILLAGE);
    Holder<PlacedFeature> pileMelonVillage = placedFeatures.getOrThrow(VillagePlacements.PILE_MELON_VILLAGE);
    HolderGetter<StructureProcessorList> processorLists = context.lookup(Registries.PROCESSOR_LIST);
    Holder<StructureProcessorList> zombieSavanna = processorLists.getOrThrow(ProcessorLists.ZOMBIE_SAVANNA);
    Holder<StructureProcessorList> streetSavanna = processorLists.getOrThrow(ProcessorLists.STREET_SAVANNA);
    Holder<StructureProcessorList> farmSavanna = processorLists.getOrThrow(ProcessorLists.FARM_SAVANNA);
    HolderGetter<StructureTemplatePool> pools = context.lookup(Registries.TEMPLATE_POOL);
    Holder<StructureTemplatePool> empty = pools.getOrThrow(Pools.EMPTY);
    Holder<StructureTemplatePool> terminators = pools.getOrThrow(TERMINATORS_KEY);
    Holder<StructureTemplatePool> zombieTerminators = pools.getOrThrow(ZOMBIE_TERMINATORS_KEY);
    context.register(START, new StructureTemplatePool(empty, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/savanna/town_centers/savanna_meeting_point_1"), Integer.valueOf(100)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/town_centers/savanna_meeting_point_2"), Integer.valueOf(50)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/town_centers/savanna_meeting_point_3"), Integer.valueOf(150)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/town_centers/savanna_meeting_point_4"), Integer.valueOf(150)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/zombie/town_centers/savanna_meeting_point_1", zombieSavanna), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/zombie/town_centers/savanna_meeting_point_2", zombieSavanna), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/zombie/town_centers/savanna_meeting_point_3", zombieSavanna), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/zombie/town_centers/savanna_meeting_point_4", zombieSavanna), Integer.valueOf(3))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "village/savanna/streets", new StructureTemplatePool(terminators, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/savanna/streets/corner_01", streetSavanna), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/streets/corner_03", streetSavanna), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/streets/straight_02", streetSavanna), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/streets/straight_04", streetSavanna), Integer.valueOf(7)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/streets/straight_05", streetSavanna), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/streets/straight_06", streetSavanna), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/streets/straight_08", streetSavanna), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/streets/straight_09", streetSavanna), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/streets/straight_10", streetSavanna), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/streets/straight_11", streetSavanna), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/streets/crossroad_02", streetSavanna), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/streets/crossroad_03", streetSavanna), Integer.valueOf(2)), new Pair[] { Pair.of(StructurePoolElement.legacy("village/savanna/streets/crossroad_04", streetSavanna), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/streets/crossroad_05", streetSavanna), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/streets/crossroad_06", streetSavanna), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/streets/crossroad_07", streetSavanna), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/streets/split_01", streetSavanna), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/streets/split_02", streetSavanna), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/streets/turn_01", streetSavanna), Integer.valueOf(3)) }), StructureTemplatePool.Projection.TERRAIN_MATCHING));
    Pools.register(context, "village/savanna/zombie/streets", new StructureTemplatePool(zombieTerminators, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/savanna/zombie/streets/corner_01", streetSavanna), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/zombie/streets/corner_03", streetSavanna), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/zombie/streets/straight_02", streetSavanna), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/zombie/streets/straight_04", streetSavanna), Integer.valueOf(7)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/zombie/streets/straight_05", streetSavanna), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/zombie/streets/straight_06", streetSavanna), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/zombie/streets/straight_08", streetSavanna), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/zombie/streets/straight_09", streetSavanna), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/zombie/streets/straight_10", streetSavanna), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/zombie/streets/straight_11", streetSavanna), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/zombie/streets/crossroad_02", streetSavanna), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/zombie/streets/crossroad_03", streetSavanna), Integer.valueOf(2)), new Pair[] { Pair.of(StructurePoolElement.legacy("village/savanna/zombie/streets/crossroad_04", streetSavanna), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/zombie/streets/crossroad_05", streetSavanna), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/zombie/streets/crossroad_06", streetSavanna), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/zombie/streets/crossroad_07", streetSavanna), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/zombie/streets/split_01", streetSavanna), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/zombie/streets/split_02", streetSavanna), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/zombie/streets/turn_01", streetSavanna), Integer.valueOf(3)) }), StructureTemplatePool.Projection.TERRAIN_MATCHING));
    Pools.register(context, "village/savanna/houses", new StructureTemplatePool(terminators, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_small_house_1"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_small_house_2"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_small_house_3"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_small_house_4"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_small_house_5"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_small_house_6"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_small_house_7"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_small_house_8"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_medium_house_1"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_medium_house_2"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_butchers_shop_1"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_butchers_shop_2"), Integer.valueOf(2)), new Pair[] { 
              Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_tool_smith_1"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_fletcher_house_1"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_shepherd_1"), Integer.valueOf(7)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_armorer_1"), Integer.valueOf(1)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_fisher_cottage_1"), Integer.valueOf(3)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_tannery_1"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_cartographer_1"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_library_1"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_mason_1"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_weaponsmith_1"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_weaponsmith_2"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_temple_1"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_temple_2"), Integer.valueOf(3)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_large_farm_1", farmSavanna), Integer.valueOf(4)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_large_farm_2", farmSavanna), Integer.valueOf(6)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_small_farm", farmSavanna), Integer.valueOf(4)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_animal_pen_1"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_animal_pen_2"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_animal_pen_3"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.empty(), Integer.valueOf(5)) }), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "village/savanna/zombie/houses", new StructureTemplatePool(zombieTerminators, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/savanna/zombie/houses/savanna_small_house_1", zombieSavanna), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/zombie/houses/savanna_small_house_2", zombieSavanna), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/zombie/houses/savanna_small_house_3", zombieSavanna), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/zombie/houses/savanna_small_house_4", zombieSavanna), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/zombie/houses/savanna_small_house_5", zombieSavanna), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/zombie/houses/savanna_small_house_6", zombieSavanna), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/zombie/houses/savanna_small_house_7", zombieSavanna), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/zombie/houses/savanna_small_house_8", zombieSavanna), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/zombie/houses/savanna_medium_house_1", zombieSavanna), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/zombie/houses/savanna_medium_house_2", zombieSavanna), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_butchers_shop_1", zombieSavanna), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_butchers_shop_2", zombieSavanna), Integer.valueOf(2)), new Pair[] { 
              Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_tool_smith_1", zombieSavanna), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_fletcher_house_1", zombieSavanna), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_shepherd_1", zombieSavanna), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_armorer_1", zombieSavanna), Integer.valueOf(1)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_fisher_cottage_1", zombieSavanna), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_tannery_1", zombieSavanna), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_cartographer_1", zombieSavanna), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_library_1", zombieSavanna), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_mason_1", zombieSavanna), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_weaponsmith_1", zombieSavanna), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_weaponsmith_2", zombieSavanna), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_temple_1", zombieSavanna), Integer.valueOf(1)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_temple_2", zombieSavanna), Integer.valueOf(3)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_large_farm_1", zombieSavanna), Integer.valueOf(4)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/zombie/houses/savanna_large_farm_2", zombieSavanna), Integer.valueOf(4)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_small_farm", zombieSavanna), Integer.valueOf(4)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/houses/savanna_animal_pen_1", zombieSavanna), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/zombie/houses/savanna_animal_pen_2", zombieSavanna), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/savanna/zombie/houses/savanna_animal_pen_3", zombieSavanna), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.empty(), Integer.valueOf(5)) }), StructureTemplatePool.Projection.RIGID));
    context.register(TERMINATORS_KEY, new StructureTemplatePool(empty, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/plains/terminators/terminator_01", streetSavanna), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/plains/terminators/terminator_02", streetSavanna), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/plains/terminators/terminator_03", streetSavanna), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/plains/terminators/terminator_04", streetSavanna), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/terminators/terminator_05", streetSavanna), Integer.valueOf(1))), StructureTemplatePool.Projection.TERRAIN_MATCHING));
    context.register(ZOMBIE_TERMINATORS_KEY, new StructureTemplatePool(empty, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/plains/terminators/terminator_01", streetSavanna), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/plains/terminators/terminator_02", streetSavanna), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/plains/terminators/terminator_03", streetSavanna), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/plains/terminators/terminator_04", streetSavanna), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/zombie/terminators/terminator_05", streetSavanna), Integer.valueOf(1))), StructureTemplatePool.Projection.TERRAIN_MATCHING));
    Pools.register(context, "village/savanna/trees", new StructureTemplatePool(empty, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.feature(acaciaVillage), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "village/savanna/decor", new StructureTemplatePool(empty, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/savanna/savanna_lamp_post_01"), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.feature(acaciaVillage), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.feature(pileHayVillage), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.feature(pileMelonVillage), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.empty(), Integer.valueOf(4))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "village/savanna/zombie/decor", new StructureTemplatePool(empty, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/savanna/savanna_lamp_post_01", zombieSavanna), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.feature(acaciaVillage), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.feature(pileHayVillage), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.feature(pileMelonVillage), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.empty(), Integer.valueOf(4))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "village/savanna/villagers", new StructureTemplatePool(empty, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/savanna/villagers/nitwit"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/villagers/baby"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/villagers/unemployed"), Integer.valueOf(10))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "village/savanna/zombie/villagers", new StructureTemplatePool(empty, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/savanna/zombie/villagers/nitwit"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/savanna/zombie/villagers/unemployed"), Integer.valueOf(10))), StructureTemplatePool.Projection.RIGID));
  }
}
