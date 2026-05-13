package net.minecraft.world;

import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

public interface RandomizableContainer extends Container {
  public static final String LOOT_TABLE_TAG = "LootTable";
  
  public static final String LOOT_TABLE_SEED_TAG = "LootTableSeed";
  
  ResourceKey<LootTable> getLootTable();
  
  void setLootTable(ResourceKey<LootTable> paramResourceKey);
  
  default void setLootTable(ResourceKey<LootTable> lootTable, long seed) {
    setLootTable(lootTable);
    setLootTableSeed(seed);
  }
  
  long getLootTableSeed();
  
  void setLootTableSeed(long paramLong);
  
  BlockPos getBlockPos();
  
  Level getLevel();
  
  static void setBlockEntityLootTable(BlockGetter level, RandomSource random, BlockPos blockEntityPos, ResourceKey<LootTable> lootTable) {
    BlockEntity blockEntity = level.getBlockEntity(blockEntityPos);
    if (blockEntity instanceof RandomizableContainer) {
      RandomizableContainer randomizableContainer = (RandomizableContainer)blockEntity;
      randomizableContainer.setLootTable(lootTable, random.nextLong());
    } 
  }
  
  default boolean tryLoadLootTable(ValueInput base) {
    ResourceKey<LootTable> lootTable = base.<ResourceKey<LootTable>>read("LootTable", LootTable.KEY_CODEC).orElse(null);
    setLootTable(lootTable);
    setLootTableSeed(base.getLongOr("LootTableSeed", 0L));
    return (lootTable != null);
  }
  
  default boolean trySaveLootTable(ValueOutput base) {
    ResourceKey<LootTable> lootTable = getLootTable();
    if (lootTable == null)
      return false; 
    base.store("LootTable", LootTable.KEY_CODEC, lootTable);
    long lootTableSeed = getLootTableSeed();
    if (lootTableSeed != 0L)
      base.putLong("LootTableSeed", lootTableSeed); 
    return true;
  }
  
  default void unpackLootTable(Player player) {
    Level level = getLevel();
    BlockPos worldPosition = getBlockPos();
    ResourceKey<LootTable> lootTableKey = getLootTable();
    if (lootTableKey != null && level != null && level.getServer() != null) {
      LootTable lootTable = level.getServer().reloadableRegistries().getLootTable(lootTableKey);
      if (player instanceof ServerPlayer) {
        ServerPlayer serverPlayer = (ServerPlayer)player;
        CriteriaTriggers.GENERATE_LOOT.trigger(serverPlayer, lootTableKey);
      } 
      setLootTable(null);
      LootParams.Builder params = new LootParams.Builder((ServerLevel)level)
        .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(worldPosition));
      if (player != null)
        params.withLuck(player.getLuck()).withParameter(LootContextParams.THIS_ENTITY, player); 
      lootTable.fill(this, params.create(LootContextParamSets.CHEST), getLootTableSeed());
    } 
  }
}
