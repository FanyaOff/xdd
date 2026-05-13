package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.DataFixUtils;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.datafixers.types.Type;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.DynamicOps;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.util.datafix.schemas.NamespacedSchema;

public abstract class BlockRenameFix extends DataFix {
  private final String name;
  
  public BlockRenameFix(Schema outputSchema, String name) {
    super(outputSchema, false);
    this.name = name;
  }
  
  public TypeRewriteRule makeRule() {
    Type<?> blockType = getInputSchema().getType(References.BLOCK_NAME);
    Type<Pair<String, String>> expectedType = DSL.named(References.BLOCK_NAME.typeName(), NamespacedSchema.namespacedString());
    if (!Objects.equals(blockType, expectedType))
      throw new IllegalStateException("block type is not what was expected."); 
    TypeRewriteRule blockRule = fixTypeEverywhere(this.name + " for block", expectedType, ops -> input -> input.mapSecond(this::renameBlock));
    TypeRewriteRule blockStateRule = fixTypeEverywhereTyped(this.name + " for block_state", getInputSchema().getType(References.BLOCK_STATE), input -> input.update(DSL.remainderFinder(), this::fixBlockState));
    TypeRewriteRule flatBlockStateRule = fixTypeEverywhereTyped(this.name + " for flat_block_state", getInputSchema().getType(References.FLAT_BLOCK_STATE), input -> input.update(DSL.remainderFinder(), tag -> {
            Objects.requireNonNull(tag);
            return DataFixUtils.orElse(tag.asString().result().map(this::fixFlatBlockState).map(tag::createString), tag);
          }));
    return TypeRewriteRule.seq(blockRule, new TypeRewriteRule[] { blockStateRule, flatBlockStateRule });
  }
  
  private Dynamic<?> fixBlockState(Dynamic<?> tag) {
    Optional<String> name = tag.get("Name").asString().result();
    if (name.isPresent())
      return tag.set("Name", tag.createString(renameBlock(name.get()))); 
    return tag;
  }
  
  private String fixFlatBlockState(String string) {
    int startProperties = string.indexOf('[');
    int startNbt = string.indexOf('{');
    int end = string.length();
    if (startProperties > 0)
      end = startProperties; 
    if (startNbt > 0)
      end = Math.min(end, startNbt); 
    String name = string.substring(0, end);
    String newName = renameBlock(name);
    return newName + newName;
  }
  
  public static DataFix create(Schema outputSchema, String name, final Function<String, String> renamer) {
    return new BlockRenameFix(outputSchema, name) {
        protected String renameBlock(String block) {
          return renamer.apply(block);
        }
      };
  }
  
  protected abstract String renameBlock(String paramString);
}
