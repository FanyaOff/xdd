package net.minecraft.world.level.levelgen.blockpredicates;

import com.mojang.datafixers.Products;
import com.mojang.datafixers.kinds.App;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;

public abstract class StateTestingPredicate implements BlockPredicate {
  protected final Vec3i offset;
  
  protected static <P extends StateTestingPredicate> Products.P1<RecordCodecBuilder.Mu<P>, Vec3i> stateTestingCodec(RecordCodecBuilder.Instance<P> instance) {
    return instance.group(
        (App)Vec3i.offsetCodec(16).optionalFieldOf("offset", Vec3i.ZERO).forGetter(c -> c.offset));
  }
  
  protected StateTestingPredicate(Vec3i offset) {
    this.offset = offset;
  }
  
  public final boolean test(WorldGenLevel level, BlockPos origin) {
    return test(level.getBlockState(origin.offset(this.offset)));
  }
  
  protected abstract boolean test(BlockState paramBlockState);
}
