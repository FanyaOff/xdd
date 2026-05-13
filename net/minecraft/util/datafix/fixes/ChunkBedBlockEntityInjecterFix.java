package net.minecraft.util.datafix.fixes;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Streams;
import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.OpticFinder;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.datafixers.types.Type;
import com.mojang.datafixers.types.templates.List;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.DynamicOps;
import java.util.Map;
import java.util.function.Function;

public class ChunkBedBlockEntityInjecterFix extends DataFix {
  public ChunkBedBlockEntityInjecterFix(Schema outputSchema, boolean changesType) {
    super(outputSchema, changesType);
  }
  
  public TypeRewriteRule makeRule() {
    Type<?> chunkType = getOutputSchema().getType(References.CHUNK);
    Type<?> levelType = chunkType.findFieldType("Level");
    Type<?> tileEntitiesType = levelType.findFieldType("TileEntities");
    if (!(tileEntitiesType instanceof List.ListType))
      throw new IllegalStateException("Tile entity type is not a list type."); 
    List.ListType<?> tileEntityListType = (List.ListType)tileEntitiesType;
    return cap(levelType, tileEntityListType);
  }
  
  private <TE> TypeRewriteRule cap(Type<?> levelType, List.ListType<TE> tileEntityListType) {
    Type<TE> tileEntityType = tileEntityListType.getElement();
    OpticFinder<?> levelF = DSL.fieldFinder("Level", levelType);
    OpticFinder<java.util.List<TE>> tileEntitiesF = DSL.fieldFinder("TileEntities", (Type)tileEntityListType);
    int bedId = 416;
    return TypeRewriteRule.seq(
        fixTypeEverywhere("InjectBedBlockEntityType", (Type)getInputSchema().findChoiceType(References.BLOCK_ENTITY), (Type)getOutputSchema().findChoiceType(References.BLOCK_ENTITY), ops -> v -> v), 
        fixTypeEverywhereTyped("BedBlockEntityInjecter", getOutputSchema().getType(References.CHUNK), input -> {
            Typed<?> level = input.getTyped(levelF);
            Dynamic<?> levelTag = (Dynamic)level.get(DSL.remainderFinder());
            int chunkX = levelTag.get("xPos").asInt(0);
            int chunkZ = levelTag.get("zPos").asInt(0);
            java.util.List<TE> tileEntities = Lists.newArrayList((Iterable)level.getOrCreate(tileEntitiesF));
            java.util.List<? extends Dynamic<?>> sectionTags = levelTag.get("Sections").asList(Function.identity());
            for (Dynamic<?> sectionTag : sectionTags) {
              int pos = sectionTag.get("Y").asInt(0);
              Streams.mapWithIndex(sectionTag.get("Blocks").asIntStream(), (block, index) -> {
                    if (416 == (block & 0xFF) << 4) {
                      int p = (int)index;
                      int xx = p & 0xF;
                      int yy = p >> 8 & 0xF;
                      int zz = p >> 4 & 0xF;
                      Map<Dynamic<?>, Dynamic<?>> bedTag = Maps.newHashMap();
                      bedTag.put(sectionTag.createString("id"), sectionTag.createString("minecraft:bed"));
                      bedTag.put(sectionTag.createString("x"), sectionTag.createInt(xx + (chunkX << 4)));
                      bedTag.put(sectionTag.createString("y"), sectionTag.createInt(yy + (pos << 4)));
                      bedTag.put(sectionTag.createString("z"), sectionTag.createInt(zz + (chunkZ << 4)));
                      bedTag.put(sectionTag.createString("color"), sectionTag.createShort((short)14));
                      return bedTag;
                    } 
                    return null;
                  }).forEachOrdered(bedTag -> {
                    if (bedTag != null)
                      tileEntities.add(((Pair)tileEntityType.read(sectionTag.createMap(bedTag)).result().orElseThrow(() -> new IllegalStateException("Could not parse newly created bed block entity."))).getFirst()); 
                  });
            } 
            if (!tileEntities.isEmpty())
              return input.set(levelF, level.set(tileEntitiesF, tileEntities)); 
            return input;
          }));
  }
}
