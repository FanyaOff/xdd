package net.minecraft.commands.synchronization.brigadier;

import com.google.gson.JsonObject;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.synchronization.ArgumentTypeInfo;
import net.minecraft.commands.synchronization.ArgumentUtils;
import net.minecraft.network.FriendlyByteBuf;

public class DoubleArgumentInfo implements ArgumentTypeInfo<DoubleArgumentType, DoubleArgumentInfo.Template> {
  public final class Template implements ArgumentTypeInfo.Template<DoubleArgumentType> {
    private final double min;
    
    private final double max;
    
    private Template(double min, double max) {
      this.min = min;
      this.max = max;
    }
    
    public DoubleArgumentType instantiate(CommandBuildContext context) {
      return DoubleArgumentType.doubleArg(this.min, this.max);
    }
    
    public ArgumentTypeInfo<DoubleArgumentType, ?> type() {
      return DoubleArgumentInfo.this;
    }
  }
  
  public void serializeToNetwork(Template template, FriendlyByteBuf out) {
    boolean hasMin = (template.min != -1.7976931348623157E308D);
    boolean hasMax = (template.max != Double.MAX_VALUE);
    out.writeByte(ArgumentUtils.createNumberFlags(hasMin, hasMax));
    if (hasMin)
      out.writeDouble(template.min); 
    if (hasMax)
      out.writeDouble(template.max); 
  }
  
  public Template deserializeFromNetwork(FriendlyByteBuf in) {
    byte flags = in.readByte();
    double min = ArgumentUtils.numberHasMin(flags) ? in.readDouble() : -1.7976931348623157E308D;
    double max = ArgumentUtils.numberHasMax(flags) ? in.readDouble() : Double.MAX_VALUE;
    return new Template(min, max);
  }
  
  public void serializeToJson(Template template, JsonObject out) {
    if (template.min != -1.7976931348623157E308D)
      out.addProperty("min", Double.valueOf(template.min)); 
    if (template.max != Double.MAX_VALUE)
      out.addProperty("max", Double.valueOf(template.max)); 
  }
  
  public Template unpack(DoubleArgumentType argument) {
    return new Template(argument.getMinimum(), argument.getMaximum());
  }
}
