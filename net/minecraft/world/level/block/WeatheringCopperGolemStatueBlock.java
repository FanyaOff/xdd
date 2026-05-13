package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.CopperGolemStatueBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class WeatheringCopperGolemStatueBlock extends CopperGolemStatueBlock implements WeatheringCopper {
  public static final MapCodec<WeatheringCopperGolemStatueBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        WeatheringCopper.WeatherState.CODEC.fieldOf("weathering_state").forGetter(ChangeOverTimeBlock::getAge), 
        (App)propertiesCodec())
      .apply((Applicative)i, WeatheringCopperGolemStatueBlock::new));
  
  public MapCodec<WeatheringCopperGolemStatueBlock> codec() {
    return CODEC;
  }
  
  public WeatheringCopperGolemStatueBlock(WeatheringCopper.WeatherState weatherState, BlockBehaviour.Properties properties) {
    super(weatherState, properties);
  }
  
  protected boolean isRandomlyTicking(BlockState state) {
    return WeatheringCopper.getNext(state.getBlock()).isPresent();
  }
  
  protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    changeOverTime(state, level, pos, random);
  }
  
  public WeatheringCopper.WeatherState getAge() {
    return getWeatheringState();
  }
  
  protected InteractionResult useItemOn(ItemStack itemStack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof CopperGolemStatueBlockEntity) {
      CopperGolemStatueBlockEntity copperGolemStatueBlockEntity = (CopperGolemStatueBlockEntity)blockEntity;
      if (itemStack.is(ItemTags.AXES)) {
        if (getAge().equals(WeatheringCopper.WeatherState.UNAFFECTED)) {
          CopperGolem copperGolem = copperGolemStatueBlockEntity.removeStatue(state);
          itemStack.hurtAndBreak(1, player, hand.asEquipmentSlot());
          if (copperGolem != null) {
            level.addFreshEntity(copperGolem);
            level.removeBlock(pos, false);
            return InteractionResult.SUCCESS;
          } 
        } 
      } else {
        if (itemStack.is(Items.HONEYCOMB))
          return InteractionResult.PASS; 
        updatePose(level, state, pos, player);
        return InteractionResult.SUCCESS;
      } 
    } 
    return InteractionResult.PASS;
  }
}
