package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

public class FireflyBushBlock extends VegetationBlock implements BonemealableBlock {
  private static final double FIREFLY_CHANCE_PER_TICK = 0.7D;
  
  private static final double FIREFLY_HORIZONTAL_RANGE = 10.0D;
  
  private static final double FIREFLY_VERTICAL_RANGE = 5.0D;
  
  private static final int FIREFLY_SPAWN_MAX_BRIGHTNESS_LEVEL = 13;
  
  private static final int FIREFLY_AMBIENT_SOUND_CHANCE_ONE_IN = 30;
  
  public FireflyBushBlock(BlockBehaviour.Properties properties) {
    super(properties);
  }
  
  public static final MapCodec<FireflyBushBlock> CODEC = simpleCodec(FireflyBushBlock::new);
  
  protected MapCodec<? extends FireflyBushBlock> codec() {
    return CODEC;
  }
  
  public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
    if (random.nextInt(30) == 0 && level.environmentAttributes().getValue(EnvironmentAttributes.FIREFLY_BUSH_SOUNDS, pos) && level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos) <= pos.getY())
      level.playLocalSound(pos, SoundEvents.FIREFLY_BUSH_IDLE, SoundSource.AMBIENT, 1.0F, 1.0F, false); 
    if (level.getMaxLocalRawBrightness(pos) <= 13 && random.nextDouble() <= 0.7D) {
      double fireflyX = (double)pos.getX() + random.nextDouble() * 10.0D - 5.0D;
      double fireflyY = (double)pos.getY() + random.nextDouble() * 5.0D;
      double fireflyZ = (double)pos.getZ() + random.nextDouble() * 10.0D - 5.0D;
      level.addParticle(ParticleTypes.FIREFLY, fireflyX, fireflyY, fireflyZ, 0.0D, 0.0D, 0.0D);
    } 
  }
  
  public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
    return BonemealableBlock.hasSpreadableNeighbourPos(level, pos, state);
  }
  
  public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
    return true;
  }
  
  public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
    BonemealableBlock.findSpreadableNeighbourPos(level, pos, state).ifPresent(blockPos -> level.setBlockAndUpdate(blockPos, defaultBlockState()));
  }
}
