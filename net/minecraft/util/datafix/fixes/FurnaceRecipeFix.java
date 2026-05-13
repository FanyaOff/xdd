package net.minecraft.util.datafix.fixes;

import com.google.common.collect.Lists;
import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.OpticFinder;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.datafixers.types.Type;
import com.mojang.datafixers.util.Either;
import com.mojang.datafixers.util.Pair;
import com.mojang.datafixers.util.Unit;
import com.mojang.serialization.Dynamic;
import java.util.List;
import java.util.Optional;

public class FurnaceRecipeFix extends DataFix {
  public FurnaceRecipeFix(Schema schema, boolean changesType) {
    super(schema, changesType);
  }
  
  protected TypeRewriteRule makeRule() {
    return cap(getOutputSchema().getTypeRaw(References.RECIPE));
  }
  
  private <R> TypeRewriteRule cap(Type<R> recipeType) {
    Type<Pair<Either<Pair<List<Pair<R, Integer>>, Dynamic<?>>, Unit>, Dynamic<?>>> replacedType = DSL.and(
        DSL.optional((Type)DSL.field("RecipesUsed", DSL.and((Type)DSL.compoundList(recipeType, DSL.intType()), DSL.remainderType()))), 
        DSL.remainderType());
    OpticFinder<?> oldFurnaceFinder = DSL.namedChoice("minecraft:furnace", getInputSchema().getChoiceType(References.BLOCK_ENTITY, "minecraft:furnace"));
    OpticFinder<?> oldBlastFurnaceFinder = DSL.namedChoice("minecraft:blast_furnace", getInputSchema().getChoiceType(References.BLOCK_ENTITY, "minecraft:blast_furnace"));
    OpticFinder<?> oldSmokerFinder = DSL.namedChoice("minecraft:smoker", getInputSchema().getChoiceType(References.BLOCK_ENTITY, "minecraft:smoker"));
    Type<?> newFurnaceType = getOutputSchema().getChoiceType(References.BLOCK_ENTITY, "minecraft:furnace");
    Type<?> newBlastFurnaceFinder = getOutputSchema().getChoiceType(References.BLOCK_ENTITY, "minecraft:blast_furnace");
    Type<?> newSmokerFinder = getOutputSchema().getChoiceType(References.BLOCK_ENTITY, "minecraft:smoker");
    Type<?> oldEntityType = getInputSchema().getType(References.BLOCK_ENTITY);
    Type<?> newEntityType = getOutputSchema().getType(References.BLOCK_ENTITY);
    return fixTypeEverywhereTyped("FurnaceRecipesFix", oldEntityType, newEntityType, input -> 
        
        input.updateTyped(oldFurnaceFinder, newFurnaceType, furnace -> updateFurnaceContents(recipeType, replacedType, furnace))
        .updateTyped(oldBlastFurnaceFinder, newBlastFurnaceFinder, blastFurnace -> updateFurnaceContents(recipeType, replacedType, blastFurnace))
        .updateTyped(oldSmokerFinder, newSmokerFinder, smoker -> updateFurnaceContents(recipeType, replacedType, smoker)));
  }
  
  private <R> Typed<?> updateFurnaceContents(Type<R> recipeType, Type<Pair<Either<Pair<List<Pair<R, Integer>>, Dynamic<?>>, Unit>, Dynamic<?>>> replacedType, Typed<?> input) {
    Dynamic<?> tag = (Dynamic)input.getOrCreate(DSL.remainderFinder());
    int recipesUsedSize = tag.get("RecipesUsedSize").asInt(0);
    tag = tag.remove("RecipesUsedSize");
    List<Pair<R, Integer>> results = Lists.newArrayList();
    for (int i = 0; i < recipesUsedSize; i++) {
      String locationKey = "RecipeLocation" + i;
      String amountKey = "RecipeAmount" + i;
      Optional<? extends Dynamic<?>> maybeLocation = tag.get(locationKey).result();
      int amount = tag.get(amountKey).asInt(0);
      if (amount > 0)
        maybeLocation.ifPresent(location -> {
              Optional<? extends Pair<R, ? extends Dynamic<?>>> parseResult = recipeType.read(location).result();
              parseResult.ifPresent(r -> results.add(Pair.of(r.getFirst(), Integer.valueOf(amount))));
            }); 
      tag = tag.remove(locationKey).remove(amountKey);
    } 
    return input.set(DSL.remainderFinder(), replacedType, Pair.of(Either.left(Pair.of(results, tag.emptyMap())), tag));
  }
}
