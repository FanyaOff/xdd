package net.minecraft.world.level.levelgen.structure.templatesystem.rule.blockentity;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

public interface RuleBlockEntityModifierType<P extends RuleBlockEntityModifier> {
  public static final RuleBlockEntityModifierType<Clear> CLEAR = register("clear", Clear.CODEC);
  
  public static final RuleBlockEntityModifierType<Passthrough> PASSTHROUGH = register("passthrough", Passthrough.CODEC);
  
  public static final RuleBlockEntityModifierType<AppendStatic> APPEND_STATIC = register("append_static", AppendStatic.CODEC);
  
  public static final RuleBlockEntityModifierType<AppendLoot> APPEND_LOOT = register("append_loot", AppendLoot.CODEC);
  
  MapCodec<P> codec();
  
  private static <P extends RuleBlockEntityModifier> RuleBlockEntityModifierType<P> register(String id, MapCodec<P> codec) {
    return (RuleBlockEntityModifierType<P>)Registry.<RuleBlockEntityModifierType<?>>register(BuiltInRegistries.RULE_BLOCK_ENTITY_MODIFIER, id, () -> codec);
  }
}
