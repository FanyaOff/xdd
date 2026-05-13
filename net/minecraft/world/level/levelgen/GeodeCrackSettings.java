package net.minecraft.world.level.levelgen;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function3;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.levelgen.feature.configurations.GeodeConfiguration;

public class GeodeCrackSettings {
  public static final Codec<GeodeCrackSettings> CODEC = RecordCodecBuilder.create(i -> i.group((App)
        GeodeConfiguration.CHANCE_RANGE.optionalFieldOf("generate_crack_chance", Double.valueOf(1.0D)).forGetter(c -> c.generateCrackChance), 
        (App)Codec.doubleRange(0.0D, 5.0D).optionalFieldOf("base_crack_size", Double.valueOf(2.0D)).forGetter(c -> c.baseCrackSize), 
        (App)Codec.intRange(0, 10).optionalFieldOf("crack_point_offset", Integer.valueOf(2)).forGetter(c -> c.crackPointOffset))
      .apply((Applicative)i, GeodeCrackSettings::new));
  
  public final double generateCrackChance;
  
  public final double baseCrackSize;
  
  public final int crackPointOffset;
  
  public GeodeCrackSettings(double generateCrackChance, double baseCrackSize, int crackPointOffset) {
    this.generateCrackChance = generateCrackChance;
    this.baseCrackSize = baseCrackSize;
    this.crackPointOffset = crackPointOffset;
  }
}
