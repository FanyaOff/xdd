package net.minecraft.world.level.levelgen.feature.treedecorators;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function3;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.VegetationFeatures;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HangingMossBlock;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

public class PaleMossDecorator extends TreeDecorator {
  protected TreeDecoratorType<?> type() {
    return TreeDecoratorType.PALE_MOSS;
  }
  
  public static final MapCodec<PaleMossDecorator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        (App)Codec.floatRange(0.0F, 1.0F).fieldOf("leaves_probability").forGetter(p -> p.leavesProbability), 
        (App)Codec.floatRange(0.0F, 1.0F).fieldOf("trunk_probability").forGetter(p -> p.trunkProbability), 
        (App)Codec.floatRange(0.0F, 1.0F).fieldOf("ground_probability").forGetter(p -> p.groundProbability))
      .apply((Applicative)i, PaleMossDecorator::new));
  
  private final float leavesProbability;
  
  private final float trunkProbability;
  
  private final float groundProbability;
  
  public PaleMossDecorator(float leavesProbability, float trunkProbability, float groundProbability) {
    this.leavesProbability = leavesProbability;
    this.trunkProbability = trunkProbability;
    this.groundProbability = groundProbability;
  }
  
  public void place(TreeDecorator.Context context) {
    RandomSource random = context.random();
    WorldGenLevel level = context.level();
    List<BlockPos> logs = Util.shuffledCopy(context.logs(), random);
    if (logs.isEmpty())
      return; 
    BlockPos origin = (BlockPos)Collections.min((Collection)logs, Comparator.comparingInt(Vec3i::getY));
    if (random.nextFloat() < this.groundProbability)
      level.registryAccess()
        .<ConfiguredFeature<?, ?>>lookup(Registries.CONFIGURED_FEATURE)
        .flatMap(registry -> registry.get(VegetationFeatures.PALE_MOSS_PATCH))
        .ifPresent(mossPatch -> mossPatch.value().place(level, level.getLevel().getChunkSource().getGenerator(), random, origin.above())); 
    context.logs().forEach(pos -> {
          if (random.nextFloat() < this.trunkProbability) {
            BlockPos down = pos.below();
            if (context.isAir(down))
              addMossHanger(down, context); 
          } 
        });
    context.leaves().forEach(pos -> {
          if (random.nextFloat() < this.leavesProbability) {
            BlockPos down = pos.below();
            if (context.isAir(down))
              addMossHanger(down, context); 
          } 
        });
  }
  
  private static void addMossHanger(BlockPos pos, TreeDecorator.Context context) {
    while (context.isAir(pos.below()) && 
      (double)context.random().nextFloat() >= 0.5D) {
      context.setBlock(pos, Blocks.PALE_HANGING_MOSS.defaultBlockState().setValue(HangingMossBlock.TIP, Boolean.valueOf(false)));
      pos = pos.below();
    } 
    context.setBlock(pos, Blocks.PALE_HANGING_MOSS.defaultBlockState().setValue(HangingMossBlock.TIP, Boolean.valueOf(true)));
  }
}
