package net.minecraft.world.level.levelgen.feature.treedecorators;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTypes;

public class BeehiveDecorator extends TreeDecorator {
  public static final MapCodec<BeehiveDecorator> CODEC = Codec.floatRange(0.0F, 1.0F).fieldOf("probability").xmap(BeehiveDecorator::new, d -> d.probability);
  
  private static final Direction WORLDGEN_FACING = Direction.SOUTH;
  
  private static final Direction[] SPAWN_DIRECTIONS = (Direction[])Direction.Plane.HORIZONTAL.stream().filter(dir -> (dir != WORLDGEN_FACING.getOpposite())).toArray(x$0 -> new Direction[x$0]);
  
  private final float probability;
  
  public BeehiveDecorator(float probability) {
    this.probability = probability;
  }
  
  protected TreeDecoratorType<?> type() {
    return TreeDecoratorType.BEEHIVE;
  }
  
  public void place(TreeDecorator.Context context) {
    ObjectArrayList<BlockPos> objectArrayList1 = context.leaves();
    ObjectArrayList<BlockPos> objectArrayList2 = context.logs();
    if (objectArrayList2.isEmpty())
      return; 
    RandomSource random = context.random();
    if (random.nextFloat() >= this.probability)
      return; 
    int hiveY = !objectArrayList1.isEmpty() ? Math.max(objectArrayList1.getFirst().getY() - 1, objectArrayList2.getFirst().getY() + 1) : Math.min(objectArrayList2.getFirst().getY() + 1 + random.nextInt(3), objectArrayList2.getLast().getY());
    List<BlockPos> hivePlacements = (List<BlockPos>)objectArrayList2.stream()
      .filter(pos -> (pos.getY() == hiveY))
      .flatMap(pos -> {
          Objects.requireNonNull(pos);
          return Stream.<Direction>of(SPAWN_DIRECTIONS).map(pos::relative);
        }).collect(Collectors.toList());
    if (hivePlacements.isEmpty())
      return; 
    Util.shuffle(hivePlacements, random);
    Optional<BlockPos> hivePos = hivePlacements.stream()
      .filter(pos -> (context.isAir(pos) && context.isAir(pos.relative(WORLDGEN_FACING))))
      .findFirst();
    if (hivePos.isEmpty())
      return; 
    context.setBlock(hivePos.get(), Blocks.BEE_NEST.defaultBlockState().setValue(BeehiveBlock.FACING, WORLDGEN_FACING));
    context.level().<BeehiveBlockEntity>getBlockEntity(hivePos.get(), BlockEntityTypes.BEEHIVE).ifPresent(beehive -> {
          int numBees = 2 + random.nextInt(2);
          for (int count = 0; count < numBees; count++)
            beehive.storeBee(BeehiveBlockEntity.Occupant.create(random.nextInt(599))); 
        });
  }
}
