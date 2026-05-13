package net.minecraft.world.level.levelgen.feature.stateproviders;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function3;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Collection;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;

public class RandomizedIntStateProvider extends BlockStateProvider {
  public static final MapCodec<RandomizedIntStateProvider> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        BlockStateProvider.CODEC.fieldOf("source").forGetter(c -> c.source), (App)
        Codec.STRING.fieldOf("property").forGetter(c -> c.propertyName), (App)
        IntProviders.CODEC.fieldOf("values").forGetter(c -> c.values))
      .apply((Applicative)i, RandomizedIntStateProvider::new));
  
  private final BlockStateProvider source;
  
  private final String propertyName;
  
  private IntegerProperty property;
  
  private final IntProvider values;
  
  public RandomizedIntStateProvider(BlockStateProvider source, IntegerProperty property, IntProvider values) {
    this.source = source;
    this.property = property;
    this.propertyName = property.getName();
    this.values = values;
    Collection<Integer> possibleValues = property.getPossibleValues();
    for (int i = values.minInclusive(); i <= values.maxInclusive(); i++) {
      if (!possibleValues.contains(Integer.valueOf(i)))
        throw new IllegalArgumentException("Property value out of range: " + property.getName() + ": " + i); 
    } 
  }
  
  public RandomizedIntStateProvider(BlockStateProvider source, String propertyName, IntProvider values) {
    this.source = source;
    this.propertyName = propertyName;
    this.values = values;
  }
  
  protected BlockStateProviderType<?> type() {
    return BlockStateProviderType.RANDOMIZED_INT_STATE_PROVIDER;
  }
  
  public BlockState getState(WorldGenLevel level, RandomSource random, BlockPos pos) {
    BlockState unmodifiedState = this.source.getState(level, random, pos);
    if (this.property == null || !unmodifiedState.hasProperty(this.property)) {
      IntegerProperty property = findProperty(unmodifiedState, this.propertyName);
      if (property == null)
        return unmodifiedState; 
      this.property = property;
    } 
    return unmodifiedState.setValue(this.property, Integer.valueOf(this.values.sample(random)));
  }
  
  private static IntegerProperty findProperty(BlockState source, String propertyName) {
    Collection<Property<?>> properties = source.getProperties();
    Optional<IntegerProperty> found = properties.stream()
      .filter(p -> p.getName().equals(propertyName))
      .filter(p -> p instanceof IntegerProperty)
      .map(p -> p).findAny();
    return found.orElse(null);
  }
}
