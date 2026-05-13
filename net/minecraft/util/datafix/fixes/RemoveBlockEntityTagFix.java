package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.OpticFinder;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.datafixers.types.Type;
import com.mojang.datafixers.types.templates.List;
import com.mojang.serialization.Dynamic;
import java.util.ArrayList;
import java.util.Optional;
import java.util.Set;
import net.minecraft.util.Util;
import net.minecraft.util.datafix.ExtraDataFixUtils;
import net.minecraft.util.datafix.schemas.NamespacedSchema;

public class RemoveBlockEntityTagFix extends DataFix {
  private final Set<String> blockEntityIdsToDrop;
  
  private final boolean useLegacyDataStructure;
  
  public RemoveBlockEntityTagFix(Schema outputSchema, Set<String> blockEntityIdsToDrop) {
    this(outputSchema, false, blockEntityIdsToDrop);
  }
  
  public RemoveBlockEntityTagFix(Schema outputSchema, boolean useLegacyDataStructure, Set<String> blockEntityIdsToDrop) {
    super(outputSchema, true);
    this.blockEntityIdsToDrop = blockEntityIdsToDrop;
    this.useLegacyDataStructure = useLegacyDataStructure;
  }
  
  public TypeRewriteRule makeRule() {
    OpticFinder<String> blockEntityIdF = DSL.fieldFinder("id", NamespacedSchema.namespacedString());
    if (this.useLegacyDataStructure)
      return TypeRewriteRule.seq(
          createItemBlockEntityRemover(blockEntityIdF, "tag", "BlockEntityTag"), new TypeRewriteRule[] { createFallingBlockBlockEntityRemover(blockEntityIdF), 
            createStructureBlockEntityRemover(blockEntityIdF), 
            createUncheckedConverterHack() }); 
    return TypeRewriteRule.seq(
        createItemBlockEntityRemover(blockEntityIdF, "components", "minecraft:block_entity_data"), new TypeRewriteRule[] { createFallingBlockBlockEntityRemover(blockEntityIdF), 
          createStructureBlockEntityRemover(blockEntityIdF), 
          createChunkBlockEntityRemover(blockEntityIdF), 
          createUncheckedConverterHack() });
  }
  
  private TypeRewriteRule createItemBlockEntityRemover(OpticFinder<String> blockEntityIdF, String itemTagOrComponentKey, String itemBlockEntityDataKey) {
    Type<?> itemStackType = getInputSchema().getType(References.ITEM_STACK);
    OpticFinder<?> itemTagF = itemStackType.findField(itemTagOrComponentKey);
    OpticFinder<?> itemBlockEntityF = itemTagF.type().findField(itemBlockEntityDataKey);
    return fixTypeEverywhereTyped("ItemRemoveBlockEntityTagFix" + getOutputSchema().getVersionKey(), itemStackType, input -> 
        input.updateTyped(itemTagF, tag -> 
          removeBlockEntity(tag, itemBlockEntityF, blockEntityIdF, itemBlockEntityDataKey)));
  }
  
  private TypeRewriteRule createFallingBlockBlockEntityRemover(OpticFinder<String> blockEntityIdF) {
    Type<?> entityType = getInputSchema().getType(References.ENTITY);
    OpticFinder<?> fallingBlockF = DSL.namedChoice("minecraft:falling_block", getInputSchema().getChoiceType(References.ENTITY, "minecraft:falling_block"));
    OpticFinder<?> fallingBlockEntityTagF = fallingBlockF.type().findField("TileEntityData");
    return fixTypeEverywhereTyped("FallingBlockEntityRemoveBlockEntityTagFix" + getOutputSchema().getVersionKey(), entityType, input -> 
        input.updateTyped(fallingBlockF, tag -> 
          removeBlockEntity(tag, fallingBlockEntityTagF, blockEntityIdF, "TileEntityData")));
  }
  
  private TypeRewriteRule createStructureBlockEntityRemover(OpticFinder<String> blockEntityIdF) {
    Type<?> structureType = getInputSchema().getType(References.STRUCTURE);
    OpticFinder<?> blocksF = structureType.findField("blocks");
    OpticFinder<?> blockTypeF = DSL.typeFinder(((List.ListType)blocksF.type()).getElement());
    OpticFinder<?> blockNbtF = blockTypeF.type().findField("nbt");
    return fixTypeEverywhereTyped("StructureRemoveBlockEntityTagFix" + getOutputSchema().getVersionKey(), structureType, input -> 
        input.updateTyped(blocksF, tag -> 
          tag.updateTyped(blockTypeF, blockTag -> 
            removeBlockEntity(blockTag, blockNbtF, blockEntityIdF, "nbt"))));
  }
  
  private TypeRewriteRule createChunkBlockEntityRemover(OpticFinder<String> blockEntityIdF) {
    Type<?> chunkType = getInputSchema().getType(References.CHUNK);
    OpticFinder<? extends java.util.List<?>> blockEntitiesF = chunkType.findField("block_entities");
    Type<?> blockEntityElementsType = ((List.ListType)blockEntitiesF.type()).getElement();
    OpticFinder<?> blockEntityTypeFinder = getInputSchema().getType(References.BLOCK_ENTITY).finder();
    Type<?> chunkTypeOut = getOutputSchema().getType(References.CHUNK);
    Type<java.util.List<?>> blockEntitiesTypeOut = chunkType.findField("block_entities").type();
    return fixTypeEverywhereTyped("BlockEntityChunkRemover" + getOutputSchema().getVersionKey(), chunkType, chunkTypeOut, input -> 
        input.update(blockEntitiesF, blockEntitiesTypeOut, listTag -> {
            ArrayList<Object> keptBlockEntities = new ArrayList();
            for (Object untypedBlockEntity : (Iterable<Object>)listTag) {
              Typed<?> typedBlockEntity = ExtraDataFixUtils.cast(blockEntityElementsType, untypedBlockEntity, input.getOps());
              Typed<?> typedBlockEntityUnwrapped = typedBlockEntity.getOrCreateTyped(blockEntityTypeFinder);
              String blockEntityId = typedBlockEntityUnwrapped.getOptional(blockEntityIdF).orElse("");
              if (!this.blockEntityIdsToDrop.contains(blockEntityId))
                keptBlockEntities.add(untypedBlockEntity); 
            } 
            return java.util.List.copyOf(keptBlockEntities);
          }));
  }
  
  private TypeRewriteRule createUncheckedConverterHack() {
    return convertUnchecked("ItemRemoveBlockEntityTagFix - update block entity type" + getOutputSchema().getVersionKey(), getInputSchema().getType(References.BLOCK_ENTITY), getOutputSchema().getType(References.BLOCK_ENTITY));
  }
  
  private Typed<?> removeBlockEntity(Typed<?> tag, OpticFinder<?> blockEntityF, OpticFinder<String> blockEntityIdF, String blockEntityFieldName) {
    Optional<? extends Typed<?>> maybeBlockEntity = tag.getOptionalTyped(blockEntityF);
    if (maybeBlockEntity.isEmpty())
      return tag; 
    String blockEntityId = maybeBlockEntity.get().getOptional(blockEntityIdF).orElse("");
    if (!this.blockEntityIdsToDrop.contains(blockEntityId))
      return tag; 
    return Util.writeAndReadTypedOrThrow(tag, tag.getType(), tagData -> tagData.remove(blockEntityFieldName));
  }
}
