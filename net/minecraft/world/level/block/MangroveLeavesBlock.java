package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

public class MangroveLeavesBlock extends TintedParticleLeavesBlock implements BonemealableBlock {
  public static final MapCodec<MangroveLeavesBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        (App)ExtraCodecs.floatRange(0.0F, 1.0F).fieldOf("leaf_particle_chance").forGetter(e -> e.leafParticleChance), 
        (App)propertiesCodec())
      .apply((Applicative)i, MangroveLeavesBlock::new));
  
  public MapCodec<MangroveLeavesBlock> codec() {
    return CODEC;
  }
  
  public MangroveLeavesBlock(float leafParticleChance, BlockBehaviour.Properties properties) {
    super(leafParticleChance, properties);
  }
  
  public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
    return level.getBlockState(pos.below()).isAir();
  }
  
  public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
    return true;
  }
  
  public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
    level.setBlock(pos.below(), MangrovePropaguleBlock.createNewHangingPropagule(), 2);
  }
  
  public BlockPos getParticlePos(BlockPos blockPos) {
    return blockPos.below();
  }
}
