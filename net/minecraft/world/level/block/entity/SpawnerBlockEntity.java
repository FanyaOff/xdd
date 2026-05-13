package net.minecraft.world.level.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SpawnData;
import net.minecraft.world.level.Spawner;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class SpawnerBlockEntity extends BlockEntity implements Spawner {
  private final BaseSpawner spawner = new BaseSpawner(this) {
      public void broadcastEvent(Level level, BlockPos pos, int id) {
        level.blockEvent(pos, Blocks.SPAWNER, id, 0);
      }
      
      public void setNextSpawnData(Level level, BlockPos pos, SpawnData nextSpawnData) {
        super.setNextSpawnData(level, pos, nextSpawnData);
        if (level != null) {
          BlockState state = level.getBlockState(pos);
          level.sendBlockUpdated(pos, state, state, 260);
        } 
      }
    };
  
  public SpawnerBlockEntity(BlockPos worldPosition, BlockState blockState) {
    super(BlockEntityTypes.MOB_SPAWNER, worldPosition, blockState);
  }
  
  protected void loadAdditional(ValueInput input) {
    super.loadAdditional(input);
    this.spawner.load(this.level, this.worldPosition, input);
  }
  
  protected void saveAdditional(ValueOutput output) {
    super.saveAdditional(output);
    this.spawner.save(output);
  }
  
  public static void clientTick(Level level, BlockPos pos, BlockState state, SpawnerBlockEntity entity) {
    entity.spawner.clientTick(level, pos);
  }
  
  public static void serverTick(Level level, BlockPos pos, BlockState state, SpawnerBlockEntity entity) {
    entity.spawner.serverTick((ServerLevel)level, pos);
  }
  
  public ClientboundBlockEntityDataPacket getUpdatePacket() {
    return ClientboundBlockEntityDataPacket.create(this);
  }
  
  public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
    CompoundTag tag = saveCustomOnly(registries);
    tag.remove("SpawnPotentials");
    return tag;
  }
  
  public boolean triggerEvent(int b0, int b1) {
    if (this.spawner.onEventTriggered(this.level, b0))
      return true; 
    return super.triggerEvent(b0, b1);
  }
  
  public void setEntityId(EntityType<?> type, RandomSource random) {
    this.spawner.setEntityId(type, this.level, random, this.worldPosition);
    setChanged();
  }
  
  public BaseSpawner getSpawner() {
    return this.spawner;
  }
}
