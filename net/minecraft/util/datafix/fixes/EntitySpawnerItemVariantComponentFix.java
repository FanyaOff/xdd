package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.OpticFinder;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.datafixers.types.Type;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Dynamic;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.util.Util;
import net.minecraft.util.datafix.ExtraDataFixUtils;
import net.minecraft.util.datafix.schemas.NamespacedSchema;

public class EntitySpawnerItemVariantComponentFix extends DataFix {
  public EntitySpawnerItemVariantComponentFix(Schema outputSchema) {
    super(outputSchema, false);
  }
  
  public final TypeRewriteRule makeRule() {
    Type<?> itemStackType = getInputSchema().getType(References.ITEM_STACK);
    OpticFinder<Pair<String, String>> idFinder = DSL.fieldFinder("id", DSL.named(References.ITEM_NAME.typeName(), NamespacedSchema.namespacedString()));
    OpticFinder<?> componentsFinder = itemStackType.findField("components");
    return fixTypeEverywhereTyped("ItemStack bucket_entity_data variants to separate components", itemStackType, input -> {
          String id = input.getOptional(idFinder).map(Pair::getSecond).orElse("");
          switch (id) {
            case "minecraft:salmon_bucket":
            
            case "minecraft:axolotl_bucket":
            
            case "minecraft:tropical_fish_bucket":
            
            case "minecraft:painting":
            
            default:
              break;
          } 
          return 









            
            input;
        });
  }
  
  @FunctionalInterface
  private static interface Fixer extends Function<Typed<?>, Typed<?>> {
    default Typed<?> apply(Typed<?> components) {
      return components.update(DSL.remainderFinder(), this::fixRemainder);
    }
    
    default <T> Dynamic<T> fixRemainder(Dynamic<T> remainder) {
      return remainder.get("minecraft:bucket_entity_data").result().map(bucketData -> fixRemainder(remainder, bucketData)).orElse(remainder);
    }
    
    <T> Dynamic<T> fixRemainder(Dynamic<T> param1Dynamic1, Dynamic<T> param1Dynamic2);
  }
  
  private static String getBaseColor(int packedVariant) {
    return ExtraDataFixUtils.dyeColorIdToName(packedVariant >> 16 & 0xFF);
  }
  
  private static String getPatternColor(int packedVariant) {
    return ExtraDataFixUtils.dyeColorIdToName(packedVariant >> 24 & 0xFF);
  }
  
  private static String getPattern(int packedVariant) {
    switch (packedVariant & 0xFFFF) {
      default:
      
      case 256:
      
      case 512:
      
      case 768:
      
      case 1024:
      
      case 1280:
      
      case 1:
      
      case 257:
      
      case 513:
      
      case 769:
      
      case 1025:
      
      case 1281:
        break;
    } 
    return 










      
      "clayfish";
  }
  
  private static <T> Dynamic<T> fixTropicalFishBucket(Dynamic<T> remainder, Dynamic<T> bucketData) {
    Optional<Number> oldVariant = bucketData.get("BucketVariantTag").asNumber().result();
    if (oldVariant.isEmpty())
      return remainder; 
    int packedVariant = oldVariant.get().intValue();
    String pattern = getPattern(packedVariant);
    String baseColor = getBaseColor(packedVariant);
    String patternColor = getPatternColor(packedVariant);
    return 
      remainder.update("minecraft:bucket_entity_data", b -> b.remove("BucketVariantTag"))
      .set("minecraft:tropical_fish/pattern", remainder.createString(pattern))
      .set("minecraft:tropical_fish/base_color", remainder.createString(baseColor))
      .set("minecraft:tropical_fish/pattern_color", remainder.createString(patternColor));
  }
  
  private static <T> Dynamic<T> fixAxolotlBucket(Dynamic<T> remainder, Dynamic<T> bucketData) {
    Optional<Number> oldVariant = bucketData.get("Variant").asNumber().result();
    if (oldVariant.isEmpty())
      return remainder; 
    switch (((Number)oldVariant.get()).intValue()) {
      default:
      
      case 1:
      
      case 2:
      
      case 3:
      
      case 4:
        break;
    } 
    String newVariant = "blue";
    return 
      remainder.update("minecraft:bucket_entity_data", b -> b.remove("Variant"))
      .set("minecraft:axolotl/variant", remainder.createString(newVariant));
  }
  
  private static <T> Dynamic<T> fixSalmonBucket(Dynamic<T> remainder, Dynamic<T> bucketData) {
    Optional<Dynamic<T>> type = bucketData.get("type").result();
    if (type.isEmpty())
      return remainder; 
    return 
      remainder.update("minecraft:bucket_entity_data", b -> b.remove("type"))
      .set("minecraft:salmon/size", type.get());
  }
  
  private static <T> Dynamic<T> fixPainting(Dynamic<T> components) {
    Optional<Dynamic<T>> entityData = components.get("minecraft:entity_data").result();
    if (entityData.isEmpty())
      return components; 
    if (entityData.get().get("id").asString().result().filter(id -> id.equals("minecraft:painting")).isEmpty())
      return components; 
    Optional<Dynamic<T>> result = entityData.get().get("variant").result();
    Dynamic<T> entityDataRemainder = entityData.get().remove("variant");
    if (entityDataRemainder.remove("id").equals(entityDataRemainder.emptyMap())) {
      components = components.remove("minecraft:entity_data");
    } else {
      components = components.set("minecraft:entity_data", entityDataRemainder);
    } 
    if (result.isPresent())
      components = components.set("minecraft:painting/variant", result.get()); 
    return components;
  }
}
