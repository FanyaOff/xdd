package net.minecraft.world.entity.animal.equine;

import java.util.Objects;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityAttachments;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public abstract class AbstractChestedHorse extends AbstractHorse {
  private static final EntityDataAccessor<Boolean> DATA_ID_CHEST = SynchedEntityData.defineId(AbstractChestedHorse.class, EntityDataSerializers.BOOLEAN);
  
  private static final boolean DEFAULT_HAS_CHEST = false;
  
  private final EntityDimensions babyDimensions;
  
  protected AbstractChestedHorse(EntityType<? extends AbstractChestedHorse> type, Level level) {
    super((EntityType)type, level);
    this.canGallop = false;
    this


      
      .babyDimensions = type.getDimensions().withAttachments(EntityAttachments.builder().attach(EntityAttachment.PASSENGER, 0.0F, type.getHeight() + 0.03125F, -0.3125F)).scale(0.5F);
  }
  
  protected void randomizeAttributes(RandomSource random) {
    Objects.requireNonNull(random);
    getAttribute(Attributes.MAX_HEALTH).setBaseValue((double)generateMaxHealth(random::nextInt));
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_ID_CHEST, Boolean.valueOf(false));
  }
  
  public static AttributeSupplier.Builder createBaseChestedHorseAttributes() {
    return createBaseHorseAttributes()
      .add(Attributes.MOVEMENT_SPEED, 0.17499999701976776D)
      .add(Attributes.JUMP_STRENGTH, 0.5D);
  }
  
  public boolean hasChest() {
    return this.entityData.get(DATA_ID_CHEST);
  }
  
  public void setChest(boolean flag) {
    this.entityData.set(DATA_ID_CHEST, Boolean.valueOf(flag));
  }
  
  public EntityDimensions getDefaultDimensions(Pose pose) {
    return isBaby() ? this.babyDimensions : super.getDefaultDimensions(pose);
  }
  
  protected void dropEquipment(ServerLevel level) {
    super.dropEquipment(level);
    if (hasChest()) {
      spawnAtLocation(level, Blocks.CHEST);
      setChest(false);
    } 
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putBoolean("ChestedHorse", hasChest());
    if (hasChest()) {
      ValueOutput.TypedOutputList<ItemStackWithSlot> items = output.list("Items", ItemStackWithSlot.CODEC);
      for (int i = 0; i < this.inventory.getContainerSize(); i++) {
        ItemStack stack = this.inventory.getItem(i);
        if (!stack.isEmpty())
          items.add(new ItemStackWithSlot(i, stack)); 
      } 
    } 
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    setChest(input.getBooleanOr("ChestedHorse", false));
    createInventory();
    if (hasChest())
      for (ItemStackWithSlot item : input.<ItemStackWithSlot>listOrEmpty("Items", ItemStackWithSlot.CODEC)) {
        if (item.isValidInContainer(this.inventory.getContainerSize()))
          this.inventory.setItem(item.slot(), item.stack()); 
      }  
  }
  
  public SlotAccess getSlot(int slot) {
    if (slot == 499)
      return new SlotAccess() {
          public ItemStack get() {
            return AbstractChestedHorse.this.hasChest() ? new ItemStack(Items.CHEST) : ItemStack.EMPTY;
          }
          
          public boolean set(ItemStack itemStack) {
            if (itemStack.isEmpty()) {
              if (AbstractChestedHorse.this.hasChest()) {
                AbstractChestedHorse.this.setChest(false);
                AbstractChestedHorse.this.createInventory();
              } 
              return true;
            } 
            if (itemStack.is(Items.CHEST)) {
              if (!AbstractChestedHorse.this.hasChest()) {
                AbstractChestedHorse.this.setChest(true);
                AbstractChestedHorse.this.createInventory();
              } 
              return true;
            } 
            return false;
          }
        }; 
    return super.getSlot(slot);
  }
  
  public InteractionResult mobInteract(Player player, InteractionHand hand) {
    boolean shouldOpenInventory = (!isBaby() && isTamed() && player.isSecondaryUseActive());
    if (isVehicle() || shouldOpenInventory || (isBaby() && player.isHolding(Items.GOLDEN_DANDELION)))
      return super.mobInteract(player, hand); 
    ItemStack itemStack = player.getItemInHand(hand);
    if (!itemStack.isEmpty()) {
      if (isFood(itemStack))
        return fedFood(player, itemStack); 
      if (!isTamed()) {
        makeMad();
        return InteractionResult.SUCCESS;
      } 
      if (!hasChest() && itemStack.is(Items.CHEST)) {
        equipChest(player, itemStack);
        return InteractionResult.SUCCESS;
      } 
    } 
    return super.mobInteract(player, hand);
  }
  
  private void equipChest(Player player, ItemStack itemStack) {
    setChest(true);
    playChestEquipsSound();
    itemStack.consume(1, player);
    createInventory();
  }
  
  public Vec3[] getQuadLeashOffsets() {
    return Leashable.createQuadLeashOffsets(this, 0.04D, 0.41D, 0.18D, 0.73D);
  }
  
  protected void playChestEquipsSound() {
    playSound(SoundEvents.DONKEY_CHEST, 1.0F, (this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 1.0F);
  }
  
  public int getInventoryColumns() {
    return hasChest() ? 5 : 0;
  }
}
