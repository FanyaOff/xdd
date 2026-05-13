package net.minecraft.world.level.levelgen.feature;

import com.mojang.serialization.Codec;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SculkShriekerBlock;
import net.minecraft.world.level.block.SculkSpreader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.SculkPatchConfiguration;

public class SculkPatchFeature extends Feature<SculkPatchConfiguration> {
  public SculkPatchFeature(Codec<SculkPatchConfiguration> codec) {
    super(codec);
  }
  
  public boolean place(FeaturePlaceContext<SculkPatchConfiguration> context) {
    WorldGenLevel level = context.level();
    BlockPos origin = context.origin();
    if (!canSpreadFrom(level, origin))
      return false; 
    SculkPatchConfiguration config = context.config();
    RandomSource random = context.random();
    SculkSpreader spreader = SculkSpreader.createWorldGenSpreader();
    int totalRounds = config.spreadRounds() + config.growthRounds();
    for (int round = 0; round < totalRounds; round++) {
      for (int j = 0; j < config.chargeCount(); j++)
        spreader.addCursors(origin, config.amountPerCharge()); 
      boolean spreadVeins = (round < config.spreadRounds());
      for (int k = 0; k < config.spreadAttempts(); k++)
        spreader.updateCursors(level, origin, random, spreadVeins); 
      spreader.clear();
    } 
    BlockPos below = origin.below();
    if (random.nextFloat() <= config.catalystChance() && level.getBlockState(below).isCollisionShapeFullBlock(level, below))
      level.setBlock(origin, Blocks.SCULK_CATALYST.defaultBlockState(), 3); 
    int extraGrowths = config.extraRareGrowths().sample(random);
    for (int i = 0; i < extraGrowths; i++) {
      BlockPos candidate = origin.offset(random.nextInt(5) - 2, 0, random.nextInt(5) - 2);
      if (level.getBlockState(candidate).isAir() && level.getBlockState(candidate.below()).isFaceSturdy(level, candidate.below(), Direction.UP))
        level.setBlock(candidate, Blocks.SCULK_SHRIEKER.defaultBlockState().setValue(SculkShriekerBlock.CAN_SUMMON, Boolean.valueOf(true)), 3); 
    } 
    return true;
  }
  
  private boolean canSpreadFrom(LevelAccessor level, BlockPos origin) {
    BlockState start = level.getBlockState(origin);
    if (start.getBlock() instanceof net.minecraft.world.level.block.SculkBehaviour)
      return true; 
    if (start.isAir() || (start.is(Blocks.WATER) && start.getFluidState().isSource())) {
      Objects.requireNonNull(origin);
      return Direction.stream().map(origin::relative).anyMatch(pos -> level.getBlockState(pos).isCollisionShapeFullBlock(level, pos));
    } 
    return false;
  }
}
