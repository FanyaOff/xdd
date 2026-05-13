package net.minecraft.world.level.levelgen.feature.treedecorators;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function3;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

public class AttachedToLogsDecorator extends TreeDecorator {
  public static final MapCodec<AttachedToLogsDecorator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        (App)Codec.floatRange(0.0F, 1.0F).fieldOf("probability").forGetter(p -> p.probability), (App)
        BlockStateProvider.CODEC.fieldOf("block_provider").forGetter(p -> p.blockProvider), 
        (App)ExtraCodecs.nonEmptyList(Direction.CODEC.listOf()).fieldOf("directions").forGetter(p -> p.directions))
      .apply((Applicative)i, AttachedToLogsDecorator::new));
  
  private final float probability;
  
  private final BlockStateProvider blockProvider;
  
  private final List<Direction> directions;
  
  public AttachedToLogsDecorator(float probability, BlockStateProvider blockProvider, List<Direction> directions) {
    this.probability = probability;
    this.blockProvider = blockProvider;
    this.directions = directions;
  }
  
  public void place(TreeDecorator.Context context) {
    RandomSource random = context.random();
    for (BlockPos logsPos : Util.<BlockPos>shuffledCopy(context.logs(), random)) {
      Direction direction = Util.<Direction>getRandom(this.directions, random);
      BlockPos placementPos = logsPos.relative(direction);
      if (random.nextFloat() <= this.probability && context.isAir(placementPos))
        context.setBlock(placementPos, this.blockProvider.getState(context.level(), random, placementPos)); 
    } 
  }
  
  protected TreeDecoratorType<?> type() {
    return TreeDecoratorType.ATTACHED_TO_LOGS;
  }
}
