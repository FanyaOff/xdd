package net.minecraft.world.level.block.entity;

import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.Objects;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BrushableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

public class BrushableBlockEntity extends BlockEntity {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final String LOOT_TABLE_TAG = "LootTable";
  
  private static final String LOOT_TABLE_SEED_TAG = "LootTableSeed";
  
  private static final String HIT_DIRECTION_TAG = "hit_direction";
  
  private static final String ITEM_TAG = "item";
  
  private static final int BRUSH_COOLDOWN_TICKS = 10;
  
  private static final int BRUSH_RESET_TICKS = 40;
  
  private static final int REQUIRED_BRUSHES_TO_BREAK = 10;
  
  private int brushCount;
  
  private long brushCountResetsAtTick;
  
  private long coolDownEndsAtTick;
  
  private ItemStack item = ItemStack.EMPTY;
  
  private Direction hitDirection;
  
  private ResourceKey<LootTable> lootTable;
  
  private long lootTableSeed;
  
  public BrushableBlockEntity(BlockPos worldPosition, BlockState blockState) {
    super(BlockEntityTypes.BRUSHABLE_BLOCK, worldPosition, blockState);
  }
  
  public boolean brush(long gameTime, ServerLevel level, LivingEntity user, Direction direction, ItemStack brush) {
    if (this.hitDirection == null)
      this.hitDirection = direction; 
    this.brushCountResetsAtTick = gameTime + 40L;
    if (gameTime < this.coolDownEndsAtTick)
      return false; 
    this.coolDownEndsAtTick = gameTime + 10L;
    unpackLootTable(level, user, brush);
    int previousCompletionState = getCompletionState();
    if (++this.brushCount >= 10) {
      brushingCompleted(level, user, brush);
      return true;
    } 
    level.scheduleTick(getBlockPos(), getBlockState().getBlock(), 2);
    int completionState = getCompletionState();
    if (previousCompletionState != completionState) {
      BlockState previousState = getBlockState();
      BlockState state = previousState.setValue(BlockStateProperties.DUSTED, Integer.valueOf(completionState));
      level.setBlock(getBlockPos(), state, 3);
    } 
    return false;
  }
  
  private void unpackLootTable(ServerLevel level, LivingEntity user, ItemInstance brush) {
    if (this.lootTable == null)
      return; 
    LootTable lootTable = level.getServer().reloadableRegistries().getLootTable(this.lootTable);
    if (user instanceof ServerPlayer) {
      ServerPlayer serverPlayer = (ServerPlayer)user;
      CriteriaTriggers.GENERATE_LOOT.trigger(serverPlayer, this.lootTable);
    } 
    LootParams params = new LootParams.Builder(level)
      .<Vec3>withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(this.worldPosition))
      .withLuck(user.getLuck())
      .<Entity>withParameter(LootContextParams.THIS_ENTITY, user)
      .<ItemInstance>withParameter(LootContextParams.TOOL, brush)
      .create(LootContextParamSets.ARCHAEOLOGY);
    ObjectArrayList<ItemStack> loot = lootTable.getRandomItems(params, this.lootTableSeed);
    switch (loot.size()) {
      case 0:
      
      case 1:
      
      default:
        LOGGER.warn("Expected max 1 loot from loot table {}, but got {}", this.lootTable.identifier(), Integer.valueOf(loot.size()));
        break;
    } 
    this.item = (ItemStack)loot.getFirst();
    this.lootTable = null;
    setChanged();
  }
  
  private void brushingCompleted(ServerLevel level, LivingEntity user, ItemStack brush) {
    Block turnsInto;
    dropContent(level, user, brush);
    BlockState blockState = getBlockState();
    level.levelEvent(3008, getBlockPos(), Block.getId(blockState));
    Block block = getBlockState().getBlock();
    if (block instanceof BrushableBlock) {
      BrushableBlock brushableBlock = (BrushableBlock)block;
      turnsInto = brushableBlock.getTurnsInto();
    } else {
      turnsInto = Blocks.AIR;
    } 
    level.setBlock(this.worldPosition, turnsInto.defaultBlockState(), 3);
  }
  
  private void dropContent(ServerLevel level, LivingEntity user, ItemStack brush) {
    unpackLootTable(level, user, brush);
    if (!this.item.isEmpty()) {
      double size = (double)EntityTypes.ITEM.getWidth();
      double centerRange = 1.0D - size;
      double halfSize = size / 2.0D;
      Direction dropDirection = Objects.<Direction>requireNonNullElse(this.hitDirection, Direction.UP);
      BlockPos dropPos = this.worldPosition.relative(dropDirection, 1);
      double xo = (double)dropPos.getX() + 0.5D * centerRange + halfSize;
      double yo = (double)dropPos.getY() + 0.5D + (double)(EntityTypes.ITEM.getHeight() / 2.0F);
      double zo = (double)dropPos.getZ() + 0.5D * centerRange + halfSize;
      ItemEntity entity = new ItemEntity(level, xo, yo, zo, this.item.split(level.getRandom().nextInt(21) + 10));
      entity.setDeltaMovement(Vec3.ZERO);
      level.addFreshEntity(entity);
      this.item = ItemStack.EMPTY;
    } 
  }
  
  public void checkReset(ServerLevel level) {
    if (this.brushCount != 0 && level.getGameTime() >= this.brushCountResetsAtTick) {
      int previousCompletionState = getCompletionState();
      this.brushCount = Math.max(0, this.brushCount - 2);
      int completionState = getCompletionState();
      if (previousCompletionState != completionState)
        level.setBlock(getBlockPos(), getBlockState().setValue(BlockStateProperties.DUSTED, Integer.valueOf(completionState)), 3); 
      int retractionSpeed = 4;
      this.brushCountResetsAtTick = level.getGameTime() + 4L;
    } 
    if (this.brushCount == 0) {
      this.hitDirection = null;
      this.brushCountResetsAtTick = 0L;
      this.coolDownEndsAtTick = 0L;
    } else {
      level.scheduleTick(getBlockPos(), getBlockState().getBlock(), 2);
    } 
  }
  
  private boolean tryLoadLootTable(ValueInput input) {
    this.lootTable = input.<ResourceKey<LootTable>>read("LootTable", LootTable.KEY_CODEC).orElse(null);
    this.lootTableSeed = input.getLongOr("LootTableSeed", 0L);
    return (this.lootTable != null);
  }
  
  private boolean trySaveLootTable(ValueOutput base) {
    if (this.lootTable == null)
      return false; 
    base.store("LootTable", LootTable.KEY_CODEC, this.lootTable);
    if (this.lootTableSeed != 0L)
      base.putLong("LootTableSeed", this.lootTableSeed); 
    return true;
  }
  
  public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
    CompoundTag tag = super.getUpdateTag(registries);
    tag.storeNullable("hit_direction", Direction.LEGACY_ID_CODEC, this.hitDirection);
    if (!this.item.isEmpty()) {
      RegistryOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
      tag.store("item", ItemStack.CODEC, ops, this.item);
    } 
    return tag;
  }
  
  public ClientboundBlockEntityDataPacket getUpdatePacket() {
    return ClientboundBlockEntityDataPacket.create(this);
  }
  
  protected void loadAdditional(ValueInput input) {
    super.loadAdditional(input);
    if (!tryLoadLootTable(input)) {
      this.item = input.<ItemStack>read("item", ItemStack.CODEC).orElse(ItemStack.EMPTY);
    } else {
      this.item = ItemStack.EMPTY;
    } 
    this.hitDirection = input.<Direction>read("hit_direction", Direction.LEGACY_ID_CODEC).orElse(null);
  }
  
  protected void saveAdditional(ValueOutput output) {
    super.saveAdditional(output);
    if (!trySaveLootTable(output) && !this.item.isEmpty())
      output.store("item", ItemStack.CODEC, this.item); 
  }
  
  public void setLootTable(ResourceKey<LootTable> lootTable, long seed) {
    this.lootTable = lootTable;
    this.lootTableSeed = seed;
  }
  
  private int getCompletionState() {
    if (this.brushCount == 0)
      return 0; 
    if (this.brushCount < 3)
      return 1; 
    if (this.brushCount < 6)
      return 2; 
    return 3;
  }
  
  public Direction getHitDirection() {
    return this.hitDirection;
  }
  
  public ItemStack getItem() {
    return this.item;
  }
}
