package net.minecraft.world.entity.decoration.painting;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.PaintingVariantTags;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.variant.VariantUtils;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class Painting extends HangingEntity {
  private static final EntityDataAccessor<Holder<PaintingVariant>> DATA_PAINTING_VARIANT_ID = SynchedEntityData.defineId(Painting.class, EntityDataSerializers.PAINTING_VARIANT);
  
  public static final float DEPTH = 0.0625F;
  
  public Painting(EntityType<? extends Painting> type, Level level) {
    super((EntityType)type, level);
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_PAINTING_VARIANT_ID, VariantUtils.getAny(registryAccess(), Registries.PAINTING_VARIANT));
  }
  
  public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
    super.onSyncedDataUpdated(accessor);
    if (DATA_PAINTING_VARIANT_ID.equals(accessor))
      recalculateBoundingBox(); 
  }
  
  private void setVariant(Holder<PaintingVariant> variant) {
    this.entityData.set(DATA_PAINTING_VARIANT_ID, variant);
  }
  
  public Holder<PaintingVariant> getVariant() {
    return this.entityData.<Holder<PaintingVariant>>get(DATA_PAINTING_VARIANT_ID);
  }
  
  public <T> T get(DataComponentType<? extends T> type) {
    if (type == DataComponents.PAINTING_VARIANT)
      return castComponentValue(type, getVariant()); 
    return super.get(type);
  }
  
  protected void applyImplicitComponents(DataComponentGetter components) {
    applyImplicitComponentIfPresent(components, DataComponents.PAINTING_VARIANT);
    super.applyImplicitComponents(components);
  }
  
  protected <T> boolean applyImplicitComponent(DataComponentType<T> type, T value) {
    if (type == DataComponents.PAINTING_VARIANT) {
      setVariant(Painting.<Holder<PaintingVariant>>castComponentValue(DataComponents.PAINTING_VARIANT, value));
      return true;
    } 
    return super.applyImplicitComponent(type, value);
  }
  
  public static Optional<Painting> create(Level level, BlockPos pos, Direction direction) {
    Painting candidate = new Painting(level, pos);
    List<Holder<PaintingVariant>> potentialVariants = new ArrayList<>();
    Objects.requireNonNull(potentialVariants);
    level.registryAccess().<PaintingVariant>lookupOrThrow(Registries.PAINTING_VARIANT).getTagOrEmpty(PaintingVariantTags.PLACEABLE).forEach(potentialVariants::add);
    if (potentialVariants.isEmpty())
      return Optional.empty(); 
    candidate.setDirection(direction);
    potentialVariants.removeIf(variant -> {
          candidate.setVariant(variant);
          return !candidate.survives();
        });
    if (potentialVariants.isEmpty())
      return Optional.empty(); 
    int largestPaintingAreaSize = potentialVariants.stream()
      .mapToInt(Painting::variantArea)
      .max().orElse(0);
    potentialVariants.removeIf(variant -> (variantArea(variant) < largestPaintingAreaSize));
    Optional<Holder<PaintingVariant>> selectedVariant = Util.getRandomSafe(potentialVariants, candidate.random);
    if (selectedVariant.isEmpty())
      return Optional.empty(); 
    candidate.setVariant(selectedVariant.get());
    candidate.setDirection(direction);
    return Optional.of(candidate);
  }
  
  private static int variantArea(Holder<PaintingVariant> variant) {
    return variant.value().area();
  }
  
  private Painting(Level level, BlockPos blockPos) {
    super(EntityTypes.PAINTING, level, blockPos);
  }
  
  public Painting(Level level, BlockPos blockPos, Direction direction, Holder<PaintingVariant> variant) {
    this(level, blockPos);
    setVariant(variant);
    setDirection(direction);
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    output.store("facing", Direction.LEGACY_ID_CODEC_2D, getDirection());
    super.addAdditionalSaveData(output);
    VariantUtils.writeVariant(output, getVariant());
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    Direction direction = input.<Direction>read("facing", Direction.LEGACY_ID_CODEC_2D).orElse(Direction.SOUTH);
    super.readAdditionalSaveData(input);
    setDirection(direction);
    VariantUtils.<PaintingVariant>readVariant(input, Registries.PAINTING_VARIANT).ifPresent(this::setVariant);
  }
  
  protected AABB calculateBoundingBox(BlockPos pos, Direction direction) {
    float shiftToBlockWall = 0.46875F;
    Vec3 attachedToWall = Vec3.atCenterOf(pos).relative(direction, -0.46875D);
    PaintingVariant variant = getVariant().value();
    double horizontalOffset = offsetForPaintingSize(variant.width());
    double verticalOffset = offsetForPaintingSize(variant.height());
    Direction left = direction.getCounterClockWise();
    Vec3 position = attachedToWall.relative(left, horizontalOffset).relative(Direction.UP, verticalOffset);
    Direction.Axis axis = direction.getAxis();
    double xSize = (axis == Direction.Axis.X) ? 0.0625D : (double)variant.width();
    double ySize = (double)variant.height();
    double zSize = (axis == Direction.Axis.Z) ? 0.0625D : (double)variant.width();
    return AABB.ofSize(position, xSize, ySize, zSize);
  }
  
  private double offsetForPaintingSize(int size) {
    return (size % 2 == 0) ? 0.5D : 0.0D;
  }
  
  public void dropItem(ServerLevel level, Entity causedBy) {
    if (!level.getGameRules().get(GameRules.ENTITY_DROPS))
      return; 
    playSound(SoundEvents.PAINTING_BREAK, 1.0F, 1.0F);
    if (causedBy instanceof Player) {
      Player player = (Player)causedBy;
      if (player.hasInfiniteMaterials())
        return; 
    } 
    spawnAtLocation(level, Items.PAINTING);
  }
  
  public void playPlacementSound() {
    playSound(SoundEvents.PAINTING_PLACE, 1.0F, 1.0F);
  }
  
  public void snapTo(double x, double y, double z, float yRot, float xRot) {
    setPos(x, y, z);
  }
  
  public Vec3 trackingPosition() {
    return Vec3.atLowerCornerOf(this.pos);
  }
  
  public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity serverEntity) {
    return new ClientboundAddEntityPacket(this, getDirection().get3DDataValue(), getPos());
  }
  
  public void recreateFromPacket(ClientboundAddEntityPacket packet) {
    super.recreateFromPacket(packet);
    setDirection(Direction.from3DDataValue(packet.getData()));
  }
  
  public ItemStack getPickResult() {
    return new ItemStack(Items.PAINTING);
  }
}
