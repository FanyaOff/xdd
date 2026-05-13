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

public class PlainVillagePools {
  public static final ResourceKey<StructureTemplatePool> START = Pools.createKey("village/plains/town_centers");
  
  private static final ResourceKey<StructureTemplatePool> TERMINATORS_KEY = Pools.createKey("village/plains/terminators");
  
  public static void bootstrap(BootstrapContext<StructureTemplatePool> context) {
    HolderGetter<PlacedFeature> placedFeatures = context.lookup(Registries.PLACED_FEATURE);
    Holder<PlacedFeature> oakVillage = placedFeatures.getOrThrow(VillagePlacements.OAK_VILLAGE);
    Holder<PlacedFeature> flowerPlainVillage = placedFeatures.getOrThrow(VillagePlacements.FLOWER_PLAIN_VILLAGE);
    Holder<PlacedFeature> pileHayVillage = placedFeatures.getOrThrow(VillagePlacements.PILE_HAY_VILLAGE);
    HolderGetter<StructureProcessorList> processorLists = context.lookup(Registries.PROCESSOR_LIST);
    Holder<StructureProcessorList> mossify10Percent = processorLists.getOrThrow(ProcessorLists.MOSSIFY_10_PERCENT);
    Holder<StructureProcessorList> mossify20Percent = processorLists.getOrThrow(ProcessorLists.MOSSIFY_20_PERCENT);
    Holder<StructureProcessorList> mossify70Percent = processorLists.getOrThrow(ProcessorLists.MOSSIFY_70_PERCENT);
    Holder<StructureProcessorList> zombiePlains = processorLists.getOrThrow(ProcessorLists.ZOMBIE_PLAINS);
    Holder<StructureProcessorList> streetPlains = processorLists.getOrThrow(ProcessorLists.STREET_PLAINS);
    Holder<StructureProcessorList> farmPlains = processorLists.getOrThrow(ProcessorLists.FARM_PLAINS);
    HolderGetter<StructureTemplatePool> pools = context.lookup(Registries.TEMPLATE_POOL);
    Holder<StructureTemplatePool> empty = pools.getOrThrow(Pools.EMPTY);
    Holder<StructureTemplatePool> terminators = pools.getOrThrow(TERMINATORS_KEY);
    context.register(START, new StructureTemplatePool(empty, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/plains/town_centers/plains_fountain_01", mossify20Percent), Integer.valueOf(50)), 
            Pair.of(StructurePoolElement.legacy("village/plains/town_centers/plains_meeting_point_1", mossify20Percent), Integer.valueOf(50)), 
            Pair.of(StructurePoolElement.legacy("village/plains/town_centers/plains_meeting_point_2"), Integer.valueOf(50)), 
            Pair.of(StructurePoolElement.legacy("village/plains/town_centers/plains_meeting_point_3", mossify70Percent), Integer.valueOf(50)), 
            Pair.of(StructurePoolElement.legacy("village/plains/zombie/town_centers/plains_fountain_01", zombiePlains), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/plains/zombie/town_centers/plains_meeting_point_1", zombiePlains), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/plains/zombie/town_centers/plains_meeting_point_2", zombiePlains), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/plains/zombie/town_centers/plains_meeting_point_3", zombiePlains), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "village/plains/streets", new StructureTemplatePool(terminators, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/plains/streets/corner_01", streetPlains), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/plains/streets/corner_02", streetPlains), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/plains/streets/corner_03", streetPlains), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/plains/streets/straight_01", streetPlains), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.legacy("village/plains/streets/straight_02", streetPlains), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.legacy("village/plains/streets/straight_03", streetPlains), Integer.valueOf(7)), 
            Pair.of(StructurePoolElement.legacy("village/plains/streets/straight_04", streetPlains), Integer.valueOf(7)), 
            Pair.of(StructurePoolElement.legacy("village/plains/streets/straight_05", streetPlains), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.legacy("village/plains/streets/straight_06", streetPlains), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.legacy("village/plains/streets/crossroad_01", streetPlains), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/plains/streets/crossroad_02", streetPlains), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/plains/streets/crossroad_03", streetPlains), Integer.valueOf(2)), new Pair[] { Pair.of(StructurePoolElement.legacy("village/plains/streets/crossroad_04", streetPlains), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/plains/streets/crossroad_05", streetPlains), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/plains/streets/crossroad_06", streetPlains), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/plains/streets/turn_01", streetPlains), Integer.valueOf(3)) }), StructureTemplatePool.Projection.TERRAIN_MATCHING));
    Pools.register(context, "village/plains/zombie/streets", new StructureTemplatePool(terminators, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/plains/zombie/streets/corner_01", streetPlains), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/plains/zombie/streets/corner_02", streetPlains), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/plains/zombie/streets/corner_03", streetPlains), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/plains/zombie/streets/straight_01", streetPlains), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.legacy("village/plains/zombie/streets/straight_02", streetPlains), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.legacy("village/plains/zombie/streets/straight_03", streetPlains), Integer.valueOf(7)), 
            Pair.of(StructurePoolElement.legacy("village/plains/zombie/streets/straight_04", streetPlains), Integer.valueOf(7)), 
            Pair.of(StructurePoolElement.legacy("village/plains/zombie/streets/straight_05", streetPlains), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.legacy("village/plains/zombie/streets/straight_06", streetPlains), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.legacy("village/plains/zombie/streets/crossroad_01", streetPlains), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/plains/zombie/streets/crossroad_02", streetPlains), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/plains/zombie/streets/crossroad_03", streetPlains), Integer.valueOf(2)), new Pair[] { Pair.of(StructurePoolElement.legacy("village/plains/zombie/streets/crossroad_04", streetPlains), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/plains/zombie/streets/crossroad_05", streetPlains), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/plains/zombie/streets/crossroad_06", streetPlains), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/plains/zombie/streets/turn_01", streetPlains), Integer.valueOf(3)) }), StructureTemplatePool.Projection.TERRAIN_MATCHING));
    Pools.register(context, "village/plains/houses", new StructureTemplatePool(terminators, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_small_house_1", mossify10Percent), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_small_house_2", mossify10Percent), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_small_house_3", mossify10Percent), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_small_house_4", mossify10Percent), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_small_house_5", mossify10Percent), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_small_house_6", mossify10Percent), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_small_house_7", mossify10Percent), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_small_house_8", mossify10Percent), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_medium_house_1", mossify10Percent), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_medium_house_2", mossify10Percent), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_big_house_1", mossify10Percent), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_butcher_shop_1", mossify10Percent), Integer.valueOf(2)), new Pair[] { 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_butcher_shop_2", mossify10Percent), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_tool_smith_1", mossify10Percent), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_fletcher_house_1", mossify10Percent), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_shepherds_house_1"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_armorer_house_1", mossify10Percent), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_fisher_cottage_1", mossify10Percent), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_tannery_1", mossify10Percent), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_cartographer_1", mossify10Percent), Integer.valueOf(1)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_library_1", mossify10Percent), Integer.valueOf(5)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_library_2", mossify10Percent), Integer.valueOf(1)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_masons_house_1", mossify10Percent), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_weaponsmith_1", mossify10Percent), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_temple_3", mossify10Percent), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_temple_4", mossify10Percent), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_stable_1", mossify10Percent), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_stable_2"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_large_farm_1", farmPlains), Integer.valueOf(4)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_small_farm_1", farmPlains), Integer.valueOf(4)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_animal_pen_1"), Integer.valueOf(1)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_animal_pen_2"), Integer.valueOf(1)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_animal_pen_3"), Integer.valueOf(5)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_accessory_1"), Integer.valueOf(1)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_meeting_point_4", mossify70Percent), Integer.valueOf(3)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_meeting_point_5"), Integer.valueOf(1)), 
              Pair.of(StructurePoolElement.empty(), Integer.valueOf(10)) }), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "village/plains/zombie/houses", new StructureTemplatePool(terminators, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/plains/zombie/houses/plains_small_house_1", zombiePlains), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/plains/zombie/houses/plains_small_house_2", zombiePlains), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/plains/zombie/houses/plains_small_house_3", zombiePlains), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/plains/zombie/houses/plains_small_house_4", zombiePlains), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/plains/zombie/houses/plains_small_house_5", zombiePlains), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/plains/zombie/houses/plains_small_house_6", zombiePlains), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/plains/zombie/houses/plains_small_house_7", zombiePlains), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/plains/zombie/houses/plains_small_house_8", zombiePlains), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/plains/zombie/houses/plains_medium_house_1", zombiePlains), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/plains/zombie/houses/plains_medium_house_2", zombiePlains), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/plains/zombie/houses/plains_big_house_1", zombiePlains), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_butcher_shop_1", zombiePlains), Integer.valueOf(2)), new Pair[] { 
              Pair.of(StructurePoolElement.legacy("village/plains/zombie/houses/plains_butcher_shop_2", zombiePlains), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_tool_smith_1", zombiePlains), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/plains/zombie/houses/plains_fletcher_house_1", zombiePlains), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/plains/zombie/houses/plains_shepherds_house_1", zombiePlains), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_armorer_house_1", zombiePlains), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_fisher_cottage_1", zombiePlains), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_tannery_1", zombiePlains), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_cartographer_1", zombiePlains), Integer.valueOf(1)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_library_1", zombiePlains), Integer.valueOf(3)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_library_2", zombiePlains), Integer.valueOf(1)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_masons_house_1", zombiePlains), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_weaponsmith_1", zombiePlains), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_temple_3", zombiePlains), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_temple_4", zombiePlains), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/plains/zombie/houses/plains_stable_1", zombiePlains), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_stable_2", zombiePlains), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_large_farm_1", zombiePlains), Integer.valueOf(4)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_small_farm_1", zombiePlains), Integer.valueOf(4)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_animal_pen_1", zombiePlains), Integer.valueOf(1)), 
              Pair.of(StructurePoolElement.legacy("village/plains/houses/plains_animal_pen_2", zombiePlains), Integer.valueOf(1)), 
              Pair.of(StructurePoolElement.legacy("village/plains/zombie/houses/plains_animal_pen_3", zombiePlains), Integer.valueOf(5)), 
              Pair.of(StructurePoolElement.legacy("village/plains/zombie/houses/plains_meeting_point_4", zombiePlains), Integer.valueOf(3)), 
              Pair.of(StructurePoolElement.legacy("village/plains/zombie/houses/plains_meeting_point_5", zombiePlains), Integer.valueOf(1)), 
              Pair.of(StructurePoolElement.empty(), Integer.valueOf(10)) }), StructureTemplatePool.Projection.RIGID));
    context.register(TERMINATORS_KEY, new StructureTemplatePool(empty, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/plains/terminators/terminator_01", streetPlains), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/plains/terminators/terminator_02", streetPlains), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/plains/terminators/terminator_03", streetPlains), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/plains/terminators/terminator_04", streetPlains), Integer.valueOf(1))), StructureTemplatePool.Projection.TERRAIN_MATCHING));
    Pools.register(context, "village/plains/trees", new StructureTemplatePool(empty, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.feature(oakVillage), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "village/plains/decor", new StructureTemplatePool(empty, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/plains/plains_lamp_1"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.feature(oakVillage), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.feature(flowerPlainVillage), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.feature(pileHayVillage), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.empty(), Integer.valueOf(2))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "village/plains/zombie/decor", new StructureTemplatePool(empty, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/plains/plains_lamp_1", zombiePlains), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.feature(oakVillage), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.feature(flowerPlainVillage), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.feature(pileHayVillage), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.empty(), Integer.valueOf(2))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "village/plains/villagers", new StructureTemplatePool(empty, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/plains/villagers/nitwit"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/plains/villagers/baby"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/plains/villagers/unemployed"), Integer.valueOf(10))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "village/plains/zombie/villagers", new StructureTemplatePool(empty, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/plains/zombie/villagers/nitwit"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/plains/zombie/villagers/unemployed"), Integer.valueOf(10))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "village/common/animals", new StructureTemplatePool(empty, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/common/animals/cows_1"), Integer.valueOf(7)), 
            Pair.of(StructurePoolElement.legacy("village/common/animals/pigs_1"), Integer.valueOf(7)), 
            Pair.of(StructurePoolElement.legacy("village/common/animals/horses_1"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/common/animals/horses_2"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/common/animals/horses_3"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/common/animals/horses_4"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/common/animals/horses_5"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/common/animals/sheep_1"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/common/animals/sheep_2"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.empty(), Integer.valueOf(5))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "village/common/sheep", new StructureTemplatePool(empty, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/common/animals/sheep_1"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/common/animals/sheep_2"), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "village/common/cats", new StructureTemplatePool(empty, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/common/animals/cat_black"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/common/animals/cat_british"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/common/animals/cat_calico"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/common/animals/cat_persian"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/common/animals/cat_ragdoll"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/common/animals/cat_red"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/common/animals/cat_siamese"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/common/animals/cat_tabby"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/common/animals/cat_white"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/common/animals/cat_jellie"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.empty(), Integer.valueOf(3))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "village/common/butcher_animals", new StructureTemplatePool(empty, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/common/animals/cows_1"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.legacy("village/common/animals/pigs_1"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.legacy("village/common/animals/sheep_1"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/common/animals/sheep_2"), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "village/common/iron_golem", new StructureTemplatePool(empty, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/common/iron_golem"), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "village/common/well_bottoms", new StructureTemplatePool(empty, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/common/well_bottom"), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
  }
}
