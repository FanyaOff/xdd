package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

public class WitherWallSkullBlock extends WallSkullBlock {
  public static final MapCodec<WitherWallSkullBlock> CODEC = simpleCodec(WitherWallSkullBlock::new);
  
  public MapCodec<WitherWallSkullBlock> codec() {
    return CODEC;
  }
  
  protected WitherWallSkullBlock(BlockBehaviour.Properties properties) {
    super(SkullBlock.Types.WITHER_SKELETON, properties);
  }
  
  public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity by, ItemStack itemStack) {
    WitherSkullBlock.checkSpawn(level, pos);
  }
}
