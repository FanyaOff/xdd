package net.minecraft.world.level.levelgen.structure.templatesystem;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function4;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

public class LinearPosTest extends PosRuleTest {
  public static final MapCodec<LinearPosTest> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        Codec.FLOAT.optionalFieldOf("min_chance", Float.valueOf(0.0F)).forGetter(p -> p.minChance), (App)
        Codec.FLOAT.optionalFieldOf("max_chance", Float.valueOf(0.0F)).forGetter(p -> p.maxChance), (App)
        Codec.INT.optionalFieldOf("min_dist", Integer.valueOf(0)).forGetter(p -> p.minDist), (App)
        Codec.INT.optionalFieldOf("max_dist", Integer.valueOf(0)).forGetter(p -> p.maxDist))
      .apply((Applicative)i, LinearPosTest::new));
  
  private final float minChance;
  
  private final float maxChance;
  
  private final int minDist;
  
  private final int maxDist;
  
  public LinearPosTest(float minChance, float maxChance, int minDist, int maxDist) {
    if (minDist >= maxDist)
      throw new IllegalArgumentException("Invalid range: [" + minDist + "," + maxDist + "]"); 
    this.minChance = minChance;
    this.maxChance = maxChance;
    this.minDist = minDist;
    this.maxDist = maxDist;
  }
  
  public boolean test(BlockPos inTemplatePos, BlockPos worldPos, BlockPos worldReference, RandomSource random) {
    int dist = worldPos.distManhattan(worldReference);
    float rnd = random.nextFloat();
    return (rnd <= Mth.clampedLerp(Mth.inverseLerp((float)dist, (float)this.minDist, (float)this.maxDist), this.minChance, this.maxChance));
  }
  
  protected PosRuleTestType<?> getType() {
    return PosRuleTestType.LINEAR_POS_TEST;
  }
}
