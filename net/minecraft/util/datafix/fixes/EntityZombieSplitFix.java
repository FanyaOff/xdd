package net.minecraft.util.datafix.fixes;

import com.google.common.base.Suppliers;
import com.mojang.datafixers.DSL;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.datafixers.types.Type;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Dynamic;
import java.util.function.Supplier;
import net.minecraft.util.Util;

public class EntityZombieSplitFix extends EntityRenameFix {
  public EntityZombieSplitFix(Schema outputSchema) {
    super("EntityZombieSplitFix", outputSchema, true);
  }
  
  private final Supplier<Type<?>> zombieVillagerType = (Supplier<Type<?>>)Suppliers.memoize(() -> getOutputSchema().getChoiceType(References.ENTITY, "ZombieVillager"));
  
  protected Pair<String, Typed<?>> fix(String name, Typed<?> entity) {
    String newName;
    Typed<?> newEntity;
    if (!name.equals("Zombie"))
      return Pair.of(name, entity); 
    Dynamic<?> tag = entity.getOptional(DSL.remainderFinder()).orElseThrow();
    int type = tag.get("ZombieType").asInt(0);
    switch (type) {
      default:
        newName = "Zombie";
        newEntity = entity;
        break;
      case 1:
      case 2:
      case 3:
      case 4:
      case 5:
        newName = "ZombieVillager";
        newEntity = changeSchemaToZombieVillager(entity, type - 1);
        break;
      case 6:
        newName = "Husk";
        newEntity = entity;
        break;
    } 
    return Pair.of(newName, newEntity.update(DSL.remainderFinder(), e -> e.remove("ZombieType")));
  }
  
  private Typed<?> changeSchemaToZombieVillager(Typed<?> entity, int profession) {
    return Util.writeAndReadTypedOrThrow(entity, this.zombieVillagerType.get(), serializedEntity -> serializedEntity.set("Profession", serializedEntity.createInt(profession)));
  }
}
