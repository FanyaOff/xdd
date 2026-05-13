package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.OpticFinder;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.datafixers.types.Type;
import com.mojang.serialization.Dynamic;

public class ChunkDeleteLightFix extends DataFix {
  public ChunkDeleteLightFix(Schema outputSchema) {
    super(outputSchema, false);
  }
  
  protected TypeRewriteRule makeRule() {
    Type<?> chunkType = getInputSchema().getType(References.CHUNK);
    OpticFinder<?> sectionsFinder = chunkType.findField("sections");
    return fixTypeEverywhereTyped("ChunkDeleteLightFix for " + getOutputSchema().getVersionKey(), chunkType, chunk -> {
          chunk = chunk.update(DSL.remainderFinder(), tag -> tag.remove("isLightOn"));
          return chunk.updateTyped(sectionsFinder, section -> 
              section.update(DSL.remainderFinder(), tag -> tag.remove("BlockLight").remove("SkyLight")));
        });
  }
}
