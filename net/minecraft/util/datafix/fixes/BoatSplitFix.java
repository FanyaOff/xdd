package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.OpticFinder;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.datafixers.types.Type;
import com.mojang.serialization.Dynamic;
import java.util.Optional;
import net.minecraft.util.datafix.ExtraDataFixUtils;
import net.minecraft.util.datafix.schemas.NamespacedSchema;

public class BoatSplitFix extends DataFix {
  public BoatSplitFix(Schema outputSchema) {
    super(outputSchema, true);
  }
  
  private static boolean isNormalBoat(String id) {
    return id.equals("minecraft:boat");
  }
  
  private static boolean isChestBoat(String id) {
    return id.equals("minecraft:chest_boat");
  }
  
  private static boolean isAnyBoat(String id) {
    return (isNormalBoat(id) || isChestBoat(id));
  }
  
  private static String mapVariantToNormalBoat(String id) {
    switch (id) {
      default:
      
      case "spruce":
      
      case "birch":
      
      case "jungle":
      
      case "acacia":
      
      case "cherry":
      
      case "dark_oak":
      
      case "mangrove":
      
      case "bamboo":
        break;
    } 
    return 







      
      "minecraft:bamboo_raft";
  }
  
  private static String mapVariantToChestBoat(String id) {
    switch (id) {
      default:
      
      case "spruce":
      
      case "birch":
      
      case "jungle":
      
      case "acacia":
      
      case "cherry":
      
      case "dark_oak":
      
      case "mangrove":
      
      case "bamboo":
        break;
    } 
    return 







      
      "minecraft:bamboo_chest_raft";
  }
  
  public TypeRewriteRule makeRule() {
    OpticFinder<String> idF = DSL.fieldFinder("id", NamespacedSchema.namespacedString());
    Type<?> oldType = getInputSchema().getType(References.ENTITY);
    Type<?> newType = getOutputSchema().getType(References.ENTITY);
    return fixTypeEverywhereTyped("BoatSplitFix", oldType, newType, input -> {
          Optional<String> id = input.getOptional(idF);
          if (id.isPresent() && isAnyBoat(id.get())) {
            String newId;
            Dynamic<?> tag = (Dynamic)input.getOrCreate(DSL.remainderFinder());
            Optional<String> maybeBoatId = tag.get("Type").asString().result();
            if (isChestBoat(id.get())) {
              newId = maybeBoatId.<String>map(BoatSplitFix::mapVariantToChestBoat).orElse("minecraft:oak_chest_boat");
            } else {
              newId = maybeBoatId.<String>map(BoatSplitFix::mapVariantToNormalBoat).orElse("minecraft:oak_boat");
            } 
            return ExtraDataFixUtils.cast(newType, input)
              .update(DSL.remainderFinder(), remainder -> remainder.remove("Type"))
              .set(idF, newId);
          } 
          return ExtraDataFixUtils.cast(newType, input);
        });
  }
}
