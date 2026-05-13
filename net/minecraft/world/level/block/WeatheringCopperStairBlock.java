package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function3;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

public class WeatheringCopperStairBlock extends StairBlock implements WeatheringCopper {
  public static final MapCodec<WeatheringCopperStairBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        WeatheringCopper.WeatherState.CODEC.fieldOf("weathering_state").forGetter(ChangeOverTimeBlock::getAge), (App)
        BlockState.CODEC.fieldOf("base_state").forGetter(b -> b.baseState), 
        (App)propertiesCodec())
      .apply((Applicative)i, WeatheringCopperStairBlock::new));
  
  private final WeatheringCopper.WeatherState weatherState;
  
  public MapCodec<WeatheringCopperStairBlock> codec() {
    return CODEC;
  }
  
  public WeatheringCopperStairBlock(WeatheringCopper.WeatherState weatherState, BlockState baseState, BlockBehaviour.Properties properties) {
    super(baseState, properties);
    this.weatherState = weatherState;
  }
  
  protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    changeOverTime(state, level, pos, random);
  }
  
  protected boolean isRandomlyTicking(BlockState state) {
    return WeatheringCopper.getNext(state.getBlock()).isPresent();
  }
  
  public WeatheringCopper.WeatherState getAge() {
    return this.weatherState;
  }
}
