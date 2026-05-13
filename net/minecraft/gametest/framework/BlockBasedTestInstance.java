package net.minecraft.gametest.framework;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TestBlock;
import net.minecraft.world.level.block.entity.TestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.TestBlockMode;

public class BlockBasedTestInstance extends GameTestInstance {
  public static final MapCodec<BlockBasedTestInstance> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        TestData.CODEC.forGetter(GameTestInstance::info))
      .apply((Applicative)i, BlockBasedTestInstance::new));
  
  public BlockBasedTestInstance(TestData<Holder<TestEnvironmentDefinition<?>>> testData) {
    super(testData);
  }
  
  public void run(GameTestHelper helper) {
    BlockPos startPos = findStartBlock(helper);
    TestBlockEntity blockEntity = helper.<TestBlockEntity>getBlockEntity(startPos, TestBlockEntity.class);
    blockEntity.trigger();
    helper.onEachTick(() -> {
          List<BlockPos> acceptBlocks = findTestBlocks(helper, TestBlockMode.ACCEPT);
          if (acceptBlocks.isEmpty())
            helper.fail(Component.translatable("test_block.error.missing", new Object[] { TestBlockMode.ACCEPT.getDisplayName() })); 
          boolean acceptTriggered = acceptBlocks.stream()
            .map(pos -> helper.<TestBlockEntity>getBlockEntity(pos, TestBlockEntity.class))
            .anyMatch(TestBlockEntity::hasTriggered);
          if (acceptTriggered) {
            helper.succeed();
          } else {
            forAllTriggeredTestBlocks(helper, TestBlockMode.FAIL, failEntity -> helper.fail(Component.literal(failEntity.getMessage())));
            forAllTriggeredTestBlocks(helper, TestBlockMode.LOG, TestBlockEntity::trigger);
          } 
        });
  }
  
  private void forAllTriggeredTestBlocks(GameTestHelper helper, TestBlockMode mode, Consumer<TestBlockEntity> action) {
    List<BlockPos> failBlocks = findTestBlocks(helper, mode);
    for (BlockPos failBlock : failBlocks) {
      TestBlockEntity blockEntity = helper.<TestBlockEntity>getBlockEntity(failBlock, TestBlockEntity.class);
      if (blockEntity.hasTriggered()) {
        action.accept(blockEntity);
        blockEntity.reset();
      } 
    } 
  }
  
  private BlockPos findStartBlock(GameTestHelper helper) {
    List<BlockPos> testBlocks = findTestBlocks(helper, TestBlockMode.START);
    if (testBlocks.isEmpty())
      helper.fail(Component.translatable("test_block.error.missing", new Object[] { TestBlockMode.START.getDisplayName() })); 
    if (testBlocks.size() != 1)
      helper.fail(Component.translatable("test_block.error.too_many", new Object[] { TestBlockMode.START.getDisplayName() })); 
    return testBlocks.getFirst();
  }
  
  private List<BlockPos> findTestBlocks(GameTestHelper helper, TestBlockMode mode) {
    List<BlockPos> blocks = new ArrayList<>();
    helper.forEveryBlockInStructure(pos -> {
          BlockState state = helper.getBlockState(pos);
          if (state.is(Blocks.TEST_BLOCK) && state.getValue(TestBlock.MODE) == mode)
            blocks.add(pos.immutable()); 
        });
    return blocks;
  }
  
  public MapCodec<BlockBasedTestInstance> codec() {
    return CODEC;
  }
  
  protected MutableComponent typeDescription() {
    return Component.translatable("test_instance.type.block_based");
  }
}
