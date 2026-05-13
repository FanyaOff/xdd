package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.serialization.Dynamic;

public class OptionsRenameFieldFix extends DataFix {
  private final String fixName;
  
  private final String fieldFrom;
  
  private final String fieldTo;
  
  public OptionsRenameFieldFix(Schema outputSchema, boolean changesType, String fixName, String fieldFrom, String fieldTo) {
    super(outputSchema, changesType);
    this.fixName = fixName;
    this.fieldFrom = fieldFrom;
    this.fieldTo = fieldTo;
  }
  
  public TypeRewriteRule makeRule() {
    return fixTypeEverywhereTyped(this.fixName, getInputSchema().getType(References.OPTIONS), input -> 
        input.update(DSL.remainderFinder(), tag -> tag.renameField(this.fieldFrom, this.fieldTo)));
  }
}
