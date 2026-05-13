package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.SmokerBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

public class SmokerBlock extends AbstractFurnaceBlock {
  public static final MapCodec<SmokerBlock> CODEC = simpleCodec(SmokerBlock::new);
  
  public MapCodec<SmokerBlock> codec() {
    return CODEC;
  }
  
  protected SmokerBlock(BlockBehaviour.Properties properties) {
    super(properties);
  }
  
  public BlockEntity newBlockEntity(BlockPos worldPosition, BlockState blockState) {
    return new SmokerBlockEntity(worldPosition, blockState);
  }
  
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState blockState, BlockEntityType<T> type) {
    return createFurnaceTicker(level, type, BlockEntityTypes.SMOKER);
  }
  
  protected void openContainer(Level level, BlockPos pos, Player player) {
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof SmokerBlockEntity) {
      player.openMenu((MenuProvider)blockEntity);
      player.awardStat(Stats.INTERACT_WITH_SMOKER);
    } 
  }
  
  public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
    if (!((Boolean)state.getValue(LIT)))
      return; 
    double x = (double)pos.getX() + 0.5D;
    double y = (double)pos.getY();
    double z = (double)pos.getZ() + 0.5D;
    if (random.nextDouble() < 0.1D)
      level.playLocalSound(x, y, z, SoundEvents.SMOKER_SMOKE, SoundSource.BLOCKS, 1.0F, 1.0F, false); 
    level.addParticle(ParticleTypes.SMOKE, x, y + 1.1D, z, 0.0D, 0.0D, 0.0D);
  }
}
