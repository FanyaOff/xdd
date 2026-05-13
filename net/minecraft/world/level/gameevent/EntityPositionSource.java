package net.minecraft.world.level.gameevent;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class EntityPositionSource implements PositionSource {
  public static final MapCodec<EntityPositionSource> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        UUIDUtil.CODEC.fieldOf("source_entity").forGetter(EntityPositionSource::getUuid), (App)
        Codec.FLOAT.optionalFieldOf("y_offset", Float.valueOf(0.0F)).forGetter(o -> o.yOffset))
      .apply((Applicative)i, (uuid, offset) -> new EntityPositionSource(Either.right(Either.left(uuid)), offset)));
  
  public static final StreamCodec<ByteBuf, EntityPositionSource> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, EntityPositionSource::getId, ByteBufCodecs.FLOAT, o -> 
      
      o.yOffset, (id, offset) -> 
      new EntityPositionSource(Either.right(Either.right(id)), offset));
  
  private Either<Entity, Either<UUID, Integer>> entityOrUuidOrId;
  
  private final float yOffset;
  
  public EntityPositionSource(Entity entity, float yOffset) {
    this(Either.left(entity), yOffset);
  }
  
  private EntityPositionSource(Either<Entity, Either<UUID, Integer>> entityOrUuidOrId, float yOffset) {
    this.entityOrUuidOrId = entityOrUuidOrId;
    this.yOffset = yOffset;
  }
  
  public Optional<Vec3> getPosition(Level level) {
    if (this.entityOrUuidOrId.left().isEmpty())
      resolveEntity(level); 
    return this.entityOrUuidOrId.left().map(entity -> entity.position().add(0.0D, (double)this.yOffset, 0.0D));
  }
  
  private void resolveEntity(Level level) {
    ((Optional)this.entityOrUuidOrId.map(Optional::of, uuidOrId -> {
          Objects.requireNonNull(level);
          return Optional.ofNullable((Entity)uuidOrId.map(uuid -> {
                  ServerLevel serverLevel = (ServerLevel)level;
                  return (level instanceof ServerLevel) ? serverLevel.getEntity(uuid) : null;
                }, level::getEntity));
        })).ifPresent(entity -> this.entityOrUuidOrId = Either.left(entity));
  }
  
  public UUID getUuid() {
    return (UUID)this.entityOrUuidOrId.map(Entity::getUUID, uuidOrId -> 
        
        uuidOrId.map(
          Function.identity(), id -> {
            throw new RuntimeException("Unable to get entityId from uuid");
          }));
  }
  
  private int getId() {
    return (Integer)this.entityOrUuidOrId.map(Entity::getId, uuidOrId -> 
        
        uuidOrId.map(uuid -> {
            throw new IllegalStateException("Unable to get entityId from uuid");
          }, Function.identity()));
  }
  
  public PositionSourceType<EntityPositionSource> getType() {
    return PositionSourceType.ENTITY;
  }
  
  public static class Type implements PositionSourceType<EntityPositionSource> {
    public MapCodec<EntityPositionSource> codec() {
      return EntityPositionSource.CODEC;
    }
    
    public StreamCodec<ByteBuf, EntityPositionSource> streamCodec() {
      return EntityPositionSource.STREAM_CODEC;
    }
  }
}
