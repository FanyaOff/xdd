package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.serialization.Dynamic;
import java.util.Optional;

public class InvalidBlockEntityLockFix extends DataFix {
  public InvalidBlockEntityLockFix(Schema outputSchema) {
    super(outputSchema, false);
  }
  
  protected TypeRewriteRule makeRule() {
    return fixTypeEverywhereTyped("BlockEntityLockToComponentFix", getInputSchema().getType(References.BLOCK_ENTITY), blockEntity -> 
        blockEntity.update(DSL.remainderFinder(), remainder -> {
            Optional<? extends Dynamic<?>> lock = remainder.get("lock").result();
            if (lock.isEmpty())
              return remainder; 
            Dynamic<?> newLock = InvalidLockComponentFix.fixLock(lock.get());
            if (newLock != null)
              return remainder.set("lock", newLock); 
            return remainder.remove("lock");
          }));
  }
}
