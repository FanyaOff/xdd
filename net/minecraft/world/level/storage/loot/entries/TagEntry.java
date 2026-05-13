package net.minecraft.world.level.storage.loot.entries;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function6;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

public class TagEntry extends LootPoolSingletonContainer {
  public static final MapCodec<TagEntry> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        (App)TagKey.codec((ResourceKey)Registries.ITEM).fieldOf("name").forGetter(e -> e.tag), (App)
        Codec.BOOL.fieldOf("expand").forGetter(e -> e.expand))
      .and(singletonFields(i)).apply((Applicative)i, TagEntry::new));
  
  private final TagKey<Item> tag;
  
  private final boolean expand;
  
  private TagEntry(TagKey<Item> tag, boolean expand, int weight, int quality, List<LootItemCondition> conditions, List<LootItemFunction> functions) {
    super(weight, quality, conditions, functions);
    this.tag = tag;
    this.expand = expand;
  }
  
  public MapCodec<TagEntry> codec() {
    return MAP_CODEC;
  }
  
  public void createItemStack(Consumer<ItemStack> output, LootContext context) {
    BuiltInRegistries.ITEM.getTagOrEmpty(this.tag).forEach(item -> output.accept(new ItemStack(item)));
  }
  
  private boolean expandTag(LootContext context, Consumer<LootPoolEntry> output) {
    if (canRun(context)) {
      for (final Holder<Item> item : BuiltInRegistries.ITEM.getTagOrEmpty(this.tag)) {
        output.accept(new LootPoolSingletonContainer.EntryBase(this) {
              public void createItemStack(Consumer<ItemStack> output, LootContext context) {
                output.accept(new ItemStack(item));
              }
            });
      } 
      return true;
    } 
    return false;
  }
  
  public boolean expand(LootContext context, Consumer<LootPoolEntry> output) {
    if (this.expand)
      return expandTag(context, output); 
    return super.expand(context, output);
  }
  
  public static LootPoolSingletonContainer.Builder<?> tagContents(TagKey<Item> tag) {
    return simpleBuilder((weight, quality, conditions, functions) -> new TagEntry(tag, false, weight, quality, conditions, functions));
  }
  
  public static LootPoolSingletonContainer.Builder<?> expandTag(TagKey<Item> tag) {
    return simpleBuilder((weight, quality, conditions, functions) -> new TagEntry(tag, true, weight, quality, conditions, functions));
  }
}
