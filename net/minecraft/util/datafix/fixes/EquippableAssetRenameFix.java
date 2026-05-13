package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.OpticFinder;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.datafixers.types.Type;
import com.mojang.serialization.Dynamic;

public class EquippableAssetRenameFix extends DataFix {
  public EquippableAssetRenameFix(Schema outputSchema) {
    super(outputSchema, true);
  }
  
  protected TypeRewriteRule makeRule() {
    Type<?> componentsType = getInputSchema().getType(References.DATA_COMPONENTS);
    OpticFinder<?> equippableField = componentsType.findField("minecraft:equippable");
    return fixTypeEverywhereTyped("equippable asset rename fix", componentsType, components -> 
        components.updateTyped(equippableField, equippable -> 
          equippable.update(DSL.remainderFinder(), tag -> 
            tag.renameField("model", "asset_id"))));
  }
}
