package net.minecraft.world.level.levelgen.structure.templatesystem.rule.blockentity;

import com.mojang.serialization.MapCodec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;

public class Clear implements RuleBlockEntityModifier {
  private static final Clear INSTANCE = new Clear();
  
  public static final MapCodec<Clear> CODEC = MapCodec.unit(INSTANCE);
  
  public CompoundTag apply(RandomSource random, CompoundTag existingTag) {
    return new CompoundTag();
  }
  
  public RuleBlockEntityModifierType<?> getType() {
    return RuleBlockEntityModifierType.CLEAR;
  }
}
