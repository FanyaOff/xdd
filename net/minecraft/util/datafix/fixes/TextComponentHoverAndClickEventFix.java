package net.minecraft.util.datafix.fixes;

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
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.util.Util;
import net.minecraft.util.datafix.ExtraDataFixUtils;

public class TextComponentHoverAndClickEventFix extends DataFix {
  public TextComponentHoverAndClickEventFix(Schema outputSchema) {
    super(outputSchema, true);
  }
  
  protected TypeRewriteRule makeRule() {
    Type<? extends Pair<String, ?>> hoverEventType = getInputSchema().getType(References.TEXT_COMPONENT).findFieldType("hoverEvent");
    return createFixer(getInputSchema().getTypeRaw(References.TEXT_COMPONENT), getOutputSchema().getType(References.TEXT_COMPONENT), hoverEventType);
  }
  
  private <C1, C2, H extends Pair<String, ?>> TypeRewriteRule createFixer(Type<C1> oldRawTextComponentType, Type<C2> newTextComponentType, Type<H> hoverEventType) {
    Type<Pair<String, Either<Either<String, List<C1>>, Pair<Either<List<C1>, Unit>, Pair<Either<C1, Unit>, Pair<Either<H, Unit>, Dynamic<?>>>>>>> oldTextComponentType = DSL.named(References.TEXT_COMPONENT.typeName(), DSL.or(
          DSL.or(
            DSL.string(), 
            (Type)DSL.list(oldRawTextComponentType)), 
          
          DSL.and(
            DSL.optional((Type)DSL.field("extra", (Type)DSL.list(oldRawTextComponentType))), 
            DSL.optional((Type)DSL.field("separator", oldRawTextComponentType)), 
            DSL.optional((Type)DSL.field("hoverEvent", hoverEventType)), 
            DSL.remainderType())));
    if (!oldTextComponentType.equals(getInputSchema().getType(References.TEXT_COMPONENT)))
      throw new IllegalStateException("Text component type did not match, expected " + String.valueOf(oldTextComponentType) + " but got " + String.valueOf(getInputSchema().getType(References.TEXT_COMPONENT))); 
    Type<?> patchedInputType = ExtraDataFixUtils.patchSubType(oldTextComponentType, oldTextComponentType, newTextComponentType);
    return fixTypeEverywhere("TextComponentHoverAndClickEventFix", oldTextComponentType, newTextComponentType, ops -> textComponent -> {
          boolean hasHoverOrClick = (Boolean)((Either)textComponent.getSecond()).map(simple -> 
              false, full -> {
                Pair<Either<H, Unit>, Dynamic<?>> hoverAndRemainder = (Pair<Either<H, Unit>, Dynamic<?>>)((Pair)full.getSecond()).getSecond();
                boolean hasHover = ((Either)hoverAndRemainder.getFirst()).left().isPresent();
                boolean hasClick = ((Dynamic)hoverAndRemainder.getSecond()).get("clickEvent").result().isPresent();
                return (hasHover || hasClick);
              });
          if (!hasHoverOrClick)
            return textComponent; 
          return Util.writeAndReadTypedOrThrow(
              ExtraDataFixUtils.cast(patchedInputType, textComponent, ops), newTextComponentType, TextComponentHoverAndClickEventFix::fixTextComponent)

            
            .getValue();
        });
  }
  
  private static Dynamic<?> fixTextComponent(Dynamic<?> dynamic) {
    return 
      dynamic.renameAndFixField("hoverEvent", "hover_event", TextComponentHoverAndClickEventFix::fixHoverEvent)
      
      .renameAndFixField("clickEvent", "click_event", TextComponentHoverAndClickEventFix::fixClickEvent);
  }
  
  private static Dynamic<?> copyFields(Dynamic<?> target, Dynamic<?> source, String... fields) {
    for (String field : fields)
      target = Dynamic.copyField(source, field, target, field); 
    return target;
  }
  
  private static Dynamic<?> fixHoverEvent(Dynamic<?> dynamic) {
    Dynamic<?> contents;
    Optional<String> simpleId;
    String action = dynamic.get("action").asString("");
    switch (action) {
      case "show_text":
      
      case "show_item":
        contents = dynamic.get("contents").orElseEmptyMap();
        simpleId = contents.asString().result();
        if (simpleId.isPresent())
          return dynamic.renameField("contents", "id"); 
      case "show_entity":
        contents = dynamic.get("contents").orElseEmptyMap();
      default:
        break;
    } 
    return dynamic;
  }
  
  private static <T> Dynamic<T> fixClickEvent(Dynamic<T> dynamic) {
    Integer oldPage;
    int page;
    String action = dynamic.get("action").asString("");
    String value = dynamic.get("value").asString("");
    switch (action) {
      case "open_url":
        if (!validateUri(value))
          return null; 
      case "open_file":
      
      case "run_command":
      case "suggest_command":
        if (!validateChat(value))
          return null; 
      case "change_page":
        oldPage = dynamic.get("value").result().map(TextComponentHoverAndClickEventFix::parseOldPage).orElse(null);
        if (oldPage == null)
          return null; 
        page = Math.max(oldPage.intValue(), 1);
      default:
        break;
    } 
    return dynamic;
  }
  
  private static Integer parseOldPage(Dynamic<?> value) {
    Optional<Number> numberValue = value.asNumber().result();
    if (numberValue.isPresent())
      return numberValue.get().intValue(); 
    try {
      return Integer.parseInt(value.asString(""));
    } catch (Exception ignored) {
      return null;
    } 
  }
  
  private static boolean validateUri(String uri) {
    try {
      URI parsedUri = new URI(uri);
      String scheme = parsedUri.getScheme();
      if (scheme == null)
        return false; 
      String protocol = scheme.toLowerCase(Locale.ROOT);
      return ("http".equals(protocol) || "https".equals(protocol));
    } catch (URISyntaxException e) {
      return false;
    } 
  }
  
  private static boolean validateChat(String string) {
    for (int i = 0; i < string.length(); i++) {
      char c = string.charAt(i);
      if (c == '§' || c < ' ' || c == '\u007F')
        return false; 
    } 
    return true;
  }
}
