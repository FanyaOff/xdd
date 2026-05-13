package net.minecraft.world.item.slot;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.BiFunction;
import net.minecraft.advancements.predicates.ItemPredicate;

public class FilteredSlotSource extends TransformedSlotSource {
  public static final MapCodec<FilteredSlotSource> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> commonFields(i).and((App)
        ItemPredicate.CODEC.fieldOf("item_filter").forGetter(t -> t.filter))
      .apply((Applicative)i, FilteredSlotSource::new));
  
  private final ItemPredicate filter;
  
  private FilteredSlotSource(SlotSource slotSource, ItemPredicate filter) {
    super(slotSource);
    this.filter = filter;
  }
  
  public MapCodec<FilteredSlotSource> codec() {
    return MAP_CODEC;
  }
  
  protected SlotCollection transform(SlotCollection slots) {
    return slots.filter(this.filter);
  }
}
