package net.minecraft.world.level.levelgen.structure.templatesystem.rule.blockentity;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.Function;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;

public class AppendStatic implements RuleBlockEntityModifier {
  public static final MapCodec<AppendStatic> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        CompoundTag.CODEC.fieldOf("data").forGetter(r -> r.tag))
      .apply((Applicative)i, AppendStatic::new));
  
  private final CompoundTag tag;
  
  public AppendStatic(CompoundTag tag) {
    this.tag = tag;
  }
  
  public CompoundTag apply(RandomSource random, CompoundTag existingTag) {
    return (existingTag == null) ? this.tag.copy() : existingTag.merge(this.tag);
  }
  
  public RuleBlockEntityModifierType<?> getType() {
    return RuleBlockEntityModifierType.APPEND_STATIC;
  }
}
