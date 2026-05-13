package net.minecraft.world.item.slot;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Objects;
import java.util.function.BiFunction;
import net.minecraft.world.level.storage.loot.ContainerComponentManipulator;
import net.minecraft.world.level.storage.loot.ContainerComponentManipulators;

public class ContentsSlotSource extends TransformedSlotSource {
  public static final MapCodec<ContentsSlotSource> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> commonFields(i).and((App)
        ContainerComponentManipulators.CODEC.fieldOf("component").forGetter(t -> t.component))
      .apply((Applicative)i, ContentsSlotSource::new));
  
  private final ContainerComponentManipulator<?> component;
  
  private ContentsSlotSource(SlotSource slotSource, ContainerComponentManipulator<?> component) {
    super(slotSource);
    this.component = component;
  }
  
  public MapCodec<ContentsSlotSource> codec() {
    return MAP_CODEC;
  }
  
  protected SlotCollection transform(SlotCollection slots) {
    Objects.requireNonNull(this.component);
    return slots.flatMap(this.component::getSlots);
  }
}
