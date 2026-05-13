package net.minecraft.world.scores;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.Collection;
import java.util.Optional;
import java.util.function.IntFunction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

public abstract class Team {
  public boolean isAlliedTo(Team other) {
    if (other == null)
      return false; 
    if (this == other)
      return true; 
    return false;
  }
  
  public abstract String getName();
  
  public abstract MutableComponent getFormattedName(Component paramComponent);
  
  public abstract boolean canSeeFriendlyInvisibles();
  
  public abstract boolean isAllowFriendlyFire();
  
  public abstract Visibility getNameTagVisibility();
  
  public abstract Optional<TeamColor> getColor();
  
  public abstract Collection<String> getPlayers();
  
  public abstract Visibility getDeathMessageVisibility();
  
  public abstract CollisionRule getCollisionRule();
  
  public enum Visibility implements StringRepresentable {
    ALWAYS("always", 0),
    NEVER("never", 1),
    HIDE_FOR_OTHER_TEAMS("hideForOtherTeams", 2),
    HIDE_FOR_OWN_TEAM("hideForOwnTeam", 3);
    
    public static final Codec<Visibility> CODEC = StringRepresentable.fromEnum(Visibility::values);
    
    private static final IntFunction<Visibility> BY_ID = ByIdMap.continuous(v -> v.id, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    
    public static final StreamCodec<ByteBuf, Visibility> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, v -> v.id);
    
    public final String name;
    
    public final int id;
    
    Visibility(String name, int id) {
      this.name = name;
      this.id = id;
    }
    
    public Component getDisplayName() {
      return Component.translatable("team.visibility." + this.name);
    }
    
    public String getSerializedName() {
      return this.name;
    }
  }
  
  public enum CollisionRule implements StringRepresentable {
    ALWAYS("always", 0),
    NEVER("never", 1),
    PUSH_OTHER_TEAMS("pushOtherTeams", 2),
    PUSH_OWN_TEAM("pushOwnTeam", 3);
    
    public static final Codec<CollisionRule> CODEC = StringRepresentable.fromEnum(CollisionRule::values);
    
    private static final IntFunction<CollisionRule> BY_ID = ByIdMap.continuous(r -> r.id, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    
    public static final StreamCodec<ByteBuf, CollisionRule> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, r -> r.id);
    
    public final String name;
    
    public final int id;
    
    CollisionRule(String name, int id) {
      this.name = name;
      this.id = id;
    }
    
    public Component getDisplayName() {
      return Component.translatable("team.collision." + this.name);
    }
    
    public String getSerializedName() {
      return this.name;
    }
  }
}
