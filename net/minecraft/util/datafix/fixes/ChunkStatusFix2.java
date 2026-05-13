package net.minecraft.util.datafix.fixes;

import com.google.common.collect.ImmutableMap;
import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.OpticFinder;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.datafixers.types.Type;
import com.mojang.serialization.Dynamic;
import java.util.Map;
import java.util.Objects;

public class ChunkStatusFix2 extends DataFix {
  private static final Map<String, String> RENAMES_AND_DOWNGRADES = (Map<String, String>)ImmutableMap.builder()
    .put("structure_references", "empty")
    .put("biomes", "empty")
    .put("base", "surface")
    .put("carved", "carvers")
    .put("liquid_carved", "liquid_carvers")
    .put("decorated", "features")
    .put("lighted", "light")
    .put("mobs_spawned", "spawn")
    .put("finalized", "heightmaps")
    .put("fullchunk", "full")
    .build();
  
  public ChunkStatusFix2(Schema schema, boolean changesType) {
    super(schema, changesType);
  }
  
  protected TypeRewriteRule makeRule() {
    Type<?> chunkType = getInputSchema().getType(References.CHUNK);
    Type<?> levelType = chunkType.findFieldType("Level");
    OpticFinder<?> levelF = DSL.fieldFinder("Level", levelType);
    return fixTypeEverywhereTyped("ChunkStatusFix2", chunkType, getOutputSchema().getType(References.CHUNK), input -> input.updateTyped(levelF, level -> {
            Dynamic<?> tag = (Dynamic)level.get(DSL.remainderFinder());
            String status = tag.get("Status").asString("empty");
            String newStatus = RENAMES_AND_DOWNGRADES.getOrDefault(status, "empty");
            if (Objects.equals(status, newStatus))
              return level; 
            return level.set(DSL.remainderFinder(), tag.set("Status", tag.createString(newStatus)));
          }));
  }
}
