package net.minecraft.world.item.slot;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.BiFunction;
import net.minecraft.util.ExtraCodecs;

public class LimitSlotSource extends TransformedSlotSource {
  public static final MapCodec<LimitSlotSource> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> commonFields(i).and((App)
        ExtraCodecs.POSITIVE_INT.fieldOf("limit").forGetter(t -> t.limit))
      .apply((Applicative)i, LimitSlotSource::new));
  
  private final int limit;
  
  private LimitSlotSource(SlotSource slotSource, int limit) {
    super(slotSource);
    this.limit = limit;
  }
  
  public MapCodec<LimitSlotSource> codec() {
    return MAP_CODEC;
  }
  
  protected SlotCollection transform(SlotCollection slots) {
    return slots.limit(this.limit);
  }
}
