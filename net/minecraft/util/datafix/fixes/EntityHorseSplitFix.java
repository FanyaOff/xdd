package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.datafixers.types.Type;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Dynamic;
import java.util.Objects;
import net.minecraft.util.Util;

public class EntityHorseSplitFix extends EntityRenameFix {
  public EntityHorseSplitFix(Schema outputSchema, boolean changesType) {
    super("EntityHorseSplitFix", outputSchema, changesType);
  }
  
  protected Pair<String, Typed<?>> fix(String name, Typed<?> entity) {
    if (Objects.equals("EntityHorse", name)) {
      Dynamic<?> tag = (Dynamic)entity.get(DSL.remainderFinder());
      int type = tag.get("Type").asInt(0);
      switch (type) {
        default:
        
        case 1:
        
        case 2:
        
        case 3:
        
        case 4:
          break;
      } 
      String newName = "SkeletonHorse";
      Type<?> newType = (Type)getOutputSchema().findChoiceType(References.ENTITY).types().get(newName);
      return Pair.of(newName, Util.writeAndReadTypedOrThrow(entity, newType, dynamic -> dynamic.remove("Type")));
    } 
    return Pair.of(name, entity);
  }
}
