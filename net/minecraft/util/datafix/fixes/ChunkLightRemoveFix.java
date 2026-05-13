package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.OpticFinder;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.datafixers.types.Type;
import com.mojang.serialization.Dynamic;

public class ChunkLightRemoveFix extends DataFix {
  public ChunkLightRemoveFix(Schema schema, boolean changesType) {
    super(schema, changesType);
  }
  
  protected TypeRewriteRule makeRule() {
    Type<?> chunkType = getInputSchema().getType(References.CHUNK);
    Type<?> levelType = chunkType.findFieldType("Level");
    OpticFinder<?> levelF = DSL.fieldFinder("Level", levelType);
    return fixTypeEverywhereTyped("ChunkLightRemoveFix", chunkType, getOutputSchema().getType(References.CHUNK), input -> input.updateTyped(levelF, level -> level.update(DSL.remainderFinder(), tag -> 
            tag.remove("isLightOn"))));
  }
}
