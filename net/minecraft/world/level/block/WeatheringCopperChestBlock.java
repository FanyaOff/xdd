package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function4;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;

public class WeatheringCopperChestBlock extends CopperChestBlock implements WeatheringCopper {
  public static final MapCodec<WeatheringCopperChestBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        WeatheringCopper.WeatherState.CODEC.fieldOf("weathering_state").forGetter(CopperChestBlock::getState), (App)
        BuiltInRegistries.SOUND_EVENT.byNameCodec().fieldOf("open_sound").forGetter(ChestBlock::getOpenChestSound), (App)
        BuiltInRegistries.SOUND_EVENT.byNameCodec().fieldOf("close_sound").forGetter(ChestBlock::getCloseChestSound), 
        (App)propertiesCodec())
      .apply((Applicative)i, WeatheringCopperChestBlock::new));
  
  public MapCodec<WeatheringCopperChestBlock> codec() {
    return CODEC;
  }
  
  public WeatheringCopperChestBlock(WeatheringCopper.WeatherState weatherState, SoundEvent openSound, SoundEvent closeSound, BlockBehaviour.Properties properties) {
    super(weatherState, openSound, closeSound, properties);
  }
  
  protected boolean isRandomlyTicking(BlockState state) {
    return WeatheringCopper.getNext(state.getBlock()).isPresent();
  }
  
  protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    if (!((ChestType)state.getValue(ChestBlock.TYPE)).equals(ChestType.RIGHT)) {
      BlockEntity blockEntity = level.getBlockEntity(pos);
      if (blockEntity instanceof ChestBlockEntity) {
        ChestBlockEntity chestBlockEntity = (ChestBlockEntity)blockEntity;
        if (chestBlockEntity.getEntitiesWithContainerOpen().isEmpty())
          changeOverTime(state, level, pos, random); 
      } 
    } 
  }
  
  public WeatheringCopper.WeatherState getAge() {
    return getState();
  }
  
  public boolean isWaxed() {
    return false;
  }
}
