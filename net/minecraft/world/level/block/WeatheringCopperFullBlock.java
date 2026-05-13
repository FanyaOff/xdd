package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

public class WeatheringCopperFullBlock extends Block implements WeatheringCopper {
  public static final MapCodec<WeatheringCopperFullBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        WeatheringCopper.WeatherState.CODEC.fieldOf("weathering_state").forGetter(ChangeOverTimeBlock::getAge), 
        (App)propertiesCodec())
      .apply((Applicative)i, WeatheringCopperFullBlock::new));
  
  private final WeatheringCopper.WeatherState weatherState;
  
  public MapCodec<WeatheringCopperFullBlock> codec() {
    return CODEC;
  }
  
  public WeatheringCopperFullBlock(WeatheringCopper.WeatherState weatherState, BlockBehaviour.Properties properties) {
    super(properties);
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
