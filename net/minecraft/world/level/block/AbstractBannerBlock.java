package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

public abstract class AbstractBannerBlock extends BaseEntityBlock {
  private final DyeColor color;
  
  protected AbstractBannerBlock(DyeColor color, BlockBehaviour.Properties properties) {
    super(properties);
    this.color = color;
  }
  
  protected abstract MapCodec<? extends AbstractBannerBlock> codec();
  
  public boolean isPossibleToRespawnInThis(BlockState state) {
    return true;
  }
  
  public BlockEntity newBlockEntity(BlockPos worldPosition, BlockState blockState) {
    return new BannerBlockEntity(worldPosition, blockState, this.color);
  }
  
  protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof BannerBlockEntity) {
      BannerBlockEntity banner = (BannerBlockEntity)blockEntity;
      return banner.getItem();
    } 
    return super.getCloneItemStack(level, pos, state, includeData);
  }
  
  public DyeColor getColor() {
    return this.color;
  }
}
