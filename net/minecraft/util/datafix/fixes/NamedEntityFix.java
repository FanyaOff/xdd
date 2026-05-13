package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.OpticFinder;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;

public abstract class NamedEntityFix extends DataFix {
  private final String name;
  
  protected final String entityName;
  
  protected final DSL.TypeReference type;
  
  public NamedEntityFix(Schema outputSchema, boolean changesType, String name, DSL.TypeReference type, String entityName) {
    super(outputSchema, changesType);
    this.name = name;
    this.type = type;
    this.entityName = entityName;
  }
  
  public TypeRewriteRule makeRule() {
    OpticFinder<?> entityF = DSL.namedChoice(this.entityName, getInputSchema().getChoiceType(this.type, this.entityName));
    return fixTypeEverywhereTyped(this.name, getInputSchema().getType(this.type), getOutputSchema().getType(this.type), input -> 
        input.updateTyped(entityF, getOutputSchema().getChoiceType(this.type, this.entityName), this::fix));
  }
  
  protected abstract Typed<?> fix(Typed<?> paramTyped);
}
