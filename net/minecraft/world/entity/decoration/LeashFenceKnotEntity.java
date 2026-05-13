package net.minecraft.world.entity.decoration;

import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class LeashFenceKnotEntity extends BlockAttachedEntity {
  public static final double OFFSET_Y = 0.375D;
  
  public LeashFenceKnotEntity(EntityType<? extends LeashFenceKnotEntity> type, Level level) {
    super((EntityType)type, level);
  }
  
  public LeashFenceKnotEntity(Level level, BlockPos pos) {
    super(EntityTypes.LEASH_KNOT, level, pos);
    setPos((double)pos.getX(), (double)pos.getY(), (double)pos.getZ());
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {}
  
  protected void recalculateBoundingBox() {
    setPosRaw((double)this.pos.getX() + 0.5D, (double)this.pos.getY() + 0.375D, (double)this.pos.getZ() + 0.5D);
    double halfWidth = (double)getType().getWidth() / 2.0D;
    double height = (double)getType().getHeight();
    setBoundingBox(new AABB(getX() - halfWidth, getY(), getZ() - halfWidth, getX() + halfWidth, getY() + height, getZ() + halfWidth));
  }
  
  public boolean shouldRenderAtSqrDistance(double distance) {
    return (distance < 1024.0D);
  }
  
  public void dropItem(ServerLevel level, Entity causedBy) {
    playSound(SoundEvents.LEAD_UNTIED, 1.0F, 1.0F);
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {}
  
  protected void readAdditionalSaveData(ValueInput input) {}
  
  public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
    if (level().isClientSide())
      return InteractionResult.SUCCESS; 
    if (player.getItemInHand(hand).is(Items.SHEARS)) {
      InteractionResult result = super.interact(player, hand, location);
      if (result instanceof InteractionResult.Success) {
        InteractionResult.Success success = (InteractionResult.Success)result;
        if (success.wasItemInteraction())
          return result; 
      } 
    } 
    boolean attachedMob = false;
    List<Leashable> playerLeashable = Leashable.leashableLeashedTo(player);
    for (Leashable leashable : playerLeashable) {
      if (leashable.canHaveALeashAttachedTo(this)) {
        leashable.setLeashedTo(this, true);
        attachedMob = true;
      } 
    } 
    boolean anyDropped = false;
    if (!attachedMob && !player.isSecondaryUseActive()) {
      List<Leashable> knotLeashable = Leashable.leashableLeashedTo(this);
      for (Leashable mob : knotLeashable) {
        if (mob.canHaveALeashAttachedTo(player)) {
          mob.setLeashedTo(player, true);
          anyDropped = true;
        } 
      } 
    } 
    if (attachedMob || anyDropped) {
      gameEvent(GameEvent.BLOCK_ATTACH, player);
      playSound(SoundEvents.LEAD_TIED);
      return InteractionResult.SUCCESS;
    } 
    return super.interact(player, hand, location);
  }
  
  public void notifyLeasheeRemoved(Leashable entity) {
    if (Leashable.leashableLeashedTo(this).isEmpty())
      discard(); 
  }
  
  public boolean survives() {
    return level().getBlockState(this.pos).is(BlockTags.FENCES);
  }
  
  public static LeashFenceKnotEntity getOrCreateKnot(Level level, BlockPos pos) {
    return getKnot(level, pos).orElseGet(() -> createKnot(level, pos));
  }
  
  public static Optional<LeashFenceKnotEntity> getKnot(Level level, BlockPos pos) {
    int x = pos.getX();
    int y = pos.getY();
    int z = pos.getZ();
    List<LeashFenceKnotEntity> knots = level.getEntitiesOfClass(LeashFenceKnotEntity.class, new AABB((double)x - 1.0D, (double)y - 1.0D, (double)z - 1.0D, (double)x + 1.0D, (double)y + 1.0D, (double)z + 1.0D));
    for (LeashFenceKnotEntity knot : knots) {
      if (knot.getPos().equals(pos))
        return Optional.of(knot); 
    } 
    return Optional.empty();
  }
  
  public static LeashFenceKnotEntity createKnot(Level level, BlockPos pos) {
    LeashFenceKnotEntity knot = new LeashFenceKnotEntity(level, pos);
    level.addFreshEntity(knot);
    return knot;
  }
  
  public void playPlacementSound() {
    playSound(SoundEvents.LEAD_TIED, 1.0F, 1.0F);
  }
  
  public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity serverEntity) {
    return new ClientboundAddEntityPacket(this, 0, getPos());
  }
  
  public Vec3 getRopeHoldPosition(float partialTickTime) {
    return getPosition(partialTickTime).add(0.0D, 0.2D, 0.0D);
  }
  
  public ItemStack getPickResult() {
    return new ItemStack(Items.LEAD);
  }
}
