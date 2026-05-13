package net.minecraft.commands.arguments.coordinates;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumSet;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;

public class SwizzleArgument implements ArgumentType<EnumSet<Direction.Axis>> {
  private static final Collection<String> EXAMPLES = Arrays.asList("xyz", "x");
  
  private static final SimpleCommandExceptionType ERROR_INVALID = new SimpleCommandExceptionType(Component.translatable("arguments.swizzle.invalid"));
  
  public static SwizzleArgument swizzle() {
    return new SwizzleArgument();
  }
  
  public static EnumSet<Direction.Axis> getSwizzle(CommandContext<CommandSourceStack> context, String name) {
    return (EnumSet<Direction.Axis>)context.getArgument(name, EnumSet.class);
  }
  
  public EnumSet<Direction.Axis> parse(StringReader reader) throws CommandSyntaxException {
    assert false : "Decompilation failed at line #31 -> offsets [0]";
    assert false : "Decompilation failed at line #33 -> offsets [6]";
    assert false : "Decompilation failed at line #34 -> offsets [22]";
    assert false : "Decompilation failed at line #36 -> offsets [27]";
    assert false : "Decompilation failed at line #37 -> offsets [56]";
    assert false : "Decompilation failed at line #38 -> offsets [62]";
    assert false : "Decompilation failed at line #39 -> offsets [68]";
    assert false : "Decompilation failed at line #40 -> offsets [74]";
    assert false : "Decompilation failed at line #41 -> offsets [82]";
    assert false : "Decompilation failed at line #43 -> offsets [84]";
    assert false : "Decompilation failed at line #44 -> offsets [93]";
    assert false : "Decompilation failed at line #46 -> offsets [101]";
    assert false : "Decompilation failed at line #47 -> offsets [108]";
    assert false : "Decompilation failed at line #49 -> offsets [111]";
  }
  
  public Collection<String> getExamples() {
    return EXAMPLES;
  }
}
