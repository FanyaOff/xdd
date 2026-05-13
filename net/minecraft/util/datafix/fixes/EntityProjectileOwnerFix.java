package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.datafixers.types.Type;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.OptionalDynamic;
import java.util.Arrays;
import java.util.function.Function;

public class EntityProjectileOwnerFix extends DataFix {
  public EntityProjectileOwnerFix(Schema outputSchema) {
    super(outputSchema, false);
  }
  
  protected TypeRewriteRule makeRule() {
    Schema inputSchema = getInputSchema();
    return fixTypeEverywhereTyped("EntityProjectileOwner", inputSchema.getType(References.ENTITY), this::updateProjectiles);
  }
  
  private Typed<?> updateProjectiles(Typed<?> input) {
    input = updateEntity(input, "minecraft:egg", this::updateOwnerThrowable);
    input = updateEntity(input, "minecraft:ender_pearl", this::updateOwnerThrowable);
    input = updateEntity(input, "minecraft:experience_bottle", this::updateOwnerThrowable);
    input = updateEntity(input, "minecraft:snowball", this::updateOwnerThrowable);
    input = updateEntity(input, "minecraft:potion", this::updateOwnerThrowable);
    input = updateEntity(input, "minecraft:llama_spit", this::updateOwnerLlamaSpit);
    input = updateEntity(input, "minecraft:arrow", this::updateOwnerArrow);
    input = updateEntity(input, "minecraft:spectral_arrow", this::updateOwnerArrow);
    input = updateEntity(input, "minecraft:trident", this::updateOwnerArrow);
    return input;
  }
  
  private Dynamic<?> updateOwnerArrow(Dynamic<?> tag) {
    long mostSignificantBits = tag.get("OwnerUUIDMost").asLong(0L);
    long leastSignificantBits = tag.get("OwnerUUIDLeast").asLong(0L);
    return setUUID(tag, mostSignificantBits, leastSignificantBits).remove("OwnerUUIDMost").remove("OwnerUUIDLeast");
  }
  
  private Dynamic<?> updateOwnerLlamaSpit(Dynamic<?> tag) {
    OptionalDynamic<?> owner = tag.get("Owner");
    long mostSignificantBits = owner.get("OwnerUUIDMost").asLong(0L);
    long leastSignificantBits = owner.get("OwnerUUIDLeast").asLong(0L);
    return setUUID(tag, mostSignificantBits, leastSignificantBits).remove("Owner");
  }
  
  private Dynamic<?> updateOwnerThrowable(Dynamic<?> tag) {
    String ownerKey = "owner";
    OptionalDynamic<?> owner = tag.get("owner");
    long mostSignificantBits = owner.get("M").asLong(0L);
    long leastSignificantBits = owner.get("L").asLong(0L);
    return setUUID(tag, mostSignificantBits, leastSignificantBits).remove("owner");
  }
  
  private Dynamic<?> setUUID(Dynamic<?> tag, long mostSignificantBits, long leastSignificantBits) {
    String name = "OwnerUUID";
    if (mostSignificantBits != 0L && leastSignificantBits != 0L)
      return tag.set("OwnerUUID", tag.createIntList(Arrays.stream(createUUIDArray(mostSignificantBits, leastSignificantBits)))); 
    return tag;
  }
  
  private static int[] createUUIDArray(long mostSignificantBits, long leastSignificantBits) {
    return new int[] { (int)(mostSignificantBits >> 32L), (int)mostSignificantBits, (int)(leastSignificantBits >> 32L), (int)leastSignificantBits };
  }
  
  private Typed<?> updateEntity(Typed<?> input, String name, Function<Dynamic<?>, Dynamic<?>> function) {
    Type<?> oldType = getInputSchema().getChoiceType(References.ENTITY, name);
    Type<?> newType = getOutputSchema().getChoiceType(References.ENTITY, name);
    return input.updateTyped(DSL.namedChoice(name, oldType), newType, entity -> entity.update(DSL.remainderFinder(), function));
  }
}
