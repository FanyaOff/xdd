package net.minecraft.world.level.levelgen.structure.templatesystem.rule.blockentity;

import com.mojang.serialization.MapCodec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;

public class Passthrough implements RuleBlockEntityModifier {
  public static final Passthrough INSTANCE = new Passthrough();
  
  public static final MapCodec<Passthrough> CODEC = MapCodec.unit(INSTANCE);
  
  public CompoundTag apply(RandomSource random, CompoundTag existingTag) {
    return existingTag;
  }
  
  public RuleBlockEntityModifierType<?> getType() {
    return RuleBlockEntityModifierType.PASSTHROUGH;
  }
}
