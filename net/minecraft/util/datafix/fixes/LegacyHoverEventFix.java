package net.minecraft.util.datafix.fixes;

import com.google.gson.JsonElement;
import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.datafixers.types.Type;
import com.mojang.datafixers.util.Either;
import com.mojang.datafixers.util.Pair;
import com.mojang.datafixers.util.Unit;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JavaOps;
import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Util;

public class LegacyHoverEventFix extends DataFix {
  public LegacyHoverEventFix(Schema outputSchema) {
    super(outputSchema, false);
  }
  
  protected TypeRewriteRule makeRule() {
    Type<? extends Pair<String, ?>> hoverEventType = getInputSchema().getType(References.TEXT_COMPONENT).findFieldType("hoverEvent");
    return createFixer(getInputSchema().getTypeRaw(References.TEXT_COMPONENT), hoverEventType);
  }
  
  private <C, H extends Pair<String, ?>> TypeRewriteRule createFixer(Type<C> rawTextComponentType, Type<H> hoverEventType) {
    Type<Pair<String, Either<Either<String, List<C>>, Pair<Either<List<C>, Unit>, Pair<Either<C, Unit>, Pair<Either<H, Unit>, Dynamic<?>>>>>>> textComponentType = DSL.named(References.TEXT_COMPONENT.typeName(), DSL.or(
          DSL.or(
            DSL.string(), 
            (Type)DSL.list(rawTextComponentType)), 
          
          DSL.and(
            DSL.optional((Type)DSL.field("extra", (Type)DSL.list(rawTextComponentType))), 
            DSL.optional((Type)DSL.field("separator", rawTextComponentType)), 
            DSL.optional((Type)DSL.field("hoverEvent", hoverEventType)), 
            DSL.remainderType())));
    if (!textComponentType.equals(getInputSchema().getType(References.TEXT_COMPONENT)))
      throw new IllegalStateException("Text component type did not match, expected " + String.valueOf(textComponentType) + " but got " + String.valueOf(getInputSchema().getType(References.TEXT_COMPONENT))); 
    return fixTypeEverywhere("LegacyHoverEventFix", textComponentType, ops -> named -> 
        named.mapSecond(simpleOrFull -> 
          simpleOrFull.mapRight(full -> 
            full.mapSecond(separatorHoverRemainder -> 
              separatorHoverRemainder.mapSecond(hoverAndRemainder -> {
                  Dynamic<?> remainder = (Dynamic)hoverAndRemainder.getSecond();
                  Optional<? extends Dynamic<?>> hoverEvent = remainder.get("hoverEvent").result();
                  if (hoverEvent.isEmpty())
                    return hoverAndRemainder; 
                  Optional<? extends Dynamic<?>> legacyHoverValue = hoverEvent.get().get("value").result();
                  if (legacyHoverValue.isEmpty())
                    return hoverAndRemainder; 
                  String hoverAction = ((Either)hoverAndRemainder.getFirst()).left()
                    .map(Pair::getFirst)
                    .orElse("");
                  Pair pair = fixHoverEvent(hoverEventType, hoverAction, hoverEvent.get());
                  return hoverAndRemainder.mapFirst(ignored -> Either.left(newHoverEvent));
                })))));
  }
  
  private <H> H fixHoverEvent(Type<H> hoverEventType, String action, Dynamic<?> oldHoverEvent) {
    if ("show_text".equals(action))
      return fixShowTextHover(hoverEventType, oldHoverEvent); 
    return createPlaceholderHover(hoverEventType, oldHoverEvent);
  }
  
  private static <H> H fixShowTextHover(Type<H> hoverEventType, Dynamic<?> oldHoverEvent) {
    Dynamic<?> newHoverEvent = oldHoverEvent.renameField("value", "contents");
    return (H)Util.readTypedOrThrow(hoverEventType, newHoverEvent).getValue();
  }
  
  private static <H> H createPlaceholderHover(Type<H> hoverEventType, Dynamic<?> oldHoverEvent) {
    JsonElement oldJson = (JsonElement)oldHoverEvent.convert((DynamicOps)JsonOps.INSTANCE).getValue();
    Dynamic<?> placeholderHoverEvent = new Dynamic((DynamicOps)JavaOps.INSTANCE, Map.of("action", "show_text", "contents", 
          
          (String)Map.of("text", "Legacy hoverEvent: " + 
            GsonHelper.toStableString(oldJson))));
    return (H)Util.readTypedOrThrow(hoverEventType, placeholderHoverEvent).getValue();
  }
}
