package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.DataFixUtils;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.datafixers.types.Type;
import com.mojang.serialization.Dynamic;

public class AddFlagIfNotPresentFix extends DataFix {
  private final String name;
  
  private final boolean flagValue;
  
  private final String flagKey;
  
  private final DSL.TypeReference typeReference;
  
  public AddFlagIfNotPresentFix(Schema outputSchema, DSL.TypeReference typeReference, String flagKey, boolean flagValue) {
    super(outputSchema, true);
    this.flagValue = flagValue;
    this.flagKey = flagKey;
    this.name = "AddFlagIfNotPresentFix_" + this.flagKey + "=" + this.flagValue + " for " + outputSchema.getVersionKey();
    this.typeReference = typeReference;
  }
  
  protected TypeRewriteRule makeRule() {
    Type<?> worldGenSettingsType = getInputSchema().getType(this.typeReference);
    return fixTypeEverywhereTyped(this.name, worldGenSettingsType, settings -> 
        settings.update(DSL.remainderFinder(), tag -> 
          tag.set(this.flagKey, (Dynamic)DataFixUtils.orElseGet(tag.get(this.flagKey).result(), () -> tag.createBoolean(this.flagValue)))));
  }
}
