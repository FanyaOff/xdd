package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.component.SuspiciousStewEffects;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class FlowerBlock extends VegetationBlock implements SuspiciousEffectHolder {
  protected static final MapCodec<SuspiciousStewEffects> EFFECTS_FIELD = SuspiciousStewEffects.CODEC.fieldOf("suspicious_stew_effects");
  
  public static final MapCodec<FlowerBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        EFFECTS_FIELD.forGetter(FlowerBlock::getSuspiciousEffects), 
        (App)propertiesCodec())
      .apply((Applicative)i, FlowerBlock::new));
  
  public MapCodec<? extends FlowerBlock> codec() {
    return CODEC;
  }
  
  private static final VoxelShape SHAPE = Block.column(6.0D, 0.0D, 10.0D);
  
  private final SuspiciousStewEffects suspiciousStewEffects;
  
  public FlowerBlock(Holder<MobEffect> suspiciousStewEffect, float effectSeconds, BlockBehaviour.Properties properties) {
    this(makeEffectList(suspiciousStewEffect, effectSeconds), properties);
  }
  
  public FlowerBlock(SuspiciousStewEffects suspiciousStewEffects, BlockBehaviour.Properties properties) {
    super(properties);
    this.suspiciousStewEffects = suspiciousStewEffects;
  }
  
  protected static SuspiciousStewEffects makeEffectList(Holder<MobEffect> suspiciousStewEffect, float effectSeconds) {
    return new SuspiciousStewEffects(List.of(new SuspiciousStewEffects.Entry(suspiciousStewEffect, 
            Mth.floor(effectSeconds * 20.0F))));
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPE.move(state.getOffset(pos));
  }
  
  public SuspiciousStewEffects getSuspiciousEffects() {
    return this.suspiciousStewEffects;
  }
  
  public MobEffectInstance getBeeInteractionEffect() {
    return null;
  }
}
