package net.minecraft.core.particles;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ARGB;
import net.minecraft.util.ExtraCodecs;

public class SpellParticleOption implements ParticleOptions {
  private final ParticleType<SpellParticleOption> type;
  
  private final int color;
  
  private final float power;
  
  public static MapCodec<SpellParticleOption> codec(ParticleType<SpellParticleOption> type) {
    return RecordCodecBuilder.mapCodec(i -> i.group((App)
          ExtraCodecs.RGB_COLOR_CODEC.optionalFieldOf("color", Integer.valueOf(-1)).forGetter(o -> o.color), (App)
          Codec.FLOAT.optionalFieldOf("power", Float.valueOf(1.0F)).forGetter(o -> o.power))
        .apply((Applicative)i, (color, power) -> new SpellParticleOption(type, color, power)));
  }
  
  public static StreamCodec<? super ByteBuf, SpellParticleOption> streamCodec(ParticleType<SpellParticleOption> type) {
    return StreamCodec.composite(ByteBufCodecs.INT, o -> 
        o.color, ByteBufCodecs.FLOAT, o -> 
        o.power, (color, power) -> 
        new SpellParticleOption(type, color, power));
  }
  
  private SpellParticleOption(ParticleType<SpellParticleOption> type, int color, float power) {
    this.type = type;
    this.color = color;
    this.power = power;
  }
  
  public ParticleType<SpellParticleOption> getType() {
    return this.type;
  }
  
  public float getRed() {
    return (float)ARGB.red(this.color) / 255.0F;
  }
  
  public float getGreen() {
    return (float)ARGB.green(this.color) / 255.0F;
  }
  
  public float getBlue() {
    return (float)ARGB.blue(this.color) / 255.0F;
  }
  
  public float getPower() {
    return this.power;
  }
  
  public static SpellParticleOption create(ParticleType<SpellParticleOption> type, int color, float power) {
    return new SpellParticleOption(type, color, power);
  }
  
  public static SpellParticleOption create(ParticleType<SpellParticleOption> type, float red, float green, float blue, float power) {
    return create(type, ARGB.colorFromFloat(1.0F, red, green, blue), power);
  }
}
