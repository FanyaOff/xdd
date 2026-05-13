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

public class SnowyVillagePools {
  public static final ResourceKey<StructureTemplatePool> START = Pools.createKey("village/snowy/town_centers");
  
  private static final ResourceKey<StructureTemplatePool> TERMINATORS_KEY = Pools.createKey("village/snowy/terminators");
  
  public static void bootstrap(BootstrapContext<StructureTemplatePool> context) {
    HolderGetter<PlacedFeature> placedFeatures = context.lookup(Registries.PLACED_FEATURE);
    Holder<PlacedFeature> spruceVillage = placedFeatures.getOrThrow(VillagePlacements.SPRUCE_VILLAGE);
    Holder<PlacedFeature> pileSnowVillage = placedFeatures.getOrThrow(VillagePlacements.PILE_SNOW_VILLAGE);
    Holder<PlacedFeature> pileIceVillage = placedFeatures.getOrThrow(VillagePlacements.PILE_ICE_VILLAGE);
    HolderGetter<StructureProcessorList> processorLists = context.lookup(Registries.PROCESSOR_LIST);
    Holder<StructureProcessorList> streetSnowyOrTaiga = processorLists.getOrThrow(ProcessorLists.STREET_SNOWY_OR_TAIGA);
    Holder<StructureProcessorList> farmSnowy = processorLists.getOrThrow(ProcessorLists.FARM_SNOWY);
    Holder<StructureProcessorList> zombieSnowy = processorLists.getOrThrow(ProcessorLists.ZOMBIE_SNOWY);
    HolderGetter<StructureTemplatePool> pools = context.lookup(Registries.TEMPLATE_POOL);
    Holder<StructureTemplatePool> empty = pools.getOrThrow(Pools.EMPTY);
    Holder<StructureTemplatePool> terminators = pools.getOrThrow(TERMINATORS_KEY);
    context.register(START, new StructureTemplatePool(empty, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/snowy/town_centers/snowy_meeting_point_1"), Integer.valueOf(100)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/town_centers/snowy_meeting_point_2"), Integer.valueOf(50)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/town_centers/snowy_meeting_point_3"), Integer.valueOf(150)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/zombie/town_centers/snowy_meeting_point_1"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/zombie/town_centers/snowy_meeting_point_2"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/zombie/town_centers/snowy_meeting_point_3"), Integer.valueOf(3))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "village/snowy/streets", new StructureTemplatePool(terminators, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/snowy/streets/corner_01", streetSnowyOrTaiga), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/streets/corner_02", streetSnowyOrTaiga), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/streets/corner_03", streetSnowyOrTaiga), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/streets/square_01", streetSnowyOrTaiga), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/streets/straight_01", streetSnowyOrTaiga), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/streets/straight_02", streetSnowyOrTaiga), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/streets/straight_03", streetSnowyOrTaiga), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/streets/straight_04", streetSnowyOrTaiga), Integer.valueOf(7)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/streets/straight_06", streetSnowyOrTaiga), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/streets/straight_08", streetSnowyOrTaiga), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/streets/crossroad_02", streetSnowyOrTaiga), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/streets/crossroad_03", streetSnowyOrTaiga), Integer.valueOf(2)), new Pair[] { Pair.of(StructurePoolElement.legacy("village/snowy/streets/crossroad_04", streetSnowyOrTaiga), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/streets/crossroad_05", streetSnowyOrTaiga), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/streets/crossroad_06", streetSnowyOrTaiga), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/streets/turn_01", streetSnowyOrTaiga), Integer.valueOf(3)) }), StructureTemplatePool.Projection.TERRAIN_MATCHING));
    Pools.register(context, "village/snowy/zombie/streets", new StructureTemplatePool(terminators, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/snowy/zombie/streets/corner_01", streetSnowyOrTaiga), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/zombie/streets/corner_02", streetSnowyOrTaiga), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/zombie/streets/corner_03", streetSnowyOrTaiga), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/zombie/streets/square_01", streetSnowyOrTaiga), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/zombie/streets/straight_01", streetSnowyOrTaiga), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/zombie/streets/straight_02", streetSnowyOrTaiga), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/zombie/streets/straight_03", streetSnowyOrTaiga), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/zombie/streets/straight_04", streetSnowyOrTaiga), Integer.valueOf(7)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/zombie/streets/straight_06", streetSnowyOrTaiga), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/zombie/streets/straight_08", streetSnowyOrTaiga), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/zombie/streets/crossroad_02", streetSnowyOrTaiga), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/zombie/streets/crossroad_03", streetSnowyOrTaiga), Integer.valueOf(2)), new Pair[] { Pair.of(StructurePoolElement.legacy("village/snowy/zombie/streets/crossroad_04", streetSnowyOrTaiga), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/zombie/streets/crossroad_05", streetSnowyOrTaiga), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/zombie/streets/crossroad_06", streetSnowyOrTaiga), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/zombie/streets/turn_01", streetSnowyOrTaiga), Integer.valueOf(3)) }), StructureTemplatePool.Projection.TERRAIN_MATCHING));
    Pools.register(context, "village/snowy/houses", new StructureTemplatePool(terminators, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_small_house_1"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_small_house_2"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_small_house_3"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_small_house_4"), Integer.valueOf(3)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_small_house_5"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_small_house_6"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_small_house_7"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_small_house_8"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_medium_house_1"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_medium_house_2"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_medium_house_3"), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_butchers_shop_1"), Integer.valueOf(2)), new Pair[] { 
              Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_butchers_shop_2"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_tool_smith_1"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_fletcher_house_1"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_shepherds_house_1"), Integer.valueOf(3)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_armorer_house_1"), Integer.valueOf(1)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_armorer_house_2"), Integer.valueOf(1)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_fisher_cottage"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_tannery_1"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_cartographer_house_1"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_library_1"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_masons_house_1"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_masons_house_2"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_weapon_smith_1"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_temple_1"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_farm_1", farmSnowy), Integer.valueOf(3)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_farm_2", farmSnowy), Integer.valueOf(3)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_animal_pen_1"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_animal_pen_2"), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.empty(), Integer.valueOf(6)) }), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "village/snowy/zombie/houses", new StructureTemplatePool(terminators, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/snowy/zombie/houses/snowy_small_house_1", zombieSnowy), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/zombie/houses/snowy_small_house_2", zombieSnowy), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/zombie/houses/snowy_small_house_3", zombieSnowy), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/zombie/houses/snowy_small_house_4", zombieSnowy), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/zombie/houses/snowy_small_house_5", zombieSnowy), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/zombie/houses/snowy_small_house_6", zombieSnowy), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/zombie/houses/snowy_small_house_7", zombieSnowy), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/zombie/houses/snowy_small_house_8", zombieSnowy), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/zombie/houses/snowy_medium_house_1", zombieSnowy), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/zombie/houses/snowy_medium_house_2", zombieSnowy), Integer.valueOf(2)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/zombie/houses/snowy_medium_house_3", zombieSnowy), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_butchers_shop_1", zombieSnowy), Integer.valueOf(2)), new Pair[] { 
              Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_butchers_shop_2", zombieSnowy), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_tool_smith_1", zombieSnowy), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_fletcher_house_1", zombieSnowy), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_shepherds_house_1", zombieSnowy), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_armorer_house_1", zombieSnowy), Integer.valueOf(1)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_armorer_house_2", zombieSnowy), Integer.valueOf(1)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_fisher_cottage", zombieSnowy), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_tannery_1", zombieSnowy), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_cartographer_house_1", zombieSnowy), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_library_1", zombieSnowy), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_masons_house_1", zombieSnowy), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_masons_house_2", zombieSnowy), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_weapon_smith_1", zombieSnowy), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_temple_1", zombieSnowy), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_farm_1", zombieSnowy), Integer.valueOf(3)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_farm_2", zombieSnowy), Integer.valueOf(3)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_animal_pen_1", zombieSnowy), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.legacy("village/snowy/houses/snowy_animal_pen_2", zombieSnowy), Integer.valueOf(2)), 
              Pair.of(StructurePoolElement.empty(), Integer.valueOf(6)) }), StructureTemplatePool.Projection.RIGID));
    context.register(TERMINATORS_KEY, new StructureTemplatePool(empty, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/plains/terminators/terminator_01", streetSnowyOrTaiga), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/plains/terminators/terminator_02", streetSnowyOrTaiga), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/plains/terminators/terminator_03", streetSnowyOrTaiga), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/plains/terminators/terminator_04", streetSnowyOrTaiga), Integer.valueOf(1))), StructureTemplatePool.Projection.TERRAIN_MATCHING));
    Pools.register(context, "village/snowy/trees", new StructureTemplatePool(empty, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.feature(spruceVillage), Integer.valueOf(1))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "village/snowy/decor", new StructureTemplatePool(empty, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/snowy/snowy_lamp_post_01"), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/snowy_lamp_post_02"), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/snowy_lamp_post_03"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.feature(spruceVillage), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.feature(pileSnowVillage), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.feature(pileIceVillage), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.empty(), Integer.valueOf(9))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "village/snowy/zombie/decor", new StructureTemplatePool(empty, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/snowy/snowy_lamp_post_01", zombieSnowy), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/snowy_lamp_post_02", zombieSnowy), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/snowy_lamp_post_03", zombieSnowy), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.feature(spruceVillage), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.feature(pileSnowVillage), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.feature(pileIceVillage), Integer.valueOf(4)), 
            Pair.of(StructurePoolElement.empty(), Integer.valueOf(7))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "village/snowy/villagers", new StructureTemplatePool(empty, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/snowy/villagers/nitwit"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/villagers/baby"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/villagers/unemployed"), Integer.valueOf(10))), StructureTemplatePool.Projection.RIGID));
    Pools.register(context, "village/snowy/zombie/villagers", new StructureTemplatePool(empty, 
          
          (List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>)ImmutableList.of(
            Pair.of(StructurePoolElement.legacy("village/snowy/zombie/villagers/nitwit"), Integer.valueOf(1)), 
            Pair.of(StructurePoolElement.legacy("village/snowy/zombie/villagers/unemployed"), Integer.valueOf(10))), StructureTemplatePool.Projection.RIGID));
  }
}
