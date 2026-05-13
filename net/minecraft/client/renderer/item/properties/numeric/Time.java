package net.minecraft.client.renderer.item.properties.numeric;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.BiFunction;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.MoonPhase;

public class Time extends NeedleDirectionHelper implements RangeSelectItemModelProperty {
  public static final MapCodec<Time> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        Codec.BOOL.optionalFieldOf("wobble", Boolean.valueOf(true)).forGetter(NeedleDirectionHelper::wobble), (App)
        TimeSource.CODEC.fieldOf("source").forGetter(o -> o.source))
      .apply((Applicative)i, Time::new));
  
  private final TimeSource source;
  
  private final RandomSource randomSource = RandomSource.create();
  
  private final NeedleDirectionHelper.Wobbler wobbler;
  
  public Time(boolean wooble, TimeSource source) {
    super(wooble);
    this.source = source;
    this.wobbler = newWobbler(0.9F);
  }
  
  protected float calculate(ItemStack itemStack, ClientLevel level, int seed, ItemOwner owner) {
    float targetRotation = this.source.get(level, itemStack, owner, this.randomSource);
    long gameTime = level.getGameTime();
    if (this.wobbler.shouldUpdate(gameTime))
      this.wobbler.update(gameTime, targetRotation); 
    return this.wobbler.rotation();
  }
  
  public MapCodec<Time> type() {
    return MAP_CODEC;
  }
  
  public enum TimeSource implements StringRepresentable {
    RANDOM("random") {
      public float get(ClientLevel level, ItemStack itemStack, ItemOwner owner, RandomSource random) {
        return random.nextFloat();
      }
    },
    DAYTIME("daytime") {
      public float get(ClientLevel level, ItemStack itemStack, ItemOwner owner, RandomSource random) {
        return (Float)level.environmentAttributes().<Float>getValue(EnvironmentAttributes.SUN_ANGLE, owner.position()) / 360.0F;
      }
    },
    MOON_PHASE("moon_phase") {
      public float get(ClientLevel level, ItemStack itemStack, ItemOwner owner, RandomSource random) {
        return (float)((MoonPhase)level.environmentAttributes().<MoonPhase>getValue(EnvironmentAttributes.MOON_PHASE, owner.position())).index() / (float)MoonPhase.COUNT;
      }
    };
    
    public static final Codec<TimeSource> CODEC = StringRepresentable.fromEnum(TimeSource::values);
    
    private final String name;
    
    TimeSource(String name) {
      this.name = name;
    }
    
    public String getSerializedName() {
      return this.name;
    }
    
    public abstract float get(ClientLevel param1ClientLevel, ItemStack param1ItemStack, ItemOwner param1ItemOwner, RandomSource param1RandomSource);
  }
}
