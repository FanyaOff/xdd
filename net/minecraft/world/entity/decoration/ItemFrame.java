package net.minecraft.world.entity.decoration;

import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DiodeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class ItemFrame extends HangingEntity {
  private static final EntityDataAccessor<ItemStack> DATA_ITEM = SynchedEntityData.defineId(ItemFrame.class, EntityDataSerializers.ITEM_STACK);
  
  private static final EntityDataAccessor<Integer> DATA_ROTATION = SynchedEntityData.defineId(ItemFrame.class, EntityDataSerializers.INT);
  
  public static final int NUM_ROTATIONS = 8;
  
  private static final float DEPTH = 0.0625F;
  
  private static final float WIDTH = 0.75F;
  
  private static final float HEIGHT = 0.75F;
  
  private static final byte DEFAULT_ROTATION = 0;
  
  private static final float DEFAULT_DROP_CHANCE = 1.0F;
  
  private static final boolean DEFAULT_INVISIBLE = false;
  
  private static final boolean DEFAULT_FIXED = false;
  
  private float dropChance = 1.0F;
  
  private boolean fixed = false;
  
  public ItemFrame(EntityType<? extends ItemFrame> type, Level level) {
    super((EntityType)type, level);
    setInvisible(false);
  }
  
  public ItemFrame(Level level, BlockPos pos, Direction direction) {
    this(EntityTypes.ITEM_FRAME, level, pos, direction);
  }
  
  public ItemFrame(EntityType<? extends ItemFrame> type, Level level, BlockPos pos, Direction direction) {
    super((EntityType)type, level, pos);
    setDirection(direction);
    setInvisible(false);
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_ITEM, ItemStack.EMPTY);
    entityData.define(DATA_ROTATION, Integer.valueOf(0));
  }
  
  protected void setDirection(Direction direction) {
    Objects.requireNonNull(direction);
    setDirectionRaw(direction);
    if (direction.getAxis().isHorizontal()) {
      setXRot(0.0F);
      setYRot((float)(direction.get2DDataValue() * 90));
    } else {
      setXRot((float)(-90 * direction.getAxisDirection().getStep()));
      setYRot(0.0F);
    } 
    this.xRotO = getXRot();
    this.yRotO = getYRot();
    recalculateBoundingBox();
  }
  
  protected final void recalculateBoundingBox() {
    super.recalculateBoundingBox();
    syncPacketPositionCodec(getX(), getY(), getZ());
  }
  
  protected AABB calculateBoundingBox(BlockPos blockPos, Direction direction) {
    return createBoundingBox(blockPos, direction, hasFramedMap());
  }
  
  protected AABB getPopBox() {
    return createBoundingBox(this.pos, getDirection(), false);
  }
  
  private AABB createBoundingBox(BlockPos blockPos, Direction direction, boolean hasFramedMap) {
    float shiftToBlockWall = 0.46875F;
    Vec3 position = Vec3.atCenterOf(blockPos).relative(direction, -0.46875D);
    float width = hasFramedMap ? 1.0F : 0.75F;
    float height = hasFramedMap ? 1.0F : 0.75F;
    Direction.Axis axis = direction.getAxis();
    double xSize = (axis == Direction.Axis.X) ? 0.0625D : (double)width;
    double ySize = (axis == Direction.Axis.Y) ? 0.0625D : (double)height;
    double zSize = (axis == Direction.Axis.Z) ? 0.0625D : (double)width;
    return AABB.ofSize(position, xSize, ySize, zSize);
  }
  
  public boolean survives() {
    if (this.fixed)
      return true; 
    if (hasLevelCollision(getPopBox()))
      return false; 
    BlockState state = level().getBlockState(this.pos.relative(getDirection().getOpposite()));
    if (!state.isSolid() && (!getDirection().getAxis().isHorizontal() || !DiodeBlock.isDiode(state)))
      return false; 
    return canCoexist(true);
  }
  
  public void move(MoverType moverType, Vec3 delta) {
    if (!this.fixed)
      super.move(moverType, delta); 
  }
  
  public void push(double xa, double ya, double za) {
    if (!this.fixed)
      super.push(xa, ya, za); 
  }
  
  public void kill(ServerLevel level) {
    removeFramedMap(getItem());
    super.kill(level);
  }
  
  private boolean shouldDamageDropItem(DamageSource source) {
    return (!source.is(DamageTypeTags.IS_EXPLOSION) && !getItem().isEmpty());
  }
  
  private static boolean canHurtWhenFixed(DamageSource source) {
    return (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.isCreativePlayer());
  }
  
  public boolean hurtClient(DamageSource source) {
    if (this.fixed && !canHurtWhenFixed(source))
      return false; 
    return !isInvulnerableToBase(source);
  }
  
  public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    if (this.fixed)
      return (canHurtWhenFixed(source) && super.hurtServer(level, source, damage)); 
    if (isInvulnerableToBase(source))
      return false; 
    if (shouldDamageDropItem(source)) {
      dropItem(level, source.getEntity(), false);
      gameEvent(GameEvent.BLOCK_CHANGE, source.getEntity());
      playSound(getRemoveItemSound(), 1.0F, 1.0F);
      return true;
    } 
    return super.hurtServer(level, source, damage);
  }
  
  public SoundEvent getRemoveItemSound() {
    return SoundEvents.ITEM_FRAME_REMOVE_ITEM;
  }
  
  public boolean shouldRenderAtSqrDistance(double distance) {
    double size = 16.0D;
    size *= 64.0D * getViewScale();
    return (distance < size * size);
  }
  
  public void dropItem(ServerLevel level, Entity causedBy) {
    playSound(getBreakSound(), 1.0F, 1.0F);
    dropItem(level, causedBy, true);
    gameEvent(GameEvent.BLOCK_CHANGE, causedBy);
  }
  
  public SoundEvent getBreakSound() {
    return SoundEvents.ITEM_FRAME_BREAK;
  }
  
  public void playPlacementSound() {
    playSound(getPlaceSound(), 1.0F, 1.0F);
  }
  
  public SoundEvent getPlaceSound() {
    return SoundEvents.ITEM_FRAME_PLACE;
  }
  
  private void dropItem(ServerLevel level, Entity causedBy, boolean withFrame) {
    if (this.fixed)
      return; 
    ItemStack itemStack = getItem();
    setItem(ItemStack.EMPTY);
    if (!level.getGameRules().get(GameRules.ENTITY_DROPS)) {
      if (causedBy == null)
        removeFramedMap(itemStack); 
      return;
    } 
    if (causedBy instanceof Player) {
      Player player = (Player)causedBy;
      if (player.hasInfiniteMaterials()) {
        removeFramedMap(itemStack);
        return;
      } 
    } 
    if (withFrame)
      spawnAtLocation(level, getFrameItemStack()); 
    if (!itemStack.isEmpty()) {
      itemStack = itemStack.copy();
      removeFramedMap(itemStack);
      if (this.random.nextFloat() < this.dropChance)
        spawnAtLocation(level, itemStack); 
    } 
  }
  
  private void removeFramedMap(ItemStack itemStack) {
    MapId mapId = getFramedMapId(itemStack);
    if (mapId != null) {
      MapItemSavedData mapItemSavedData = MapItem.getSavedData(mapId, level());
      if (mapItemSavedData != null)
        mapItemSavedData.removedFromFrame(this.pos, getId()); 
    } 
  }
  
  public ItemStack getItem() {
    return getEntityData().<ItemStack>get(DATA_ITEM);
  }
  
  public MapId getFramedMapId(ItemStack itemStack) {
    return itemStack.<MapId>get(DataComponents.MAP_ID);
  }
  
  public boolean hasFramedMap() {
    return getItem().has(DataComponents.MAP_ID);
  }
  
  public void setItem(ItemStack itemStack) {
    setItem(itemStack, true);
  }
  
  public void setItem(ItemStack itemStack, boolean updateNeighbours) {
    if (!itemStack.isEmpty())
      itemStack = itemStack.copyWithCount(1); 
    onItemChanged(itemStack);
    getEntityData().set(DATA_ITEM, itemStack);
    if (!itemStack.isEmpty())
      playSound(getAddItemSound(), 1.0F, 1.0F); 
    if (updateNeighbours && this.pos != null)
      level().updateNeighbourForOutputSignal(this.pos, Blocks.AIR); 
  }
  
  public SoundEvent getAddItemSound() {
    return SoundEvents.ITEM_FRAME_ADD_ITEM;
  }
  
  public SlotAccess getSlot(int slot) {
    if (slot == 0)
      return SlotAccess.of(this::getItem, this::setItem); 
    return super.getSlot(slot);
  }
  
  public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
    super.onSyncedDataUpdated(accessor);
    if (accessor.equals(DATA_ITEM))
      onItemChanged(getItem()); 
  }
  
  private void onItemChanged(ItemStack item) {
    recalculateBoundingBox();
  }
  
  public int getRotation() {
    return getEntityData().get(DATA_ROTATION);
  }
  
  public void setRotation(int rotation) {
    setRotation(rotation, true);
  }
  
  private void setRotation(int rotation, boolean updateNeighbours) {
    getEntityData().set(DATA_ROTATION, Integer.valueOf(rotation % 8));
    if (updateNeighbours && this.pos != null)
      level().updateNeighbourForOutputSignal(this.pos, Blocks.AIR); 
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    ItemStack currentItem = getItem();
    if (!currentItem.isEmpty())
      output.store("Item", ItemStack.CODEC, currentItem); 
    output.putByte("ItemRotation", (byte)getRotation());
    output.putFloat("ItemDropChance", this.dropChance);
    output.store("Facing", Direction.LEGACY_ID_CODEC, getDirection());
    output.putBoolean("Invisible", isInvisible());
    output.putBoolean("Fixed", this.fixed);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    ItemStack itemStack = input.<ItemStack>read("Item", ItemStack.CODEC).orElse(ItemStack.EMPTY);
    ItemStack currentItem = getItem();
    if (!currentItem.isEmpty() && 
      !ItemStack.matches(itemStack, currentItem))
      removeFramedMap(currentItem); 
    setItem(itemStack, false);
    setRotation(input.getByteOr("ItemRotation", (byte)0), false);
    this.dropChance = input.getFloatOr("ItemDropChance", 1.0F);
    setDirection(input.<Direction>read("Facing", Direction.LEGACY_ID_CODEC).orElse(Direction.DOWN));
    setInvisible(input.getBooleanOr("Invisible", false));
    this.fixed = input.getBooleanOr("Fixed", false);
  }
  
  public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
    ItemStack itemStack = player.getItemInHand(hand);
    boolean frameHasItem = !getItem().isEmpty();
    boolean hasHeldItem = !itemStack.isEmpty();
    if (this.fixed)
      return InteractionResult.PASS; 
    if (player.level().isClientSide())
      return (frameHasItem || hasHeldItem) ? InteractionResult.SUCCESS : InteractionResult.PASS; 
    if (!frameHasItem) {
      if (hasHeldItem && !isRemoved()) {
        MapItemSavedData data = MapItem.getSavedData(itemStack, level());
        if (data != null && data.isTrackedCountOverLimit(256))
          return InteractionResult.FAIL; 
        setItem(itemStack);
        gameEvent(GameEvent.BLOCK_CHANGE, player);
        itemStack.consume(1, player);
        return InteractionResult.SUCCESS;
      } 
      return InteractionResult.PASS;
    } 
    playSound(getRotateItemSound(), 1.0F, 1.0F);
    setRotation(getRotation() + 1);
    gameEvent(GameEvent.BLOCK_CHANGE, player);
    return InteractionResult.SUCCESS;
  }
  
  public SoundEvent getRotateItemSound() {
    return SoundEvents.ITEM_FRAME_ROTATE_ITEM;
  }
  
  public int getAnalogOutput() {
    if (getItem().isEmpty())
      return 0; 
    return getRotation() % 8 + 1;
  }
  
  public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity serverEntity) {
    return new ClientboundAddEntityPacket(this, getDirection().get3DDataValue(), getPos());
  }
  
  public void recreateFromPacket(ClientboundAddEntityPacket packet) {
    super.recreateFromPacket(packet);
    setDirection(Direction.from3DDataValue(packet.getData()));
  }
  
  public ItemStack getPickResult() {
    ItemStack framedStack = getItem();
    if (framedStack.isEmpty())
      return getFrameItemStack(); 
    return framedStack.copy();
  }
  
  protected ItemStack getFrameItemStack() {
    return new ItemStack(Items.ITEM_FRAME);
  }
  
  public float getVisualRotationYInDegrees() {
    Direction frameDirection = getDirection();
    int rotationCorrection = frameDirection.getAxis().isVertical() ? (90 * frameDirection.getAxisDirection().getStep()) : 0;
    return (float)Mth.wrapDegrees(180 + frameDirection.get2DDataValue() * 90 + getRotation() * 45 + rotationCorrection);
  }
}
