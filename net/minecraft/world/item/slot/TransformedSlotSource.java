package net.minecraft.world.item.slot;

import com.mojang.datafixers.Products;
import com.mojang.datafixers.kinds.App;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.Validatable;
import net.minecraft.world.level.storage.loot.ValidationContext;

public abstract class TransformedSlotSource implements SlotSource {
  protected final SlotSource slotSource;
  
  protected TransformedSlotSource(SlotSource slotSource) {
    this.slotSource = slotSource;
  }
  
  protected static <T extends TransformedSlotSource> Products.P1<RecordCodecBuilder.Mu<T>, SlotSource> commonFields(RecordCodecBuilder.Instance<T> i) {
    return i.group((App)
        SlotSources.CODEC.fieldOf("slot_source").forGetter(t -> t.slotSource));
  }
  
  public final SlotCollection provide(LootContext context) {
    return transform(this.slotSource.provide(context));
  }
  
  public void validate(ValidationContext context) {
    SlotSource.super.validate(context);
    Validatable.validate(context, "slot_source", this.slotSource);
  }
  
  public abstract MapCodec<? extends TransformedSlotSource> codec();
  
  protected abstract SlotCollection transform(SlotCollection paramSlotCollection);
}
