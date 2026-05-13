package net.minecraft.world.entity.ai.behavior;

import com.mojang.datafixers.kinds.App;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.behavior.declarative.BehaviorBuilder;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryAccessor;
import net.minecraft.world.entity.ai.behavior.declarative.Trigger;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.apache.commons.lang3.mutable.MutableLong;

public class TryFindWater {
  public static BehaviorControl<PathfinderMob> create(int range, float speedModifier) {
    MutableLong nextOkStartTime = new MutableLong(0L);
    return BehaviorBuilder.create((Function<BehaviorBuilder.Instance<PathfinderMob>, ? extends App<BehaviorBuilder.Mu<PathfinderMob>, Trigger<PathfinderMob>>>)(i -> i.group(
          i.absent(MemoryModuleType.ATTACK_TARGET), 
          i.absent(MemoryModuleType.WALK_TARGET), 
          i.registered(MemoryModuleType.LOOK_TARGET))
        .apply(i, (attackTarget, walkTarget, lookTarget) -> (level, body, timestamp) -> {
            if (level.getFluidState(body.blockPosition()).is(FluidTags.WATER))
              return false; 
            if (timestamp < nextOkStartTime.longValue()) {
              nextOkStartTime.setValue(timestamp + 20L + 2L);
              return true;
            } 
            BlockPos bestPos = null;
            BlockPos bestAlternatePos = null;
            BlockPos bodyBlockPos = body.blockPosition();
            Iterable<BlockPos> between = BlockPos.withinManhattan(bodyBlockPos, range, range, range);
            for (BlockPos pos : between) {
              if (pos.getX() == bodyBlockPos.getX() && pos.getZ() == bodyBlockPos.getZ())
                continue; 
              BlockState aboveState = body.level().getBlockState(pos.above());
              BlockState state = body.level().getBlockState(pos);
              if (state.is(Blocks.WATER)) {
                if (aboveState.isAir()) {
                  bestPos = pos.immutable();
                  break;
                } 
                if (bestAlternatePos == null && !pos.closerToCenterThan(body.position(), 1.5D))
                  bestAlternatePos = pos.immutable(); 
              } 
            } 
            if (bestPos == null)
              bestPos = bestAlternatePos; 
            if (bestPos != null) {
              lookTarget.set(new BlockPosTracker(bestPos));
              walkTarget.set(new WalkTarget(new BlockPosTracker(bestPos), speedModifier, 0));
            } 
            nextOkStartTime.setValue(timestamp + 40L);
            return true;
          })));
  }
}
