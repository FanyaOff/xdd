package net.minecraft.commands.synchronization.brigadier;

import com.google.gson.JsonObject;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.synchronization.ArgumentTypeInfo;
import net.minecraft.network.FriendlyByteBuf;

public class StringArgumentSerializer implements ArgumentTypeInfo<StringArgumentType, StringArgumentSerializer.Template> {
  public final class Template implements ArgumentTypeInfo.Template<StringArgumentType> {
    private final StringArgumentType.StringType type;
    
    public Template(StringArgumentType.StringType type) {
      this.type = type;
    }
    
    public StringArgumentType instantiate(CommandBuildContext context) {
      switch (this.type) {
        default:
          throw new MatchException(null, null);
        case SINGLE_WORD:
        
        case QUOTABLE_PHRASE:
        
        case GREEDY_PHRASE:
          break;
      } 
      return 

        
        StringArgumentType.greedyString();
    }
    
    public ArgumentTypeInfo<StringArgumentType, ?> type() {
      return StringArgumentSerializer.this;
    }
  }
  
  public void serializeToNetwork(Template template, FriendlyByteBuf out) {
    out.writeEnum((Enum<?>)template.type);
  }
  
  public Template deserializeFromNetwork(FriendlyByteBuf in) {
    StringArgumentType.StringType type = in.<StringArgumentType.StringType>readEnum(StringArgumentType.StringType.class);
    return new Template(type);
  }
  
  public void serializeToJson(Template template, JsonObject out) {
    switch (template.type) {
      default:
        throw new MatchException(null, null);
      case SINGLE_WORD:
      
      case QUOTABLE_PHRASE:
      
      case GREEDY_PHRASE:
        break;
    } 
    out.addProperty("type", 

        
        "greedy");
  }
  
  public Template unpack(StringArgumentType argument) {
    return new Template(argument.getType());
  }
}
