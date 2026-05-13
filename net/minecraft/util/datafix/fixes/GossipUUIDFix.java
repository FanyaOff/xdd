package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFixUtils;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.serialization.Dynamic;
import java.util.Objects;
import java.util.stream.Stream;

public class GossipUUIDFix extends NamedEntityFix {
  public GossipUUIDFix(Schema outputSchema, String entityName) {
    super(outputSchema, false, "Gossip for for " + entityName, References.ENTITY, entityName);
  }
  
  protected Typed<?> fix(Typed<?> entity) {
    return entity.update(DSL.remainderFinder(), tag -> 
        tag.update("Gossips", gossips -> {
            Objects.requireNonNull(gossips);
            return DataFixUtils.orElse(gossips.asStreamOpt().result().map(s -> s.map(gossip -> AbstractUUIDFix.replaceUUIDLeastMost(gossip, "Target", "Target").orElse(gossip))).map(gossips::createList), gossips);
          }));
  }
}
