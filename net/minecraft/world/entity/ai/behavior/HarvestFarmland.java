package net.minecraft.world.entity.ai.behavior;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gamerules.GameRules;

public class HarvestFarmland extends Behavior<Villager> {
  private static final int HARVEST_DURATION = 200;
  
  public static final float SPEED_MODIFIER = 0.5F;
  
  private BlockPos aboveFarmlandPos;
  
  private long nextOkStartTime;
  
  private int timeWorkedSoFar;
  
  private final List<BlockPos> validFarmlandAroundVillager = Lists.newArrayList();
  
  public HarvestFarmland() {
    super((Map<MemoryModuleType<?>, MemoryStatus>)ImmutableMap.of(MemoryModuleType.LOOK_TARGET, MemoryStatus.VALUE_ABSENT, MemoryModuleType.WALK_TARGET, MemoryStatus.VALUE_ABSENT, MemoryModuleType.SECONDARY_JOB_SITE, MemoryStatus.VALUE_PRESENT));
  }
  
  protected boolean checkExtraStartConditions(ServerLevel level, Villager body) {
    if (!level.getGameRules().get(GameRules.MOB_GRIEFING))
      return false; 
    if (!body.getVillagerData().profession().is(VillagerProfession.FARMER))
      return false; 
    BlockPos.MutableBlockPos mutPos = body.blockPosition().mutable();
    this.validFarmlandAroundVillager.clear();
    for (int x = -1; x <= 1; x++) {
      for (int y = -1; y <= 1; y++) {
        for (int z = -1; z <= 1; z++) {
          mutPos.set(body.getX() + (double)x, body.getY() + (double)y, body.getZ() + (double)z);
          if (validPos(mutPos, level))
            this.validFarmlandAroundVillager.add(new BlockPos(mutPos)); 
        } 
      } 
    } 
    this.aboveFarmlandPos = getValidFarmland(level);
    return (this.aboveFarmlandPos != null);
  }
  
  private BlockPos getValidFarmland(ServerLevel level) {
    return this.validFarmlandAroundVillager.isEmpty() ? null : this.validFarmlandAroundVillager.get(level.getRandom().nextInt(this.validFarmlandAroundVillager.size()));
  }
  
  private boolean validPos(BlockPos blockPos, ServerLevel level) {
    assert false : "Decompilation failed at line #80 -> offsets [0]";
    assert false : "Decompilation failed at line #81 -> offsets [6]";
    assert false : "Decompilation failed at line #82 -> offsets [12]";
    assert false : "Decompilation failed at line #83 -> offsets [33, 69]";
    assert false : "Decompilation failed at line #84 -> offsets [25, 50]";
  }
  
  protected void start(ServerLevel level, Villager body, long timestamp) {
    if (timestamp > this.nextOkStartTime && this.aboveFarmlandPos != null) {
      body.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(this.aboveFarmlandPos));
      body.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(new BlockPosTracker(this.aboveFarmlandPos), 0.5F, 1));
    } 
  }
  
  protected void stop(ServerLevel level, Villager body, long timestamp) {
    body.getBrain().eraseMemory(MemoryModuleType.LOOK_TARGET);
    body.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
    this.timeWorkedSoFar = 0;
    this.nextOkStartTime = timestamp + 40L;
  }
  
  protected void tick(ServerLevel level, Villager body, long timestamp) {
    if (this.aboveFarmlandPos != null && !this.aboveFarmlandPos.closerToCenterThan(body.position(), 1.0D))
      return; 
    if (this.aboveFarmlandPos != null && timestamp > this.nextOkStartTime) {
      BlockState blockState = level.getBlockState(this.aboveFarmlandPos);
      Block block = blockState.getBlock();
      Block blockBelow = level.getBlockState(this.aboveFarmlandPos.below()).getBlock();
      if (block instanceof CropBlock) {
        CropBlock cropBlock = (CropBlock)block;
        if (cropBlock.isMaxAge(blockState))
          level.destroyBlock(this.aboveFarmlandPos, true, body); 
      } 
      if (blockState.isAir() && blockBelow instanceof net.minecraft.world.level.block.FarmlandBlock && body.hasFarmSeeds()) {
        SimpleContainer inventory = body.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
          ItemStack itemStack = inventory.getItem(i);
          boolean ok = false;
          if (!itemStack.isEmpty() && itemStack.is(ItemTags.VILLAGER_PLANTABLE_SEEDS)) {
            Item item = itemStack.getItem();
            if (item instanceof BlockItem) {
              BlockItem blockItem = (BlockItem)item;
              BlockState place = blockItem.getBlock().defaultBlockState();
              level.setBlockAndUpdate(this.aboveFarmlandPos, place);
              level.gameEvent(GameEvent.BLOCK_PLACE, this.aboveFarmlandPos, GameEvent.Context.of(body, place));
              ok = true;
            } 
          } 
          if (ok) {
            level.playSound(null, (double)this.aboveFarmlandPos.getX(), (double)this.aboveFarmlandPos.getY(), (double)this.aboveFarmlandPos.getZ(), SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1.0F, 1.0F);
            itemStack.shrink(1);
            if (itemStack.isEmpty()) {
              inventory.setItem(i, ItemStack.EMPTY);
              break;
            } 
            break;
          } 
        } 
      } 
      if (block instanceof CropBlock) {
        CropBlock cropBlock = (CropBlock)block;
        if (!cropBlock.isMaxAge(blockState)) {
          this.validFarmlandAroundVillager.remove(this.aboveFarmlandPos);
          this.aboveFarmlandPos = getValidFarmland(level);
          if (this.aboveFarmlandPos != null) {
            this.nextOkStartTime = timestamp + 20L;
            body.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(new BlockPosTracker(this.aboveFarmlandPos), 0.5F, 1));
            body.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(this.aboveFarmlandPos));
          } 
        } 
      } 
    } 
    this.timeWorkedSoFar++;
  }
  
  protected boolean canStillUse(ServerLevel level, Villager body, long timestamp) {
    return (this.timeWorkedSoFar < 200);
  }
}
