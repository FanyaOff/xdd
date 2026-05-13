package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.datafixers.types.Type;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Dynamic;
import net.minecraft.util.Util;

public class EntityMinecartIdentifiersFix extends EntityRenameFix {
  public EntityMinecartIdentifiersFix(Schema outputSchema) {
    super("EntityMinecartIdentifiersFix", outputSchema, true);
  }
  
  protected Pair<String, Typed<?>> fix(String name, Typed<?> entity) {
    if (!name.equals("Minecart"))
      return Pair.of(name, entity); 
    int id = ((Dynamic)entity.getOrCreate(DSL.remainderFinder())).get("Type").asInt(0);
    switch (id) {
      default:
      
      case 1:
      
      case 2:
        break;
    } 
    String newName = "MinecartFurnace";
    Type<?> newType = (Type)getOutputSchema().findChoiceType(References.ENTITY).types().get(newName);
    return Pair.of(newName, Util.writeAndReadTypedOrThrow(entity, newType, dynamic -> dynamic.remove("Type")));
  }
}
