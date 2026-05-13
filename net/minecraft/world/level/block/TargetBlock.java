package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class TargetBlock extends Block {
  public static final MapCodec<TargetBlock> CODEC = simpleCodec(TargetBlock::new);
  
  public MapCodec<TargetBlock> codec() {
    return CODEC;
  }
  
  private static final IntegerProperty OUTPUT_POWER = BlockStateProperties.POWER;
  
  private static final int ACTIVATION_TICKS_ARROWS = 20;
  
  private static final int ACTIVATION_TICKS_OTHER = 8;
  
  public TargetBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(OUTPUT_POWER, Integer.valueOf(0)));
  }
  
  protected void onProjectileHit(Level level, BlockState state, BlockHitResult hitResult, Projectile projectile) {
    int outputStrength = updateRedstoneOutput(level, state, hitResult, projectile);
    Entity owner = projectile.getOwner();
    if (owner instanceof ServerPlayer) {
      ServerPlayer playerOwner = (ServerPlayer)owner;
      playerOwner.awardStat(Stats.TARGET_HIT);
      CriteriaTriggers.TARGET_BLOCK_HIT.trigger(playerOwner, projectile, hitResult.getLocation(), outputStrength);
    } 
  }
  
  private static int updateRedstoneOutput(LevelAccessor level, BlockState state, BlockHitResult hitResult, Entity entity) {
    int redstoneStrength = getRedstoneStrength(hitResult, hitResult.getLocation());
    int duration = (entity instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow) ? 20 : 8;
    if (!level.getBlockTicks().hasScheduledTick(hitResult.getBlockPos(), state.getBlock()))
      setOutputPower(level, state, redstoneStrength, hitResult.getBlockPos(), duration); 
    return redstoneStrength;
  }
  
  private static int getRedstoneStrength(BlockHitResult hitResult, Vec3 hitLocation) {
    double distance;
    Direction hitDirection = hitResult.getDirection();
    double distX = Math.abs(Mth.frac(hitLocation.x) - 0.5D);
    double distY = Math.abs(Mth.frac(hitLocation.y) - 0.5D);
    double distZ = Math.abs(Mth.frac(hitLocation.z) - 0.5D);
    Direction.Axis axis = hitDirection.getAxis();
    if (axis == Direction.Axis.Y) {
      distance = Math.max(distX, distZ);
    } else if (axis == Direction.Axis.Z) {
      distance = Math.max(distX, distY);
    } else {
      distance = Math.max(distY, distZ);
    } 
    return Math.max(1, Mth.ceil(15.0D * Mth.clamp((0.5D - distance) / 0.5D, 0.0D, 1.0D)));
  }
  
  private static void setOutputPower(LevelAccessor level, BlockState state, int outputStrength, BlockPos pos, int duration) {
    level.setBlock(pos, state.setValue(OUTPUT_POWER, Integer.valueOf(outputStrength)), 3);
    level.scheduleTick(pos, state.getBlock(), duration);
  }
  
  protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    if ((Integer)state.getValue(OUTPUT_POWER) != 0)
      level.setBlock(pos, state.setValue(OUTPUT_POWER, Integer.valueOf(0)), 3); 
  }
  
  protected int ownSignal(BlockState state, BlockGetter level, BlockPos pos) {
    return (Integer)state.getValue(OUTPUT_POWER);
  }
  
  protected boolean isSignalSource(BlockState state) {
    return true;
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(OUTPUT_POWER);
  }
  
  protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
    if (level.isClientSide() || state.is(oldState.getBlock()))
      return; 
    if ((Integer)state.getValue(OUTPUT_POWER) > 0 && !level.getBlockTicks().hasScheduledTick(pos, this))
      level.setBlock(pos, state.setValue(OUTPUT_POWER, Integer.valueOf(0)), 18); 
  }
}
