package net.minecraft.client.multiplayer.chat;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import java.util.function.Supplier;
import net.minecraft.util.StringRepresentable;

public interface LoggedChatEvent {
  public static final Codec<LoggedChatEvent> CODEC = StringRepresentable.fromEnum(Type::values).dispatch(LoggedChatEvent::type, Type::codec);
  
  Type type();
  
  public enum Type implements StringRepresentable {
    PLAYER("player", () -> LoggedChatMessage.Player.CODEC),
    SYSTEM("system", () -> LoggedChatMessage.System.CODEC);
    
    private final String serializedName;
    
    private final Supplier<MapCodec<? extends LoggedChatEvent>> codec;
    
    Type(String serializedName, Supplier<MapCodec<? extends LoggedChatEvent>> codec) {
      this.serializedName = serializedName;
      this.codec = codec;
    }
    
    private MapCodec<? extends LoggedChatEvent> codec() {
      return this.codec.get();
    }
    
    public String getSerializedName() {
      return this.serializedName;
    }
  }
}
