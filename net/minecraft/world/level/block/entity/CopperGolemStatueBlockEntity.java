package net.minecraft.world.level.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.CopperGolemStatueBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class CopperGolemStatueBlockEntity extends BlockEntity {
  public CopperGolemStatueBlockEntity(BlockPos worldPosition, BlockState blockState) {
    super(BlockEntityTypes.COPPER_GOLEM_STATUE, worldPosition, blockState);
  }
  
  public void createStatue(CopperGolem copperGolem) {
    setComponents(DataComponentMap.builder()
        .addAll(components())
        .<Component>set(DataComponents.CUSTOM_NAME, copperGolem.getCustomName())
        .build());
    setChanged();
  }
  
  public CopperGolem removeStatue(BlockState state) {
    CopperGolem copperGolem = EntityTypes.COPPER_GOLEM.create(this.level, EntitySpawnReason.TRIGGERED);
    if (copperGolem != null) {
      copperGolem.setCustomName(components().<Component>get(DataComponents.CUSTOM_NAME));
      return initCopperGolem(state, copperGolem);
    } 
    return null;
  }
  
  private CopperGolem initCopperGolem(BlockState state, CopperGolem copperGolem) {
    BlockPos blockPos = getBlockPos();
    copperGolem.snapTo((Vec3.atCenterOf(blockPos)).x, (double)blockPos.getY(), (Vec3.atCenterOf(blockPos)).z, ((Direction)state.getValue(CopperGolemStatueBlock.FACING)).toYRot(), 0.0F);
    copperGolem.yHeadRot = copperGolem.getYRot();
    copperGolem.yBodyRot = copperGolem.getYRot();
    copperGolem.playSpawnSound();
    return copperGolem;
  }
  
  public ClientboundBlockEntityDataPacket getUpdatePacket() {
    return ClientboundBlockEntityDataPacket.create(this);
  }
  
  public ItemStack getItem(ItemStack itemStack, CopperGolemStatueBlock.Pose pose) {
    itemStack.applyComponents(collectComponents());
    itemStack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(CopperGolemStatueBlock.POSE, pose));
    return itemStack;
  }
}
