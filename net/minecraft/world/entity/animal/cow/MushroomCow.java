package net.minecraft.world.entity.animal.cow;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import java.util.UUID;
import java.util.function.IntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SpellParticleOption;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityAttachments;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Shearable;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SuspiciousStewEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SuspiciousEffectHolder;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;

public class MushroomCow extends AbstractCow implements Shearable {
  private static final EntityDataAccessor<Integer> DATA_TYPE = SynchedEntityData.defineId(MushroomCow.class, EntityDataSerializers.INT);
  
  private static final int MUTATE_CHANCE = 1024;
  
  private static final EntityDimensions BABY_DIMENSIONS = EntityDimensions.scalable(0.45F, 0.7F)
    .withEyeHeight(0.69F)
    .withAttachments(EntityAttachments.builder()
      .attach(EntityAttachment.PASSENGER, 0.0F, 0.75F, 0.0F));
  
  private static final String TAG_STEW_EFFECTS = "stew_effects";
  
  private SuspiciousStewEffects stewEffects;
  
  private UUID lastLightningBoltUUID;
  
  public MushroomCow(EntityType<? extends MushroomCow> type, Level level) {
    super((EntityType)type, level);
  }
  
  public float getWalkTargetValue(BlockPos pos, LevelReader level) {
    if (level.getBlockState(pos.below()).is(Blocks.MYCELIUM))
      return 10.0F; 
    return level.getPathfindingCostFromLightLevels(pos);
  }
  
  public static boolean checkMushroomSpawnRules(EntityType<MushroomCow> type, LevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
    return (level.getBlockState(pos.below()).is(BlockTags.MOOSHROOMS_SPAWNABLE_ON) && 
      isBrightEnoughToSpawn(level, pos));
  }
  
  public void thunderHit(ServerLevel level, LightningBolt lightningBolt) {
    UUID lightningBoltUUID = lightningBolt.getUUID();
    if (!lightningBoltUUID.equals(this.lastLightningBoltUUID)) {
      setVariant((getVariant() == Variant.RED) ? Variant.BROWN : Variant.RED);
      this.lastLightningBoltUUID = lightningBoltUUID;
      playSound(SoundEvents.MOOSHROOM_CONVERT, 2.0F, 1.0F);
    } 
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_TYPE, Integer.valueOf(Variant.DEFAULT.id));
  }
  
  public InteractionResult mobInteract(Player player, InteractionHand hand) {
    ItemStack itemStack = player.getItemInHand(hand);
    if (itemStack.is(Items.BOWL) && !isBaby()) {
      ItemStack stew;
      SoundEvent milkSound;
      boolean isSuspicious = false;
      if (this.stewEffects != null) {
        isSuspicious = true;
        stew = new ItemStack(Items.SUSPICIOUS_STEW);
        stew.set(DataComponents.SUSPICIOUS_STEW_EFFECTS, this.stewEffects);
        this.stewEffects = null;
      } else {
        stew = new ItemStack(Items.MUSHROOM_STEW);
      } 
      ItemStack bowlOrStew = ItemUtils.createFilledResult(itemStack, player, stew, false);
      player.setItemInHand(hand, bowlOrStew);
      if (isSuspicious) {
        milkSound = SoundEvents.MOOSHROOM_MILK_SUSPICIOUSLY;
      } else {
        milkSound = SoundEvents.MOOSHROOM_MILK;
      } 
      playSound(milkSound, 1.0F, 1.0F);
      return InteractionResult.SUCCESS;
    } 
    if (itemStack.is(Items.SHEARS) && readyForShearing()) {
      Level level = level();
      if (level instanceof ServerLevel) {
        ServerLevel serverLevel = (ServerLevel)level;
        shear(serverLevel, SoundSource.PLAYERS, itemStack);
        gameEvent(GameEvent.SHEAR, player);
        itemStack.hurtAndBreak(1, player, hand.asEquipmentSlot());
      } 
      return InteractionResult.SUCCESS;
    } 
    if (getVariant() == Variant.BROWN && !isBaby()) {
      Optional<SuspiciousStewEffects> effectsFromItemStack = getEffectsFromItemStack(itemStack);
      if (effectsFromItemStack.isEmpty())
        return super.mobInteract(player, hand); 
      if (this.stewEffects != null) {
        for (int i = 0; i < 2; i++)
          level().addParticle(ParticleTypes.SMOKE, getX() + this.random.nextDouble() / 2.0D, getY(0.5D), getZ() + this.random.nextDouble() / 2.0D, 0.0D, this.random.nextDouble() / 5.0D, 0.0D); 
      } else {
        itemStack.consume(1, player);
        SpellParticleOption particle = SpellParticleOption.create(ParticleTypes.EFFECT, -1, 1.0F);
        for (int i = 0; i < 4; i++)
          level().addParticle(particle, getX() + this.random.nextDouble() / 2.0D, getY(0.5D), getZ() + this.random.nextDouble() / 2.0D, 0.0D, this.random.nextDouble() / 5.0D, 0.0D); 
        this.stewEffects = effectsFromItemStack.get();
        playSound(SoundEvents.MOOSHROOM_EAT, 2.0F, 1.0F);
      } 
      return InteractionResult.SUCCESS;
    } 
    return super.mobInteract(player, hand);
  }
  
  public void shear(ServerLevel level, SoundSource soundSource, ItemStack tool) {
    level.playSound(null, this, SoundEvents.MOOSHROOM_SHEAR, soundSource, 1.0F, 1.0F);
    convertTo(EntityTypes.COW, ConversionParams.single(this, false, false), cow -> {
          level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY(0.5D), getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
          dropFromShearingLootTable(level, BuiltInLootTables.SHEAR_MOOSHROOM, tool, (l, drop) -> {
                for (int i = 0; i < drop.getCount(); i++)
                  l.addFreshEntity(new ItemEntity(level(), getX(), getY(1.0D), getZ(), drop.copyWithCount(1))); 
              });
        });
  }
  
  public boolean readyForShearing() {
    return !isBaby();
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.store("Type", Variant.CODEC, getVariant());
    output.storeNullable("stew_effects", SuspiciousStewEffects.CODEC, this.stewEffects);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    setVariant(input.<Variant>read("Type", Variant.CODEC).orElse(Variant.DEFAULT));
    this.stewEffects = input.<SuspiciousStewEffects>read("stew_effects", SuspiciousStewEffects.CODEC).orElse(null);
  }
  
  private Optional<SuspiciousStewEffects> getEffectsFromItemStack(ItemStack itemStack) {
    SuspiciousEffectHolder effectHolder = SuspiciousEffectHolder.tryGet(itemStack.getItem());
    if (effectHolder != null)
      return Optional.of(effectHolder.getSuspiciousEffects()); 
    return Optional.empty();
  }
  
  private void setVariant(Variant variant) {
    this.entityData.set(DATA_TYPE, Integer.valueOf(variant.id));
  }
  
  public Variant getVariant() {
    return Variant.byId(this.entityData.get(DATA_TYPE).intValue());
  }
  
  public <T> T get(DataComponentType<? extends T> type) {
    if (type == DataComponents.MOOSHROOM_VARIANT)
      return castComponentValue(type, getVariant()); 
    return super.get(type);
  }
  
  protected void applyImplicitComponents(DataComponentGetter components) {
    applyImplicitComponentIfPresent(components, DataComponents.MOOSHROOM_VARIANT);
    super.applyImplicitComponents(components);
  }
  
  protected <T> boolean applyImplicitComponent(DataComponentType<T> type, T value) {
    if (type == DataComponents.MOOSHROOM_VARIANT) {
      setVariant(MushroomCow.<Variant>castComponentValue(DataComponents.MOOSHROOM_VARIANT, value));
      return true;
    } 
    return super.applyImplicitComponent(type, value);
  }
  
  public EntityDimensions getDefaultDimensions(Pose pose) {
    return isBaby() ? BABY_DIMENSIONS : super.getDefaultDimensions(pose);
  }
  
  public MushroomCow getBreedOffspring(ServerLevel level, AgeableMob partner) {
    MushroomCow baby = EntityTypes.MOOSHROOM.create(level, EntitySpawnReason.BREEDING);
    if (baby != null)
      baby.setVariant(getOffspringVariant((MushroomCow)partner)); 
    return baby;
  }
  
  private Variant getOffspringVariant(MushroomCow mate) {
    Variant babyVariant;
    Variant variant = getVariant();
    Variant mateVariant = mate.getVariant();
    if (variant == mateVariant && this.random.nextInt(1024) == 0) {
      babyVariant = (variant == Variant.BROWN) ? Variant.RED : Variant.BROWN;
    } else {
      babyVariant = this.random.nextBoolean() ? variant : mateVariant;
    } 
    return babyVariant;
  }
  
  public enum Variant implements StringRepresentable {
    RED("red", 0, Blocks.RED_MUSHROOM.defaultBlockState()),
    BROWN("brown", 1, Blocks.BROWN_MUSHROOM.defaultBlockState());
    
    public static final Variant DEFAULT = RED;
    
    public static final Codec<Variant> CODEC = StringRepresentable.fromEnum(Variant::values);
    
    private static final IntFunction<Variant> BY_ID = ByIdMap.continuous(Variant::id, values(), ByIdMap.OutOfBoundsStrategy.CLAMP);
    
    public static final StreamCodec<ByteBuf, Variant> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, Variant::id);
    
    private final String type;
    
    private final int id;
    
    private final BlockState blockState;
    
    Variant(String type, int id, BlockState blockState) {
      this.type = type;
      this.id = id;
      this.blockState = blockState;
    }
    
    public BlockState getBlockState() {
      return this.blockState;
    }
    
    public String getSerializedName() {
      return this.type;
    }
    
    private int id() {
      return this.id;
    }
    
    private static Variant byId(int id) {
      return BY_ID.apply(id);
    }
  }
}
