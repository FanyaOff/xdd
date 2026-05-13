package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.DataFixUtils;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.serialization.Dynamic;

public class OptionsAddTextBackgroundFix extends DataFix {
  public OptionsAddTextBackgroundFix(Schema outputSchema, boolean changesType) {
    super(outputSchema, changesType);
  }
  
  public TypeRewriteRule makeRule() {
    return fixTypeEverywhereTyped("OptionsAddTextBackgroundFix", getInputSchema().getType(References.OPTIONS), input -> input.update(DSL.remainderFinder(), tag -> 
          DataFixUtils.orElse(tag.get("chatOpacity").asString().map(value -> {
                double opacity = calculateBackground(value);
                return tag.set("textBackgroundOpacity", tag.createString(String.valueOf(opacity)));
              }).result(), tag)));
  }
  
  private double calculateBackground(String textOpacity) {
    try {
      double textAlpha = 0.9D * Double.parseDouble(textOpacity) + 0.1D;
      return textAlpha / 2.0D;
    } catch (NumberFormatException e) {
      return 0.5D;
    } 
  }
}
