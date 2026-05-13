package net.minecraft.data.recipes;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Sets;
import com.mojang.datafixers.util.Pair;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.stream.Stream;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.advancements.predicates.MinMaxBounds;
import net.minecraft.advancements.triggers.BredAnimalsTrigger;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.advancements.triggers.Criterion;
import net.minecraft.advancements.triggers.EnterBlockTrigger;
import net.minecraft.advancements.triggers.ImpossibleTrigger;
import net.minecraft.advancements.triggers.InventoryChangeTrigger;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.BlockFamilies;
import net.minecraft.data.BlockFamily;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.HoneycombItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SuspiciousStewEffects;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.BannerDuplicateRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.DyeRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.equipment.trim.TrimPattern;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SuspiciousEffectHolder;

public abstract class RecipeProvider {
  protected final HolderLookup.Provider registries;
  
  private final HolderGetter<Item> items;
  
  protected final RecipeOutput output;
  
  protected RecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
    this.registries = registries;
    this.items = registries.lookupOrThrow(Registries.ITEM);
    this.output = output;
  }
  
  @FunctionalInterface
  private static interface FamilyCraftingRecipeProvider {
    RecipeBuilder create(RecipeProvider param1RecipeProvider, ItemLike param1ItemLike1, ItemLike param1ItemLike2);
  }
  
  @FunctionalInterface
  private static interface FamilyStonecutterRecipeProvider {
    void create(RecipeProvider param1RecipeProvider, ItemLike param1ItemLike1, ItemLike param1ItemLike2);
  }
  
  protected static abstract class Runner implements DataProvider {
    private final PackOutput packOutput;
    
    private final CompletableFuture<HolderLookup.Provider> registries;
    
    protected Runner(PackOutput packOutput, CompletableFuture<HolderLookup.Provider> registries) {
      this.packOutput = packOutput;
      this.registries = registries;
    }
    
    public final CompletableFuture<?> run(final CachedOutput cache) {
      return this.registries.thenCompose(registries -> {
            final PackOutput.PathProvider recipePathProvider = this.packOutput.createRegistryElementsPathProvider(Registries.RECIPE);
            final PackOutput.PathProvider advancementPathProvider = this.packOutput.createRegistryElementsPathProvider(Registries.ADVANCEMENT);
            final Set<ResourceKey<Recipe<?>>> allRecipes = Sets.newHashSet();
            final List<CompletableFuture<?>> tasks = new ArrayList<>();
            RecipeOutput recipeOutput = new RecipeOutput(this) {
                public void accept(ResourceKey<Recipe<?>> id, Recipe<?> recipe, AdvancementHolder advancementHolder) {
                  if (!allRecipes.add(id))
                    throw new IllegalStateException("Duplicate recipe " + String.valueOf(id.identifier())); 
                  saveRecipe(id, recipe);
                  if (advancementHolder != null)
                    saveAdvancement(advancementHolder); 
                }
                
                public Advancement.Builder advancement() {
                  return Advancement.Builder.recipeAdvancement().parent(RecipeBuilder.ROOT_RECIPE_ADVANCEMENT);
                }
                
                public void includeRootAdvancement() {
                  AdvancementHolder root = Advancement.Builder.recipeAdvancement().addCriterion("impossible", CriteriaTriggers.IMPOSSIBLE.createCriterion(new ImpossibleTrigger.TriggerInstance())).build(RecipeBuilder.ROOT_RECIPE_ADVANCEMENT);
                  saveAdvancement(root);
                }
                
                private void saveRecipe(ResourceKey<Recipe<?>> id, Recipe<?> recipe) {
                  tasks.add(DataProvider.saveStable(cache, registries, Recipe.CODEC, recipe, recipePathProvider.json(id.identifier())));
                }
                
                private void saveAdvancement(AdvancementHolder advancementHolder) {
                  tasks.add(DataProvider.saveStable(cache, registries, Advancement.CODEC, advancementHolder.value(), advancementPathProvider.json(advancementHolder.id())));
                }
              };
            createRecipeProvider(registries, recipeOutput).buildRecipes();
            return CompletableFuture.allOf((CompletableFuture[])tasks.toArray(x$0 -> new CompletableFuture[x$0]));
          });
    }
    
    protected abstract RecipeProvider createRecipeProvider(HolderLookup.Provider param1Provider, RecipeOutput param1RecipeOutput);
  }
  
  class null implements RecipeOutput {
    null(RecipeProvider.Runner this$0) {}
    
    public void accept(ResourceKey<Recipe<?>> id, Recipe<?> recipe, AdvancementHolder advancementHolder) {
      if (!allRecipes.add(id))
        throw new IllegalStateException("Duplicate recipe " + String.valueOf(id.identifier())); 
      saveRecipe(id, recipe);
      if (advancementHolder != null)
        saveAdvancement(advancementHolder); 
    }
    
    public Advancement.Builder advancement() {
      return Advancement.Builder.recipeAdvancement().parent(RecipeBuilder.ROOT_RECIPE_ADVANCEMENT);
    }
    
    public void includeRootAdvancement() {
      AdvancementHolder root = Advancement.Builder.recipeAdvancement().addCriterion("impossible", CriteriaTriggers.IMPOSSIBLE.createCriterion(new ImpossibleTrigger.TriggerInstance())).build(RecipeBuilder.ROOT_RECIPE_ADVANCEMENT);
      saveAdvancement(root);
    }
    
    private void saveRecipe(ResourceKey<Recipe<?>> id, Recipe<?> recipe) {
      tasks.add(DataProvider.saveStable(cache, registries, Recipe.CODEC, recipe, recipePathProvider.json(id.identifier())));
    }
    
    private void saveAdvancement(AdvancementHolder advancementHolder) {
      tasks.add(DataProvider.saveStable(cache, registries, Advancement.CODEC, advancementHolder.value(), advancementPathProvider.json(advancementHolder.id())));
    }
  }
  
  protected void generateForEnabledBlockFamilies(FeatureFlagSet flagSet) {
    BlockFamilies.getAllFamilies()
      .forEach(family -> generateRecipes(family, flagSet));
  }
  
  protected void oneToOneConversionRecipe(ItemLike product, ItemLike resource, String group) {
    oneToOneConversionRecipe(product, resource, group, 1);
  }
  
  protected void oneToOneConversionRecipe(ItemLike product, ItemLike resource, String group, int productCount) {
    shapeless(RecipeCategory.MISC, product, productCount)
      .requires(resource)
      .group(group)
      .unlockedBy(getHasName(resource), has(resource))
      .save(this.output, getConversionRecipeName(product, resource));
  }
  
  protected void oreSmelting(List<ItemLike> smeltables, RecipeCategory craftingCategory, CookingBookCategory cookingCategory, ItemLike result, float experience, int cookingTime, String group) {
    oreCooking(net.minecraft.world.item.crafting.SmeltingRecipe::new, smeltables, craftingCategory, cookingCategory, result, experience, cookingTime, group, "_from_smelting");
  }
  
  protected void oreBlasting(List<ItemLike> smeltables, RecipeCategory craftingCategory, CookingBookCategory cookingCategory, ItemLike result, float experience, int cookingTime, String group) {
    oreCooking(net.minecraft.world.item.crafting.BlastingRecipe::new, smeltables, craftingCategory, cookingCategory, result, experience, cookingTime, group, "_from_blasting");
  }
  
  private <T extends AbstractCookingRecipe> void oreCooking(AbstractCookingRecipe.Factory<T> factory, List<ItemLike> smeltables, RecipeCategory craftingCategory, CookingBookCategory cookingCategory, ItemLike result, float experience, int cookingTime, String group, String fromDesc) {
    for (ItemLike item : smeltables)
      SimpleCookingRecipeBuilder.<T>generic(Ingredient.of(item), craftingCategory, cookingCategory, result, experience, cookingTime, factory)
        .group(group)
        .unlockedBy(getHasName(item), has(item))
        .save(this.output, getItemName(result) + getItemName(result) + "_" + fromDesc); 
  }
  
  protected void netheriteSmithing(Item base, RecipeCategory category, Item result) {
    SmithingTransformRecipeBuilder.smithing(Ingredient.of(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE), Ingredient.of(base), tag(ItemTags.NETHERITE_TOOL_MATERIALS), category, result)
      .unlocks("has_netherite_ingot", has(ItemTags.NETHERITE_TOOL_MATERIALS))
      .save(this.output, getItemName(result) + "_smithing");
  }
  
  protected void trimSmithing(Item trimTemplate, ResourceKey<TrimPattern> patternId, ResourceKey<Recipe<?>> id) {
    Holder.Reference<TrimPattern> pattern = this.registries.<TrimPattern>lookupOrThrow(Registries.TRIM_PATTERN).getOrThrow(patternId);
    SmithingTrimRecipeBuilder.smithingTrim(Ingredient.of(trimTemplate), tag(ItemTags.TRIMMABLE_ARMOR), tag(ItemTags.TRIM_MATERIALS), pattern, RecipeCategory.MISC)
      .unlocks("has_smithing_trim_template", has(trimTemplate))
      .save(this.output, id);
  }
  
  protected void twoByTwoPacker(RecipeCategory category, ItemLike result, ItemLike ingredient) {
    shaped(category, result, 1)
      .define(Character.valueOf('#'), ingredient)
      .pattern("##")
      .pattern("##")
      .unlockedBy(getHasName(ingredient), has(ingredient))
      .save(this.output);
  }
  
  protected void threeByThreePacker(RecipeCategory category, ItemLike result, ItemLike ingredient, String unlockedBy) {
    shapeless(category, result)
      .requires(ingredient, 9)
      .unlockedBy(unlockedBy, has(ingredient))
      .save(this.output);
  }
  
  protected void threeByThreePacker(RecipeCategory category, ItemLike result, ItemLike ingredient) {
    threeByThreePacker(category, result, ingredient, getHasName(ingredient));
  }
  
  protected void planksFromLog(ItemLike result, TagKey<Item> logs, int count) {
    shapeless(RecipeCategory.BUILDING_BLOCKS, result, count)
      .requires(logs)
      .group("planks")
      .unlockedBy("has_log", has(logs))
      .save(this.output);
  }
  
  protected void planksFromLogs(ItemLike result, TagKey<Item> logs, int count) {
    shapeless(RecipeCategory.BUILDING_BLOCKS, result, count)
      .requires(logs)
      .group("planks")
      .unlockedBy("has_logs", has(logs))
      .save(this.output);
  }
  
  protected void woodFromLogs(ItemLike result, ItemLike log) {
    shaped(RecipeCategory.BUILDING_BLOCKS, result, 3)
      .define(Character.valueOf('#'), log)
      .pattern("##")
      .pattern("##")
      .group("bark")
      .unlockedBy("has_log", has(log))
      .save(this.output);
  }
  
  protected void woodenBoat(ItemLike result, ItemLike planks) {
    shaped(RecipeCategory.TRANSPORTATION, result)
      .define(Character.valueOf('#'), planks)
      .pattern("# #")
      .pattern("###")
      .group("boat")
      .unlockedBy("in_water", insideOf(Blocks.WATER))
      .save(this.output);
  }
  
  protected void chestBoat(ItemLike chestBoat, ItemLike boat) {
    shapeless(RecipeCategory.TRANSPORTATION, chestBoat)
      .requires(Blocks.CHEST)
      .requires(boat)
      .group("chest_boat")
      .unlockedBy("has_boat", has(ItemTags.BOATS))
      .save(this.output);
  }
  
  private RecipeBuilder buttonBuilder(ItemLike result, Ingredient base) {
    return shapeless(RecipeCategory.REDSTONE, result)
      .requires(base);
  }
  
  protected RecipeBuilder doorBuilder(ItemLike result, Ingredient base) {
    return shaped(RecipeCategory.REDSTONE, result, 3)
      .define(Character.valueOf('#'), base)
      .pattern("##")
      .pattern("##")
      .pattern("##");
  }
  
  private RecipeBuilder fenceBuilder(ItemLike result, Ingredient base) {
    int count = (result == Blocks.NETHER_BRICK_FENCE) ? 6 : 3;
    Item base2 = (result == Blocks.NETHER_BRICK_FENCE) ? Items.NETHER_BRICK : Items.STICK;
    return shaped(RecipeCategory.DECORATIONS, result, count)
      .define(Character.valueOf('W'), base)
      .define(Character.valueOf('#'), base2)
      .pattern("W#W")
      .pattern("W#W");
  }
  
  private RecipeBuilder fenceGateBuilder(ItemLike result, Ingredient planks) {
    return shaped(RecipeCategory.REDSTONE, result)
      .define(Character.valueOf('#'), Items.STICK)
      .define(Character.valueOf('W'), planks)
      .pattern("#W#")
      .pattern("#W#");
  }
  
  protected void pressurePlate(ItemLike result, ItemLike base) {
    pressurePlateBuilder(RecipeCategory.REDSTONE, result, Ingredient.of(base))
      .unlockedBy(getHasName(base), has(base))
      .save(this.output);
  }
  
  private RecipeBuilder pressurePlateBuilder(RecipeCategory category, ItemLike result, Ingredient base) {
    return shaped(category, result)
      .define(Character.valueOf('#'), base)
      .pattern("##");
  }
  
  protected void slab(RecipeCategory category, ItemLike result, ItemLike base) {
    slabBuilder(category, result, Ingredient.of(base))
      .unlockedBy(getHasName(base), has(base))
      .save(this.output);
  }
  
  protected void shelf(ItemLike result, ItemLike strippedLogs) {
    shaped(RecipeCategory.DECORATIONS, result, 6)
      .define(Character.valueOf('#'), strippedLogs)
      .pattern("###")
      .pattern("   ")
      .pattern("###")
      .group("shelf")
      .unlockedBy(getHasName(strippedLogs), has(strippedLogs))
      .save(this.output);
  }
  
  protected RecipeBuilder slabBuilder(RecipeCategory category, ItemLike result, Ingredient base) {
    return shaped(category, result, 6)
      .define(Character.valueOf('#'), base)
      .pattern("###");
  }
  
  protected RecipeBuilder stairBuilder(ItemLike result, Ingredient base) {
    return shaped(RecipeCategory.BUILDING_BLOCKS, result, 4)
      .define(Character.valueOf('#'), base)
      .pattern("#  ")
      .pattern("## ")
      .pattern("###");
  }
  
  protected RecipeBuilder trapdoorBuilder(ItemLike result, Ingredient base) {
    return shaped(RecipeCategory.REDSTONE, result, 2)
      .define(Character.valueOf('#'), base)
      .pattern("###")
      .pattern("###");
  }
  
  private RecipeBuilder signBuilder(ItemLike result, Ingredient planks) {
    return shaped(RecipeCategory.DECORATIONS, result, 3)
      .group("sign")
      .define(Character.valueOf('#'), planks)
      .define(Character.valueOf('X'), Items.STICK)
      .pattern("###")
      .pattern("###")
      .pattern(" X ");
  }
  
  protected RecipeBuilder hangingSignBuilder(ItemLike result, Ingredient ingredient) {
    return shaped(RecipeCategory.DECORATIONS, result, 6)
      .group("hanging_sign")
      .define(Character.valueOf('#'), ingredient)
      .define(Character.valueOf('X'), Items.IRON_CHAIN)
      .pattern("X X")
      .pattern("###")
      .pattern("###");
  }
  
  protected void colorItemWithDye(List<Item> dyes, List<Item> items, String groupName, RecipeCategory category) {
    colorWithDye(dyes, items, null, groupName, category);
  }
  
  protected void colorWithDye(List<Item> dyes, List<Item> dyedItems, Item uncoloredItem, String groupName, RecipeCategory category) {
    for (int dyeIndex = 0; dyeIndex < dyes.size(); dyeIndex++) {
      Item dye = dyes.get(dyeIndex);
      Item dyedItem = dyedItems.get(dyeIndex);
      Stream<Item> sourceItems = dyedItems.stream().filter(b -> !b.equals(dyedItem));
      if (uncoloredItem != null)
        sourceItems = Stream.concat(sourceItems, Stream.of(uncoloredItem)); 
      shapeless(category, dyedItem)
        .requires(dye)
        .requires(Ingredient.of(sourceItems))
        .group(groupName)
        .unlockedBy("has_needed_dye", has(dye))
        .save(this.output, "dye_" + getItemName(dyedItem));
    } 
  }
  
  protected void carpet(ItemLike result, ItemLike sourceItem) {
    shaped(RecipeCategory.DECORATIONS, result, 3)
      .define(Character.valueOf('#'), sourceItem)
      .pattern("##")
      .group("carpet")
      .unlockedBy(getHasName(sourceItem), has(sourceItem))
      .save(this.output);
  }
  
  protected void bedFromPlanksAndWool(ItemLike result, ItemLike wool) {
    shaped(RecipeCategory.DECORATIONS, result)
      .define(Character.valueOf('#'), wool)
      .define(Character.valueOf('X'), ItemTags.PLANKS)
      .pattern("###")
      .pattern("XXX")
      .group("bed")
      .unlockedBy(getHasName(wool), has(wool))
      .save(this.output);
  }
  
  protected void banner(ItemLike result, ItemLike wool) {
    shaped(RecipeCategory.DECORATIONS, result)
      .define(Character.valueOf('#'), wool)
      .define(Character.valueOf('|'), Items.STICK)
      .pattern("###")
      .pattern("###")
      .pattern(" | ")
      .group("banner")
      .unlockedBy(getHasName(wool), has(wool))
      .save(this.output);
    SpecialRecipeBuilder.special(() -> new BannerDuplicateRecipe(Ingredient.of(result), new ItemStackTemplate(result.asItem())))
      .save(this.output, getItemName(result) + "_duplicate");
  }
  
  protected void stainedGlassFromGlassAndDye(ItemLike result, ItemLike dye) {
    shaped(RecipeCategory.BUILDING_BLOCKS, result, 8)
      .define(Character.valueOf('#'), Blocks.GLASS)
      .define(Character.valueOf('X'), dye)
      .pattern("###")
      .pattern("#X#")
      .pattern("###")
      .group("stained_glass")
      .unlockedBy("has_glass", has(Blocks.GLASS))
      .save(this.output);
  }
  
  protected void dryGhast(ItemLike result) {
    shaped(RecipeCategory.BUILDING_BLOCKS, result, 1)
      .define(Character.valueOf('#'), Items.GHAST_TEAR)
      .define(Character.valueOf('X'), Items.SOUL_SAND)
      .pattern("###")
      .pattern("#X#")
      .pattern("###")
      .group("dry_ghast")
      .unlockedBy(getHasName(Items.GHAST_TEAR), has(Items.GHAST_TEAR))
      .save(this.output);
  }
  
  protected void harness(ItemLike result, ItemLike wool) {
    shaped(RecipeCategory.COMBAT, result)
      .define(Character.valueOf('#'), wool)
      .define(Character.valueOf('G'), Items.GLASS)
      .define(Character.valueOf('L'), Items.LEATHER)
      .pattern("LLL")
      .pattern("G#G")
      .group("harness")
      .unlockedBy("has_dried_ghast", has(Blocks.DRIED_GHAST))
      .save(this.output);
  }
  
  protected void stainedGlassPaneFromStainedGlass(ItemLike result, ItemLike stainedGlass) {
    shaped(RecipeCategory.DECORATIONS, result, 16)
      .define(Character.valueOf('#'), stainedGlass)
      .pattern("###")
      .pattern("###")
      .group("stained_glass_pane")
      .unlockedBy("has_glass", has(stainedGlass))
      .save(this.output);
  }
  
  protected void stainedGlassPaneFromGlassPaneAndDye(ItemLike result, ItemLike dye) {
    shaped(RecipeCategory.DECORATIONS, result, 8)
      .define(Character.valueOf('#'), Blocks.GLASS_PANE)
      .define(Character.valueOf('$'), dye)
      .pattern("###")
      .pattern("#$#")
      .pattern("###")
      .group("stained_glass_pane")
      .unlockedBy("has_glass_pane", has(Blocks.GLASS_PANE))
      .unlockedBy(getHasName(dye), has(dye))
      .save(this.output, getConversionRecipeName(result, Blocks.GLASS_PANE));
  }
  
  protected void coloredTerracottaFromTerracottaAndDye(ItemLike result, ItemLike dye) {
    shaped(RecipeCategory.BUILDING_BLOCKS, result, 8)
      .define(Character.valueOf('#'), Blocks.TERRACOTTA)
      .define(Character.valueOf('X'), dye)
      .pattern("###")
      .pattern("#X#")
      .pattern("###")
      .group("stained_terracotta")
      .unlockedBy("has_terracotta", has(Blocks.TERRACOTTA))
      .save(this.output);
  }
  
  protected void concretePowder(ItemLike result, ItemLike dye) {
    shapeless(RecipeCategory.BUILDING_BLOCKS, result, 8)
      .requires(dye)
      .requires(Blocks.SAND, 4)
      .requires(Blocks.GRAVEL, 4)
      .group("concrete_powder")
      .unlockedBy("has_sand", has(Blocks.SAND))
      .unlockedBy("has_gravel", has(Blocks.GRAVEL))
      .save(this.output);
  }
  
  protected void candle(ItemLike result, ItemLike dye) {
    shapeless(RecipeCategory.DECORATIONS, result)
      .requires(Blocks.CANDLE)
      .requires(dye)
      .group("dyed_candle")
      .unlockedBy(getHasName(dye), has(dye))
      .save(this.output);
  }
  
  protected void wall(RecipeCategory category, ItemLike result, ItemLike base) {
    wallBuilder(category, result, Ingredient.of(base))
      .unlockedBy(getHasName(base), has(base))
      .save(this.output);
  }
  
  private RecipeBuilder wallBuilder(RecipeCategory category, ItemLike result, Ingredient base) {
    return shaped(category, result, 6)
      .define(Character.valueOf('#'), base)
      .pattern("###")
      .pattern("###");
  }
  
  private RecipeBuilder bricksBuilder(RecipeCategory category, ItemLike result, Ingredient base) {
    return shaped(category, result, 4)
      .define(Character.valueOf('#'), base)
      .pattern("##")
      .pattern("##");
  }
  
  private RecipeBuilder tilesBuilder(RecipeCategory category, ItemLike result, Ingredient base) {
    return shaped(category, result, 4)
      .define(Character.valueOf('#'), base)
      .pattern("##")
      .pattern("##");
  }
  
  protected void polished(RecipeCategory category, ItemLike result, ItemLike base) {
    polishedBuilder(category, result, Ingredient.of(base))
      .unlockedBy(getHasName(base), has(base))
      .save(this.output);
  }
  
  private RecipeBuilder polishedBuilder(RecipeCategory category, ItemLike result, Ingredient base) {
    return shaped(category, result, 4)
      .define(Character.valueOf('S'), base)
      .pattern("SS")
      .pattern("SS");
  }
  
  protected void cut(RecipeCategory category, ItemLike result, ItemLike base) {
    cutBuilder(category, result, Ingredient.of(base))
      .unlockedBy(getHasName(base), has(base))
      .save(this.output);
  }
  
  private ShapedRecipeBuilder cutBuilder(RecipeCategory category, ItemLike result, Ingredient base) {
    return shaped(category, result, 4)
      .define(Character.valueOf('#'), base)
      .pattern("##")
      .pattern("##");
  }
  
  protected void chiseled(RecipeCategory category, ItemLike result, ItemLike base) {
    chiseledBuilder(category, result, Ingredient.of(base))
      .unlockedBy(getHasName(base), has(base))
      .save(this.output);
  }
  
  protected void mosaicBuilder(RecipeCategory category, ItemLike result, ItemLike base) {
    shaped(category, result)
      .define(Character.valueOf('#'), base)
      .pattern("#")
      .pattern("#")
      .unlockedBy(getHasName(base), has(base))
      .save(this.output);
  }
  
  protected ShapedRecipeBuilder chiseledBuilder(RecipeCategory category, ItemLike result, Ingredient base) {
    return shaped(category, result)
      .define(Character.valueOf('#'), base)
      .pattern("#")
      .pattern("#");
  }
  
  protected void stonecutterResultFromBase(RecipeCategory category, ItemLike result, ItemLike base) {
    stonecutterResultFromBase(category, result, base, 1);
  }
  
  protected void stonecutterResultFromBase(RecipeCategory category, ItemLike result, ItemLike base, int count) {
    SingleItemRecipeBuilder.stonecutting(Ingredient.of(base), category, result, count)
      .unlockedBy(getHasName(base), has(base))
      .save(this.output, getConversionRecipeName(result, base) + "_stonecutting");
  }
  
  private void smeltingResultFromBase(ItemLike result, ItemLike base) {
    SimpleCookingRecipeBuilder.smelting(Ingredient.of(base), RecipeCategory.BUILDING_BLOCKS, CookingBookCategory.BLOCKS, result, 0.1F, 200)
      .unlockedBy(getHasName(base), has(base))
      .save(this.output);
  }
  
  protected void nineBlockStorageRecipes(RecipeCategory unpackedFormCategory, ItemLike unpackedForm, RecipeCategory packedFormCategory, ItemLike packedForm) {
    nineBlockStorageRecipes(unpackedFormCategory, unpackedForm, packedFormCategory, packedForm, getSimpleRecipeName(packedForm), null, getSimpleRecipeName(unpackedForm), null);
  }
  
  protected void nineBlockStorageRecipesWithCustomPacking(RecipeCategory unpackedFormCategory, ItemLike unpackedForm, RecipeCategory packedFormCategory, ItemLike packedForm, String packingRecipeId, String packingRecipeGroup) {
    nineBlockStorageRecipes(unpackedFormCategory, unpackedForm, packedFormCategory, packedForm, packingRecipeId, packingRecipeGroup, getSimpleRecipeName(unpackedForm), null);
  }
  
  protected void nineBlockStorageRecipesRecipesWithCustomUnpacking(RecipeCategory unpackedFormCategory, ItemLike unpackedForm, RecipeCategory packedFormCategory, ItemLike packedForm, String unpackingRecipeId, String unpackingRecipeGroup) {
    nineBlockStorageRecipes(unpackedFormCategory, unpackedForm, packedFormCategory, packedForm, getSimpleRecipeName(packedForm), null, unpackingRecipeId, unpackingRecipeGroup);
  }
  
  private void nineBlockStorageRecipes(RecipeCategory unpackedFormCategory, ItemLike unpackedForm, RecipeCategory packedFormCategory, ItemLike packedForm, String packingRecipeId, String packingRecipeGroup, String unpackingRecipeId, String unpackingRecipeGroup) {
    shapeless(unpackedFormCategory, unpackedForm, 9)
      .requires(packedForm)
      .group(unpackingRecipeGroup)
      .unlockedBy(getHasName(packedForm), has(packedForm))
      .save(this.output, ResourceKey.create(Registries.RECIPE, Identifier.parse(unpackingRecipeId)));
    shaped(packedFormCategory, packedForm)
      .define(Character.valueOf('#'), unpackedForm)
      .pattern("###")
      .pattern("###")
      .pattern("###")
      .group(packingRecipeGroup)
      .unlockedBy(getHasName(unpackedForm), has(unpackedForm))
      .save(this.output, ResourceKey.create(Registries.RECIPE, Identifier.parse(packingRecipeId)));
  }
  
  protected void copySmithingTemplate(ItemLike smithingTemplate, ItemLike baseMaterial) {
    shaped(RecipeCategory.MISC, smithingTemplate, 2)
      .define(Character.valueOf('#'), Items.DIAMOND)
      .define(Character.valueOf('C'), baseMaterial)
      .define(Character.valueOf('S'), smithingTemplate)
      .pattern("#S#")
      .pattern("#C#")
      .pattern("###")
      .unlockedBy(getHasName(smithingTemplate), has(smithingTemplate))
      .save(this.output);
  }
  
  protected void copySmithingTemplate(ItemLike smithingTemplate, Ingredient baseMaterials) {
    shaped(RecipeCategory.MISC, smithingTemplate, 2)
      .define(Character.valueOf('#'), Items.DIAMOND)
      .define(Character.valueOf('C'), baseMaterials)
      .define(Character.valueOf('S'), smithingTemplate)
      .pattern("#S#")
      .pattern("#C#")
      .pattern("###")
      .unlockedBy(getHasName(smithingTemplate), has(smithingTemplate))
      .save(this.output);
  }
  
  protected <T extends AbstractCookingRecipe> void cookRecipes(String source, AbstractCookingRecipe.Factory<T> factory, int cookingTime) {
    simpleCookingRecipe(source, factory, cookingTime, Items.BEEF, Items.COOKED_BEEF, 0.35F);
    simpleCookingRecipe(source, factory, cookingTime, Items.CHICKEN, Items.COOKED_CHICKEN, 0.35F);
    simpleCookingRecipe(source, factory, cookingTime, Items.COD, Items.COOKED_COD, 0.35F);
    simpleCookingRecipe(source, factory, cookingTime, Items.KELP, Items.DRIED_KELP, 0.1F);
    simpleCookingRecipe(source, factory, cookingTime, Items.SALMON, Items.COOKED_SALMON, 0.35F);
    simpleCookingRecipe(source, factory, cookingTime, Items.MUTTON, Items.COOKED_MUTTON, 0.35F);
    simpleCookingRecipe(source, factory, cookingTime, Items.PORKCHOP, Items.COOKED_PORKCHOP, 0.35F);
    simpleCookingRecipe(source, factory, cookingTime, Items.POTATO, Items.BAKED_POTATO, 0.35F);
    simpleCookingRecipe(source, factory, cookingTime, Items.RABBIT, Items.COOKED_RABBIT, 0.35F);
  }
  
  private <T extends AbstractCookingRecipe> void simpleCookingRecipe(String source, AbstractCookingRecipe.Factory<T> factory, int cookingTime, ItemLike base, ItemLike result, float experience) {
    SimpleCookingRecipeBuilder.<T>generic(Ingredient.of(base), RecipeCategory.FOOD, CookingBookCategory.FOOD, result, experience, cookingTime, factory)
      .unlockedBy(getHasName(base), has(base))
      .save(this.output, getItemName(result) + "_from_" + getItemName(result));
  }
  
  protected void waxRecipes(FeatureFlagSet flagSet) {
    HoneycombItem.WAXABLES.get().forEach((block, waxedBlock) -> {
          if (!waxedBlock.requiredFeatures().isSubsetOf(flagSet))
            return; 
          Pair<RecipeCategory, String> pair = (Pair<RecipeCategory, String>)HoneycombItem.WAXED_RECIPES.getOrDefault(waxedBlock, Pair.of(RecipeCategory.BUILDING_BLOCKS, getItemName(waxedBlock)));
          RecipeCategory recipeCategory = (RecipeCategory)pair.getFirst();
          String group = (String)pair.getSecond();
          shapeless(recipeCategory, waxedBlock)
            .requires(block)
            .requires(Items.HONEYCOMB)
            .group(group)
            .unlockedBy(getHasName(block), has(block))
            .save(this.output, getConversionRecipeName(waxedBlock, Items.HONEYCOMB));
        });
  }
  
  protected void grate(Block grateBlock, Block material) {
    shaped(RecipeCategory.BUILDING_BLOCKS, grateBlock, 4)
      .define(Character.valueOf('M'), material)
      .pattern(" M ")
      .pattern("M M")
      .pattern(" M ")
      .group(getItemName(grateBlock))
      .unlockedBy(getHasName(material), has(material))
      .save(this.output);
  }
  
  protected void copperBulb(Block copperBulb, Block copperMaterial) {
    shaped(RecipeCategory.REDSTONE, copperBulb, 4)
      .define(Character.valueOf('C'), copperMaterial)
      .define(Character.valueOf('R'), Items.REDSTONE)
      .define(Character.valueOf('B'), Items.BLAZE_ROD)
      .pattern(" C ")
      .pattern("CBC")
      .pattern(" R ")
      .unlockedBy(getHasName(copperMaterial), has(copperMaterial))
      .group(getItemName(copperBulb))
      .save(this.output);
  }
  
  protected void waxedChiseled(Block result, Block material) {
    shaped(RecipeCategory.BUILDING_BLOCKS, result)
      .define(Character.valueOf('M'), material)
      .pattern(" M ")
      .pattern(" M ")
      .group(getItemName(result))
      .unlockedBy(getHasName(material), has(material))
      .save(this.output);
  }
  
  protected void suspiciousStew(Item item, SuspiciousEffectHolder effectHolder) {
    ItemStackTemplate stew = new ItemStackTemplate(Items.SUSPICIOUS_STEW, DataComponentPatch.builder()
        .<SuspiciousStewEffects>set(DataComponents.SUSPICIOUS_STEW_EFFECTS, effectHolder.getSuspiciousEffects())
        .build());
    shapeless(RecipeCategory.FOOD, stew)
      .requires(Items.BOWL)
      .requires(Items.BROWN_MUSHROOM)
      .requires(Items.RED_MUSHROOM)
      .requires(item)
      .group("suspicious_stew")
      .unlockedBy(getHasName(item), has(item))
      .save(this.output, getItemName(stew.item().value()) + "_from_" + getItemName(stew.item().value()));
  }
  
  protected void dyedItem(Item target, String group) {
    CustomCraftingRecipeBuilder.customCrafting(RecipeCategory.MISC, (commonInfo, bookInfo) -> new DyeRecipe(commonInfo, bookInfo, Ingredient.of(target), tag(ItemTags.DYES), new ItemStackTemplate(target)))
      .unlockedBy(getHasName(target), has(target))
      .group(group)
      .save(this.output, getItemName(target) + "_dyed");
  }
  
  protected void dyedShulkerBoxRecipe(Item dye, Item dyedResult) {
    TransmuteRecipeBuilder.transmute(RecipeCategory.DECORATIONS, 
        
        tag(ItemTags.SHULKER_BOXES), 
        Ingredient.of(dye), dyedResult)

      
      .group("shulker_box_dye")
      .unlockedBy("has_shulker_box", has(ItemTags.SHULKER_BOXES))
      .save(this.output);
  }
  
  protected void dyedBundleRecipe(Item dye, Item dyedResult) {
    TransmuteRecipeBuilder.transmute(RecipeCategory.TOOLS, 
        
        tag(ItemTags.BUNDLES), 
        Ingredient.of(dye), dyedResult)

      
      .group("bundle_dye")
      .unlockedBy(getHasName(dye), has(dye))
      .save(this.output);
  }
  
  protected void generateRecipes(BlockFamily family, FeatureFlagSet flagSet) {
    family.getVariants().forEach((variant, result) -> {
          if (!result.requiredFeatures().isSubsetOf(flagSet))
            return; 
          if (family.shouldGenerateCraftingRecipe()) {
            ItemLike base = getBaseBlockForCrafting(family, variant);
            generateCraftingRecipe(family, variant, result, base);
            if (variant == BlockFamily.Variant.CRACKED)
              smeltingResultFromBase(result, base); 
          } 
          if (family.shouldGenerateStonecutterRecipe()) {
            Block base = family.getBaseBlock();
            generateStonecutterRecipe(family, variant, base);
          } 
        });
  }
  
  private void generateCraftingRecipe(BlockFamily family, BlockFamily.Variant variant, Block result, ItemLike base) {
    FamilyCraftingRecipeProvider recipeFunction = SHAPE_BUILDERS.get(variant);
    if (recipeFunction != null) {
      RecipeBuilder builder = recipeFunction.create(this, result, base);
      family.getRecipeGroupPrefix().ifPresent(prefix -> builder.group(prefix + prefix));
      builder.unlockedBy(family.getRecipeUnlockedBy().orElseGet(() -> getHasName(base)), has(base));
      builder.save(this.output);
    } 
  }
  
  private void generateStonecutterRecipe(BlockFamily family, BlockFamily.Variant variant, Block base) {
    FamilyStonecutterRecipeProvider recipeFunction = STONECUTTER_RECIPE_BUILDERS.get(variant);
    if (recipeFunction != null)
      recipeFunction.create(this, family.get(variant), base); 
    if (variant == BlockFamily.Variant.POLISHED || variant == BlockFamily.Variant.CUT || variant == BlockFamily.Variant.BRICKS || variant == BlockFamily.Variant.TILES || variant == BlockFamily.Variant.COBBLED) {
      BlockFamily childVariantFamily = BlockFamilies.getFamily(family.get(variant));
      if (childVariantFamily != null)
        childVariantFamily.getVariants().forEach((childVariant, r) -> generateStonecutterRecipe(childVariantFamily, childVariant, base)); 
    } 
  }
  
  private Block getBaseBlockForCrafting(BlockFamily family, BlockFamily.Variant variant) {
    BlockFamily.Variant baseVariant = variant.getBaseVariantForCrafting();
    if (baseVariant != null) {
      if (!family.getVariants().containsKey(baseVariant))
        throw new IllegalStateException(baseVariant.name() + " is not defined for the family."); 
      return family.get(baseVariant);
    } 
    return family.getBaseBlock();
  }
  
  private static final Map<BlockFamily.Variant, FamilyCraftingRecipeProvider> SHAPE_BUILDERS = (Map<BlockFamily.Variant, FamilyCraftingRecipeProvider>)ImmutableMap.builder()
    .put(BlockFamily.Variant.BUTTON, (context, result, base) -> context.buttonBuilder(result, Ingredient.of(base)))
    .put(BlockFamily.Variant.CHISELED, (context, result, base) -> context.chiseledBuilder(RecipeCategory.BUILDING_BLOCKS, result, Ingredient.of(base)))
    .put(BlockFamily.Variant.CUT, (context, result, base) -> context.cutBuilder(RecipeCategory.BUILDING_BLOCKS, result, Ingredient.of(base)))
    .put(BlockFamily.Variant.DOOR, (context, result, base) -> context.doorBuilder(result, Ingredient.of(base)))
    .put(BlockFamily.Variant.CUSTOM_FENCE, (context, result, base) -> context.fenceBuilder(result, Ingredient.of(base)))
    .put(BlockFamily.Variant.FENCE, (context, result, base) -> context.fenceBuilder(result, Ingredient.of(base)))
    .put(BlockFamily.Variant.CUSTOM_FENCE_GATE, (context, result, base) -> context.fenceGateBuilder(result, Ingredient.of(base)))
    .put(BlockFamily.Variant.FENCE_GATE, (context, result, base) -> context.fenceGateBuilder(result, Ingredient.of(base)))
    .put(BlockFamily.Variant.SIGN, (context, result, base) -> context.signBuilder(result, Ingredient.of(base)))
    .put(BlockFamily.Variant.CUSTOM_HANGING_SIGN, (context, result, base) -> context.hangingSignBuilder(result, Ingredient.of(base)))
    .put(BlockFamily.Variant.HANGING_SIGN, (context, result, base) -> context.hangingSignBuilder(result, Ingredient.of(base)))
    .put(BlockFamily.Variant.SLAB, (context, result, base) -> context.slabBuilder(RecipeCategory.BUILDING_BLOCKS, result, Ingredient.of(base)))
    .put(BlockFamily.Variant.STAIRS, (context, result, base) -> context.stairBuilder(result, Ingredient.of(base)))
    .put(BlockFamily.Variant.PRESSURE_PLATE, (context, result, base) -> context.pressurePlateBuilder(RecipeCategory.REDSTONE, result, Ingredient.of(base)))
    .put(BlockFamily.Variant.POLISHED, (context, result, base) -> context.polishedBuilder(RecipeCategory.BUILDING_BLOCKS, result, Ingredient.of(base)))
    .put(BlockFamily.Variant.TRAPDOOR, (context, result, base) -> context.trapdoorBuilder(result, Ingredient.of(base)))
    .put(BlockFamily.Variant.WALL, (context, result, base) -> context.wallBuilder(RecipeCategory.DECORATIONS, result, Ingredient.of(base)))
    .put(BlockFamily.Variant.BRICKS, (context, result, base) -> context.bricksBuilder(RecipeCategory.BUILDING_BLOCKS, result, Ingredient.of(base)))
    .put(BlockFamily.Variant.TILES, (context, result, base) -> context.tilesBuilder(RecipeCategory.BUILDING_BLOCKS, result, Ingredient.of(base)))
    .build();
  
  private static final Map<BlockFamily.Variant, FamilyStonecutterRecipeProvider> STONECUTTER_RECIPE_BUILDERS = (Map<BlockFamily.Variant, FamilyStonecutterRecipeProvider>)ImmutableMap.builder()
    .put(BlockFamily.Variant.SLAB, (context, result, base) -> context.stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, result, base, 2))
    .put(BlockFamily.Variant.STAIRS, (context, result, base) -> context.stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, result, base, 1))
    .put(BlockFamily.Variant.BRICKS, (context, result, base) -> context.stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, result, base, 1))
    .put(BlockFamily.Variant.WALL, (context, result, base) -> context.stonecutterResultFromBase(RecipeCategory.DECORATIONS, result, base, 1))
    .put(BlockFamily.Variant.CHISELED, (context, result, base) -> context.stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, result, base, 1))
    .put(BlockFamily.Variant.POLISHED, (context, result, base) -> context.stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, result, base, 1))
    .put(BlockFamily.Variant.CUT, (context, result, base) -> context.stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, result, base, 1))
    .put(BlockFamily.Variant.TILES, (context, result, base) -> context.stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, result, base, 1))
    .put(BlockFamily.Variant.COBBLED, (context, result, base) -> context.stonecutterResultFromBase(RecipeCategory.BUILDING_BLOCKS, result, base, 1))
    .build();
  
  private static Criterion<EnterBlockTrigger.TriggerInstance> insideOf(Block block) {
    return CriteriaTriggers.ENTER_BLOCK.createCriterion(new EnterBlockTrigger.TriggerInstance(Optional.empty(), Optional.of(block.builtInRegistryHolder()), Optional.empty()));
  }
  
  protected Criterion<BredAnimalsTrigger.TriggerInstance> bredAnimal() {
    return CriteriaTriggers.BRED_ANIMALS.createCriterion(new BredAnimalsTrigger.TriggerInstance(Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty()));
  }
  
  private Criterion<InventoryChangeTrigger.TriggerInstance> has(MinMaxBounds.Ints count, ItemLike item) {
    return inventoryTrigger(ItemPredicate.Builder.item().of(this.items, new ItemLike[] { item }).withCount(count));
  }
  
  protected Criterion<InventoryChangeTrigger.TriggerInstance> has(ItemLike item) {
    return inventoryTrigger(ItemPredicate.Builder.item().of(this.items, new ItemLike[] { item }));
  }
  
  protected Criterion<InventoryChangeTrigger.TriggerInstance> has(TagKey<Item> tag) {
    return inventoryTrigger(ItemPredicate.Builder.item().of(this.items, tag));
  }
  
  private static Criterion<InventoryChangeTrigger.TriggerInstance> inventoryTrigger(ItemPredicate.Builder... predicates) {
    return inventoryTrigger((ItemPredicate[])Arrays.<ItemPredicate.Builder>stream(predicates).map(ItemPredicate.Builder::build).toArray(x$0 -> new ItemPredicate[x$0]));
  }
  
  private static Criterion<InventoryChangeTrigger.TriggerInstance> inventoryTrigger(ItemPredicate... predicates) {
    return CriteriaTriggers.INVENTORY_CHANGED.createCriterion(new InventoryChangeTrigger.TriggerInstance(Optional.empty(), InventoryChangeTrigger.TriggerInstance.Slots.ANY, List.of(predicates)));
  }
  
  protected static String getHasName(ItemLike baseBlock) {
    return "has_" + getItemName(baseBlock);
  }
  
  protected static String getItemName(ItemLike itemLike) {
    return BuiltInRegistries.ITEM.getKey(itemLike.asItem()).getPath();
  }
  
  protected static String getSimpleRecipeName(ItemLike itemLike) {
    return getItemName(itemLike);
  }
  
  protected static String getConversionRecipeName(ItemLike product, ItemLike material) {
    return getItemName(product) + "_from_" + getItemName(product);
  }
  
  protected static String getSmeltingRecipeName(ItemLike product) {
    return getItemName(product) + "_from_smelting";
  }
  
  protected static String getBlastingRecipeName(ItemLike product) {
    return getItemName(product) + "_from_blasting";
  }
  
  protected Ingredient tag(TagKey<Item> id) {
    return Ingredient.of(this.items.getOrThrow(id));
  }
  
  protected ShapedRecipeBuilder shaped(RecipeCategory category, ItemLike item) {
    return ShapedRecipeBuilder.shaped(this.items, category, item);
  }
  
  protected ShapedRecipeBuilder shaped(RecipeCategory category, ItemLike item, int count) {
    return ShapedRecipeBuilder.shaped(this.items, category, item, count);
  }
  
  protected ShapelessRecipeBuilder shapeless(RecipeCategory category, ItemStackTemplate result) {
    return ShapelessRecipeBuilder.shapeless(this.items, category, result);
  }
  
  protected ShapelessRecipeBuilder shapeless(RecipeCategory category, ItemLike item) {
    return ShapelessRecipeBuilder.shapeless(this.items, category, item);
  }
  
  protected ShapelessRecipeBuilder shapeless(RecipeCategory category, ItemLike item, int count) {
    return ShapelessRecipeBuilder.shapeless(this.items, category, item, count);
  }
  
  protected abstract void buildRecipes();
}
