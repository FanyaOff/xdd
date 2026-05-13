package net.minecraft.commands.synchronization.brigadier;

import com.google.gson.JsonObject;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.synchronization.ArgumentTypeInfo;
import net.minecraft.commands.synchronization.ArgumentUtils;
import net.minecraft.network.FriendlyByteBuf;

public class IntegerArgumentInfo implements ArgumentTypeInfo<IntegerArgumentType, IntegerArgumentInfo.Template> {
  public final class Template implements ArgumentTypeInfo.Template<IntegerArgumentType> {
    private final int min;
    
    private final int max;
    
    private Template(int min, int max) {
      this.min = min;
      this.max = max;
    }
    
    public IntegerArgumentType instantiate(CommandBuildContext context) {
      return IntegerArgumentType.integer(this.min, this.max);
    }
    
    public ArgumentTypeInfo<IntegerArgumentType, ?> type() {
      return IntegerArgumentInfo.this;
    }
  }
  
  public void serializeToNetwork(Template template, FriendlyByteBuf out) {
    boolean hasMin = (template.min != Integer.MIN_VALUE);
    boolean hasMax = (template.max != Integer.MAX_VALUE);
    out.writeByte(ArgumentUtils.createNumberFlags(hasMin, hasMax));
    if (hasMin)
      out.writeInt(template.min); 
    if (hasMax)
      out.writeInt(template.max); 
  }
  
  public Template deserializeFromNetwork(FriendlyByteBuf in) {
    byte flags = in.readByte();
    int min = ArgumentUtils.numberHasMin(flags) ? in.readInt() : Integer.MIN_VALUE;
    int max = ArgumentUtils.numberHasMax(flags) ? in.readInt() : Integer.MAX_VALUE;
    return new Template(min, max);
  }
  
  public void serializeToJson(Template template, JsonObject out) {
    if (template.min != Integer.MIN_VALUE)
      out.addProperty("min", Integer.valueOf(template.min)); 
    if (template.max != Integer.MAX_VALUE)
      out.addProperty("max", Integer.valueOf(template.max)); 
  }
  
  public Template unpack(IntegerArgumentType argument) {
    return new Template(argument.getMinimum(), argument.getMaximum());
  }
}
