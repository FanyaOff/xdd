package net.minecraft.util;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class ParticleUtils {
  public static void spawnParticlesOnBlockFaces(Level level, BlockPos pos, ParticleOptions particle, IntProvider particlesPerFaceRange) {
    RandomSource random = level.getRandom();
    for (Direction direction : Direction.values())
      spawnParticlesOnBlockFace(level, pos, particle, particlesPerFaceRange, direction, () -> getRandomSpeedRanges(random), 0.55D); 
  }
  
  public static void spawnParticlesOnBlockFace(Level level, BlockPos pos, ParticleOptions particle, IntProvider particlesPerFaceRange, Direction face, Supplier<Vec3> speedSupplier, double stepFactor) {
    int particleCount = particlesPerFaceRange.sample(level.getRandom());
    for (int i = 0; i < particleCount; i++)
      spawnParticleOnFace(level, pos, face, particle, speedSupplier.get(), stepFactor); 
  }
  
  private static Vec3 getRandomSpeedRanges(RandomSource random) {
    return new Vec3(Mth.nextDouble(random, -0.5D, 0.5D), Mth.nextDouble(random, -0.5D, 0.5D), Mth.nextDouble(random, -0.5D, 0.5D));
  }
  
  public static void spawnParticlesAlongAxis(Direction.Axis attachedAxis, Level level, BlockPos pos, double radius, ParticleOptions particle, UniformInt sparkCount) {
    Vec3 centerOfBlock = Vec3.atCenterOf(pos);
    boolean stepX = (attachedAxis == Direction.Axis.X);
    boolean stepY = (attachedAxis == Direction.Axis.Y);
    boolean stepZ = (attachedAxis == Direction.Axis.Z);
    RandomSource random = level.getRandom();
    int particleCount = sparkCount.sample(random);
    for (int i = 0; i < particleCount; i++) {
      double x = centerOfBlock.x + Mth.nextDouble(random, -1.0D, 1.0D) * (stepX ? 0.5D : radius);
      double y = centerOfBlock.y + Mth.nextDouble(random, -1.0D, 1.0D) * (stepY ? 0.5D : radius);
      double z = centerOfBlock.z + Mth.nextDouble(random, -1.0D, 1.0D) * (stepZ ? 0.5D : radius);
      double xBaseSpeed = stepX ? Mth.nextDouble(random, -1.0D, 1.0D) : 0.0D;
      double yBaseSpeed = stepY ? Mth.nextDouble(random, -1.0D, 1.0D) : 0.0D;
      double zBaseSpeed = stepZ ? Mth.nextDouble(random, -1.0D, 1.0D) : 0.0D;
      level.addParticle(particle, x, y, z, xBaseSpeed, yBaseSpeed, zBaseSpeed);
    } 
  }
  
  public static void spawnParticleOnFace(Level level, BlockPos pos, Direction face, ParticleOptions particle, Vec3 speed, double stepFactor) {
    Vec3 centerOfBlock = Vec3.atCenterOf(pos);
    int stepX = face.getStepX();
    int stepY = face.getStepY();
    int stepZ = face.getStepZ();
    RandomSource random = level.getRandom();
    double x = centerOfBlock.x + ((stepX == 0) ? Mth.nextDouble(random, -0.5D, 0.5D) : ((double)stepX * stepFactor));
    double y = centerOfBlock.y + ((stepY == 0) ? Mth.nextDouble(random, -0.5D, 0.5D) : ((double)stepY * stepFactor));
    double z = centerOfBlock.z + ((stepZ == 0) ? Mth.nextDouble(random, -0.5D, 0.5D) : ((double)stepZ * stepFactor));
    double xBaseSpeed = (stepX == 0) ? speed.x() : 0.0D;
    double yBaseSpeed = (stepY == 0) ? speed.y() : 0.0D;
    double zBaseSpeed = (stepZ == 0) ? speed.z() : 0.0D;
    level.addParticle(particle, x, y, z, xBaseSpeed, yBaseSpeed, zBaseSpeed);
  }
  
  public static void spawnParticleBelow(Level level, BlockPos pos, RandomSource random, ParticleOptions particle) {
    double x = (double)pos.getX() + random.nextDouble();
    double y = (double)pos.getY() - 0.05D;
    double z = (double)pos.getZ() + random.nextDouble();
    level.addParticle(particle, x, y, z, 0.0D, 0.0D, 0.0D);
  }
  
  public static void spawnParticleInBlock(LevelAccessor level, BlockPos pos, int count, ParticleOptions particle) {
    double spreadWidth = 0.5D;
    BlockState blockState = level.getBlockState(pos);
    double spreadHeight = blockState.isAir() ? 1.0D : blockState.getShape(level, pos).max(Direction.Axis.Y);
    spawnParticles(level, pos, count, 0.5D, spreadHeight, true, particle);
  }
  
  public static void spawnParticles(LevelAccessor level, BlockPos pos, int count, double spreadWidth, double spreadHeight, boolean allowFloatingParticles, ParticleOptions particle) {
    RandomSource random = level.getRandom();
    for (int i = 0; i < count; i++) {
      double xVelocity = random.nextGaussian() * 0.02D;
      double yVelocity = random.nextGaussian() * 0.02D;
      double zVelocity = random.nextGaussian() * 0.02D;
      double spreadStartOffset = 0.5D - spreadWidth;
      double x = (double)pos.getX() + spreadStartOffset + random.nextDouble() * spreadWidth * 2.0D;
      double y = (double)pos.getY() + random.nextDouble() * spreadHeight;
      double z = (double)pos.getZ() + spreadStartOffset + random.nextDouble() * spreadWidth * 2.0D;
      if (allowFloatingParticles || !level.getBlockState(BlockPos.containing(x, y, z).below()).isAir())
        level.addParticle(particle, x, y, z, xVelocity, yVelocity, zVelocity); 
    } 
  }
  
  public static void spawnSmashAttackParticles(LevelAccessor level, BlockPos pos, int count) {
    Vec3 center = Vec3.atCenterOf(pos).add(0.0D, 0.5D, 0.0D);
    BlockParticleOption particle = new BlockParticleOption(ParticleTypes.DUST_PILLAR, level.getBlockState(pos));
    for (int j = 0; (float)j < (float)count / 3.0F; j++) {
      double x = center.x + level.getRandom().nextGaussian() / 2.0D;
      double y = center.y;
      double z = center.z + level.getRandom().nextGaussian() / 2.0D;
      double xd = level.getRandom().nextGaussian() * 0.20000000298023224D;
      double yd = level.getRandom().nextGaussian() * 0.20000000298023224D;
      double zd = level.getRandom().nextGaussian() * 0.20000000298023224D;
      level.addParticle(particle, x, y, z, xd, yd, zd);
    } 
    for (int i = 0; (float)i < (float)count / 1.5F; i++) {
      double x = center.x + 3.5D * Math.cos((double)i) + level.getRandom().nextGaussian() / 2.0D;
      double y = center.y;
      double z = center.z + 3.5D * Math.sin((double)i) + level.getRandom().nextGaussian() / 2.0D;
      double xd = level.getRandom().nextGaussian() * 0.05000000074505806D;
      double yd = level.getRandom().nextGaussian() * 0.05000000074505806D;
      double zd = level.getRandom().nextGaussian() * 0.05000000074505806D;
      level.addParticle(particle, x, y, z, xd, yd, zd);
    } 
  }
}
