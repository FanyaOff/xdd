package net.minecraft.world.entity;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.players.OldUsersConverter;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.UUIDLookup;
import net.minecraft.world.level.entity.UniquelyIdentifyable;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Contract;

public final class EntityReference<StoredEntityType extends UniquelyIdentifyable> {
  private static final Codec<? extends EntityReference<?>> CODEC = UUIDUtil.CODEC.xmap(EntityReference::new, EntityReference::getUUID);
  
  private static final StreamCodec<ByteBuf, ? extends EntityReference<?>> STREAM_CODEC = UUIDUtil.STREAM_CODEC.map(EntityReference::new, EntityReference::getUUID);
  
  private Either<UUID, StoredEntityType> entity;
  
  public static <Type extends UniquelyIdentifyable> Codec<EntityReference<Type>> codec() {
    return (Codec)CODEC;
  }
  
  public static <Type extends UniquelyIdentifyable> StreamCodec<ByteBuf, EntityReference<Type>> streamCodec() {
    return (StreamCodec)STREAM_CODEC;
  }
  
  private EntityReference(StoredEntityType entity) {
    this.entity = Either.right(entity);
  }
  
  private EntityReference(UUID uuid) {
    this.entity = Either.left(uuid);
  }
  
  @Contract("!null -> !null; null -> null")
  public static <T extends UniquelyIdentifyable> EntityReference<T> of(T entity) {
    return (entity != null) ? new EntityReference<>(entity) : null;
  }
  
  public static <T extends UniquelyIdentifyable> EntityReference<T> of(UUID uuid) {
    return new EntityReference<>(uuid);
  }
  
  public UUID getUUID() {
    return (UUID)this.entity.map(uuid -> uuid, UniquelyIdentifyable::getUUID);
  }
  
  public StoredEntityType getEntity(UUIDLookup<? extends UniquelyIdentifyable> lookup, Class<StoredEntityType> clazz) {
    Optional<StoredEntityType> stored = this.entity.right();
    if (stored.isPresent()) {
      StoredEntityType storedEntity = stored.get();
      if (storedEntity.isRemoved()) {
        this.entity = Either.left(storedEntity.getUUID());
      } else {
        return storedEntity;
      } 
    } 
    Optional<UUID> uuid = this.entity.left();
    if (uuid.isPresent()) {
      StoredEntityType resolved = resolve(lookup.lookup(uuid.get()), clazz);
      if (resolved != null && !resolved.isRemoved()) {
        this.entity = Either.right(resolved);
        return resolved;
      } 
    } 
    return null;
  }
  
  public StoredEntityType getEntity(Level level, Class<StoredEntityType> clazz) {
    if (Player.class.isAssignableFrom(clazz)) {
      Objects.requireNonNull(level);
      return getEntity(level::getPlayerInAnyDimension, clazz);
    } 
    Objects.requireNonNull(level);
    return getEntity(level::getEntityInAnyDimension, clazz);
  }
  
  private StoredEntityType resolve(UniquelyIdentifyable entity, Class<StoredEntityType> clazz) {
    if (entity != null && clazz.isAssignableFrom(entity.getClass()))
      return clazz.cast(entity); 
    return null;
  }
  
  public boolean matches(StoredEntityType entity) {
    return getUUID().equals(entity.getUUID());
  }
  
  public void store(ValueOutput output, String key) {
    output.store(key, UUIDUtil.CODEC, getUUID());
  }
  
  public static void store(EntityReference<?> reference, ValueOutput output, String key) {
    if (reference != null)
      reference.store(output, key); 
  }
  
  public static <StoredEntityType extends UniquelyIdentifyable> StoredEntityType get(EntityReference<StoredEntityType> reference, Level level, Class<StoredEntityType> clazz) {
    return (reference != null) ? reference.getEntity(level, clazz) : null;
  }
  
  public static Entity getEntity(EntityReference<Entity> reference, Level level) {
    return EntityReference.<Entity>get(reference, level, Entity.class);
  }
  
  public static LivingEntity getLivingEntity(EntityReference<LivingEntity> reference, Level level) {
    return EntityReference.<LivingEntity>get(reference, level, LivingEntity.class);
  }
  
  public static Player getPlayer(EntityReference<Player> reference, Level level) {
    return EntityReference.<Player>get(reference, level, Player.class);
  }
  
  public static <StoredEntityType extends UniquelyIdentifyable> EntityReference<StoredEntityType> read(ValueInput input, String key) {
    return input.<EntityReference<StoredEntityType>>read(key, codec()).orElse(null);
  }
  
  public static <StoredEntityType extends UniquelyIdentifyable> EntityReference<StoredEntityType> readWithOldOwnerConversion(ValueInput input, String key, Level level) {
    Optional<UUID> uuid = input.read(key, UUIDUtil.CODEC);
    if (uuid.isPresent())
      return of(uuid.get()); 
    return input.getString(key)
      .map(oldName -> OldUsersConverter.convertMobOwnerIfNecessary(level.getServer(), oldName))
      .map(EntityReference::new)
      .orElse(null);
  }
  
  public boolean equals(Object obj) {
    if (obj == this)
      return true; 
    if (obj instanceof EntityReference) {
      EntityReference<?> reference = (EntityReference)obj;
      if (getUUID().equals(reference.getUUID()))
        return true; 
    } 
    return false;
  }
  
  public int hashCode() {
    return getUUID().hashCode();
  }
}
