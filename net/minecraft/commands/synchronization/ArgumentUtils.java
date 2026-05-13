package net.minecraft.commands.synchronization;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import org.slf4j.Logger;

public class ArgumentUtils {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final byte NUMBER_FLAG_MIN = 1;
  
  private static final byte NUMBER_FLAG_MAX = 2;
  
  public static int createNumberFlags(boolean hasMin, boolean hasMax) {
    int result = 0;
    if (hasMin)
      result |= 0x1; 
    if (hasMax)
      result |= 0x2; 
    return result;
  }
  
  public static boolean numberHasMin(byte flags) {
    return ((flags & 0x1) != 0);
  }
  
  public static boolean numberHasMax(byte flags) {
    return ((flags & 0x2) != 0);
  }
  
  private static <A extends ArgumentType<?>, T extends ArgumentTypeInfo.Template<A>> void serializeArgumentCap(JsonObject result, ArgumentTypeInfo<A, T> info, ArgumentTypeInfo.Template<A> argumentType) {
    info.serializeToJson((T)argumentType, result);
  }
  
  private static <T extends ArgumentType<?>> void serializeArgumentToJson(JsonObject result, T argument) {
    ArgumentTypeInfo.Template<T> template = ArgumentTypeInfos.unpack(argument);
    result.addProperty("type", "argument");
    result.addProperty("parser", String.valueOf(BuiltInRegistries.COMMAND_ARGUMENT_TYPE.getKey(template.type())));
    JsonObject type = new JsonObject();
    serializeArgumentCap(type, (ArgumentTypeInfo)template.type(), (ArgumentTypeInfo.Template)template);
    if (!type.isEmpty())
      result.add("properties", (JsonElement)type); 
  }
  
  public static <S> JsonObject serializeNodeToJson(CommandDispatcher<S> dispatcher, CommandNode<S> node) {
    assert false : "Decompilation failed at line #68 -> offsets [0]";
    assert false : "Decompilation failed at line #70 -> offsets [8]";
    assert false : "Decompilation failed at line #71 -> offsets [52]";
    assert false : "Decompilation failed at line #72 -> offsets [69]";
    assert false : "Decompilation failed at line #73 -> offsets [86]";
    assert false : "Decompilation failed at line #74 -> offsets [92]";
    assert false : "Decompilation failed at line #76 -> offsets [104]";
    assert false : "Decompilation failed at line #77 -> offsets [119]";
    assert false : "Decompilation failed at line #81 -> offsets [127]";
    assert false : "Decompilation failed at line #82 -> offsets [132]";
    assert false : "Decompilation failed at line #83 -> offsets [141]";
    assert false : "Decompilation failed at line #84 -> offsets [150]";
    assert false : "Decompilation failed at line #85 -> offsets [180]";
    assert false : "Decompilation failed at line #86 -> offsets [196]";
    assert false : "Decompilation failed at line #87 -> offsets [199]";
    assert false : "Decompilation failed at line #90 -> offsets [207]";
    assert false : "Decompilation failed at line #91 -> offsets [214]";
    assert false : "Decompilation failed at line #94 -> offsets [224]";
    assert false : "Decompilation failed at line #95 -> offsets [245]";
    assert false : "Decompilation failed at line #96 -> offsets [266]";
    assert false : "Decompilation failed at line #97 -> offsets [276]";
    assert false : "Decompilation failed at line #100 -> offsets [284]";
    assert false : "Decompilation failed at line #101 -> offsets [291]";
    assert false : "Decompilation failed at line #102 -> offsets [301]";
    assert false : "Decompilation failed at line #103 -> offsets [311]";
    assert false : "Decompilation failed at line #104 -> offsets [320]";
    assert false : "Decompilation failed at line #105 -> offsets [351]";
    assert false : "Decompilation failed at line #106 -> offsets [358]";
    assert false : "Decompilation failed at line #107 -> offsets [361]";
    assert false : "Decompilation failed at line #111 -> offsets [369]";
  }
  
  public static <T> Set<ArgumentType<?>> findUsedArgumentTypes(CommandNode<T> node) {
    ReferenceOpenHashSet referenceOpenHashSet = new ReferenceOpenHashSet();
    Set<ArgumentType<?>> result = new HashSet<>();
    findUsedArgumentTypes(node, result, (Set<CommandNode<T>>)referenceOpenHashSet);
    return result;
  }
  
  private static <T> void findUsedArgumentTypes(CommandNode<T> node, Set<ArgumentType<?>> output, Set<CommandNode<T>> visitedNodes) {
    if (!visitedNodes.add(node))
      return; 
    if (node instanceof ArgumentCommandNode) {
      ArgumentCommandNode<T, ?> arg = (ArgumentCommandNode)node;
      output.add(arg.getType());
    } 
    node.getChildren().forEach(child -> findUsedArgumentTypes(child, output, visitedNodes));
    CommandNode<T> redirect = node.getRedirect();
    if (redirect != null)
      findUsedArgumentTypes(redirect, output, visitedNodes); 
  }
}
