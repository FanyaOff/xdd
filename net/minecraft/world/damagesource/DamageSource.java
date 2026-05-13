package net.minecraft.world.damagesource;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public class DamageSource {
  private final Holder<DamageType> type;
  
  private final Entity causingEntity;
  
  private final Entity directEntity;
  
  private final Vec3 damageSourcePosition;
  
  public String toString() {
    return "DamageSource (" + type().msgId() + ")";
  }
  
  public float getFoodExhaustion() {
    return type().exhaustion();
  }
  
  public boolean isDirect() {
    return (this.causingEntity == this.directEntity);
  }
  
  private DamageSource(Holder<DamageType> type, Entity directEntity, Entity causingEntity, Vec3 damageSourcePosition) {
    this.type = type;
    this.causingEntity = causingEntity;
    this.directEntity = directEntity;
    this.damageSourcePosition = damageSourcePosition;
  }
  
  public DamageSource(Holder<DamageType> type, Entity directEntity, Entity causingEntity) {
    this(type, directEntity, causingEntity, null);
  }
  
  public DamageSource(Holder<DamageType> type, Vec3 damageSourcePosition) {
    this(type, null, null, damageSourcePosition);
  }
  
  public DamageSource(Holder<DamageType> type, Entity causingEntity) {
    this(type, causingEntity, causingEntity);
  }
  
  public DamageSource(Holder<DamageType> type) {
    this(type, null, null, null);
  }
  
  public Entity getDirectEntity() {
    return this.directEntity;
  }
  
  public Entity getEntity() {
    return this.causingEntity;
  }
  
  public ItemStack getWeaponItem() {
    return (this.directEntity != null) ? this.directEntity.getWeaponItem() : null;
  }
  
  public Component getLocalizedDeathMessage(LivingEntity victim) {
    String deathMsg = "death.attack." + type().msgId();
    if (this.causingEntity != null || this.directEntity != null) {
      Component name = (this.causingEntity == null) ? this.directEntity.getDisplayName() : this.causingEntity.getDisplayName();
      Entity entity = this.causingEntity;
      LivingEntity livingEntity = (LivingEntity)entity;
      ItemStack held = (entity instanceof LivingEntity) ? livingEntity.getMainHandItem() : ItemStack.EMPTY;
      if (!held.isEmpty() && held.has(DataComponents.CUSTOM_NAME))
        return Component.translatable(deathMsg + ".item", new Object[] { victim.getDisplayName(), name, held.getDisplayName() }); 
      return Component.translatable(deathMsg, new Object[] { victim.getDisplayName(), name });
    } 
    LivingEntity source = victim.getKillCredit();
    String playerMsg = deathMsg + ".player";
    if (source != null)
      return Component.translatable(playerMsg, new Object[] { victim.getDisplayName(), source.getDisplayName() }); 
    return Component.translatable(deathMsg, new Object[] { victim.getDisplayName() });
  }
  
  public String getMsgId() {
    return type().msgId();
  }
  
  public boolean scalesWithDifficulty() {
    switch (type().scaling()) {
      default:
        throw new MatchException(null, null);
      case NEVER:
      
      case WHEN_CAUSED_BY_LIVING_NON_PLAYER:
        return (this.causingEntity instanceof LivingEntity && !(this.causingEntity instanceof Player));
      case ALWAYS:
        break;
    } 
    return true;
  }
  
  public boolean isCreativePlayer() {
    Entity entity = getEntity();
    if (entity instanceof Player) {
      Player player = (Player)entity;
      if ((player.getAbilities()).instabuild)
        return true; 
    } 
    return false;
  }
  
  public Vec3 getSourcePosition() {
    if (this.damageSourcePosition != null)
      return this.damageSourcePosition; 
    if (this.directEntity != null)
      return this.directEntity.position(); 
    return null;
  }
  
  public Vec3 sourcePositionRaw() {
    return this.damageSourcePosition;
  }
  
  public boolean is(TagKey<DamageType> tag) {
    return this.type.is(tag);
  }
  
  public boolean is(ResourceKey<DamageType> typeKey) {
    return this.type.is(typeKey);
  }
  
  public DamageType type() {
    return this.type.value();
  }
  
  public Holder<DamageType> typeHolder() {
    return this.type;
  }
}
