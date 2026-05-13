package net.minecraft.world.item.slot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.storage.loot.LootContext;

public interface SlotSources {
  public static final Codec<SlotSource> TYPED_CODEC = BuiltInRegistries.SLOT_SOURCE_TYPE.byNameCodec().dispatch(SlotSource::codec, c -> c);
  
  public static final Codec<SlotSource> CODEC = Codec.lazyInitialized(() -> Codec.withAlternative(TYPED_CODEC, GroupSlotSource.INLINE_CODEC));
  
  static MapCodec<? extends SlotSource> bootstrap(Registry<MapCodec<? extends SlotSource>> registry) {
    Registry.register(registry, "group", GroupSlotSource.MAP_CODEC);
    Registry.register(registry, "filtered", FilteredSlotSource.MAP_CODEC);
    Registry.register(registry, "limit_slots", LimitSlotSource.MAP_CODEC);
    Registry.register(registry, "slot_range", RangeSlotSource.MAP_CODEC);
    Registry.register(registry, "contents", ContentsSlotSource.MAP_CODEC);
    return Registry.<MapCodec<? extends SlotSource>>register(registry, "empty", EmptySlotSource.MAP_CODEC);
  }
  
  static Function<LootContext, SlotCollection> group(Collection<? extends SlotSource> list) {
    SlotSource first, second;
    List<SlotSource> terms = List.copyOf(list);
    switch (terms.size()) {
      case 0:
      
      case 1:
        Objects.requireNonNull(terms.getFirst());
      case 2:
        first = terms.get(0);
        second = terms.get(1);
      default:
        break;
    } 
    return context -> {
        List<SlotCollection> collections = new ArrayList<>();
        for (SlotSource term : (Iterable<SlotSource>)terms)
          collections.add(term.provide(context)); 
        return SlotCollection.concat(collections);
      };
  }
}
