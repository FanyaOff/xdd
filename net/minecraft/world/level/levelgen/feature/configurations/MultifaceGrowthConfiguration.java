package net.minecraft.world.level.levelgen.feature.configurations;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function7;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.MultifaceSpreadeableBlock;

public class MultifaceGrowthConfiguration implements FeatureConfiguration {
  public static final Codec<MultifaceGrowthConfiguration> CODEC = RecordCodecBuilder.create(i -> i.group((App)
        BuiltInRegistries.BLOCK.byNameCodec().validate(MultifaceGrowthConfiguration::validateBlock).fieldOf("block").forGetter(c -> c.placeBlock), 
        (App)Codec.intRange(1, 64).optionalFieldOf("search_range", Integer.valueOf(10)).forGetter(c -> c.searchRange), (App)
        Codec.BOOL.optionalFieldOf("can_place_on_floor", Boolean.valueOf(false)).forGetter(c -> c.canPlaceOnFloor), (App)
        Codec.BOOL.optionalFieldOf("can_place_on_ceiling", Boolean.valueOf(false)).forGetter(c -> c.canPlaceOnCeiling), (App)
        Codec.BOOL.optionalFieldOf("can_place_on_wall", Boolean.valueOf(false)).forGetter(c -> c.canPlaceOnWall), 
        (App)Codec.floatRange(0.0F, 1.0F).optionalFieldOf("chance_of_spreading", Float.valueOf(0.5F)).forGetter(c -> c.chanceOfSpreading), 
        (App)RegistryCodecs.homogeneousList((ResourceKey)Registries.BLOCK).fieldOf("can_be_placed_on").forGetter(c -> c.canBePlacedOn))
      .apply((Applicative)i, MultifaceGrowthConfiguration::new));
  
  public final Block placeBlock;
  
  public final int searchRange;
  
  public final boolean canPlaceOnFloor;
  
  public final boolean canPlaceOnCeiling;
  
  public final boolean canPlaceOnWall;
  
  public final float chanceOfSpreading;
  
  public final HolderSet<Block> canBePlacedOn;
  
  private final ObjectArrayList<Direction> validDirections;
  
  private static DataResult<Block> validateBlock(Block block) {
    MultifaceSpreadeableBlock multifaceBlock = (MultifaceSpreadeableBlock)block;
    return (block instanceof MultifaceSpreadeableBlock) ? 
      DataResult.success(multifaceBlock) : 
      DataResult.error(() -> "Growth block should be a multiface spreadeable block");
  }
  
  public MultifaceGrowthConfiguration(Block placeBlock, int searchRange, boolean canPlaceOnFloor, boolean canPlaceOnCeiling, boolean canPlaceOnWall, float chanceOfSpreading, HolderSet<Block> canBePlacedOn) {
    this.placeBlock = placeBlock;
    this.searchRange = searchRange;
    this.canPlaceOnFloor = canPlaceOnFloor;
    this.canPlaceOnCeiling = canPlaceOnCeiling;
    this.canPlaceOnWall = canPlaceOnWall;
    this.chanceOfSpreading = chanceOfSpreading;
    this.canBePlacedOn = canBePlacedOn;
    this.validDirections = new ObjectArrayList(6);
    if (canPlaceOnCeiling)
      this.validDirections.add(Direction.UP); 
    if (canPlaceOnFloor)
      this.validDirections.add(Direction.DOWN); 
    if (canPlaceOnWall) {
      Objects.requireNonNull(this.validDirections);
      Direction.Plane.HORIZONTAL.forEach(this.validDirections::add);
    } 
  }
  
  public List<Direction> getShuffledDirectionsExcept(RandomSource random, Direction excludeDirection) {
    return Util.toShuffledList(this.validDirections.stream().filter(direction -> (direction != excludeDirection)), random);
  }
  
  public List<Direction> getShuffledDirections(RandomSource random) {
    return Util.shuffledCopy(this.validDirections, random);
  }
}
