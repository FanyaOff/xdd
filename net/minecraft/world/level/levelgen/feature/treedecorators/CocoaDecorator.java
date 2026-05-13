package net.minecraft.world.level.levelgen.feature.treedecorators;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;

public class CocoaDecorator extends TreeDecorator {
  public static final MapCodec<CocoaDecorator> CODEC = Codec.floatRange(0.0F, 1.0F).fieldOf("probability").xmap(CocoaDecorator::new, d -> d.probability);
  
  private final float probability;
  
  public CocoaDecorator(float probability) {
    this.probability = probability;
  }
  
  protected TreeDecoratorType<?> type() {
    return TreeDecoratorType.COCOA;
  }
  
  public void place(TreeDecorator.Context context) {
    RandomSource random = context.random();
    if (random.nextFloat() >= this.probability)
      return; 
    ObjectArrayList<BlockPos> objectArrayList = context.logs();
    if (objectArrayList.isEmpty())
      return; 
    int treeY = objectArrayList.getFirst().getY();
    objectArrayList.stream()
      .filter(pos -> (pos.getY() - treeY <= 2))
      .forEach(pos -> {
          for (Direction direction : (Iterable<Direction>)Direction.Plane.HORIZONTAL) {
            if (random.nextFloat() <= 0.25F) {
              Direction opposite = direction.getOpposite();
              BlockPos cocoaPos = pos.offset(opposite.getStepX(), 0, opposite.getStepZ());
              if (context.isAir(cocoaPos))
                context.setBlock(cocoaPos, Blocks.COCOA.defaultBlockState().setValue(CocoaBlock.AGE, Integer.valueOf(random.nextInt(3))).setValue(CocoaBlock.FACING, direction)); 
            } 
          } 
        });
  }
}
