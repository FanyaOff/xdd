package net.minecraft.world.attribute;

import com.mojang.serialization.Codec;
import java.util.List;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.TriState;
import net.minecraft.world.attribute.modifier.AttributeModifier;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.level.MoonPhase;

public interface AttributeTypes {
  public static final AttributeType<Boolean> BOOLEAN = register("boolean", AttributeType.ofNotInterpolated((Codec<Boolean>)Codec.BOOL, AttributeModifier.BOOLEAN_LIBRARY));
  
  public static final AttributeType<TriState> TRI_STATE = register("tri_state", AttributeType.ofNotInterpolated(TriState.CODEC));
  
  public static final AttributeType<Float> FLOAT = register("float", AttributeType.ofInterpolated((Codec<Float>)Codec.FLOAT, AttributeModifier.FLOAT_LIBRARY, 

        
        LerpFunction.ofFloat(), 
        LerpFunction.ofFloat(), value -> 
        value));
  
  public static final AttributeType<Float> ANGLE_DEGREES = register("angle_degrees", AttributeType.ofInterpolated((Codec<Float>)Codec.FLOAT, AttributeModifier.FLOAT_LIBRARY, 

        
        LerpFunction.ofFloat(), 
        LerpFunction.ofDegrees(90.0F), value -> 
        value));
  
  public static final AttributeType<Integer> RGB_COLOR = register("rgb_color", AttributeType.ofInterpolated(ExtraCodecs.STRING_RGB_COLOR, AttributeModifier.RGB_COLOR_LIBRARY, 

        
        LerpFunction.ofColor()));
  
  public static final AttributeType<Integer> ARGB_COLOR = register("argb_color", AttributeType.ofInterpolated(ExtraCodecs.STRING_ARGB_COLOR, AttributeModifier.ARGB_COLOR_LIBRARY, 

        
        LerpFunction.ofColor()));
  
  public static final AttributeType<Integer> INTEGER = register("integer", AttributeType.ofInterpolated((Codec<Integer>)Codec.INT, AttributeModifier.INTEGER_LIBRARY, 

        
        LerpFunction.ofInteger(), 
        LerpFunction.ofInteger(), value -> 
        (float)value));
  
  public static final AttributeType<MoonPhase> MOON_PHASE = register("moon_phase", AttributeType.ofNotInterpolated(MoonPhase.CODEC));
  
  public static final AttributeType<Activity> ACTIVITY = register("activity", AttributeType.ofNotInterpolated(BuiltInRegistries.ACTIVITY.byNameCodec()));
  
  public static final AttributeType<BedRule> BED_RULE = register("bed_rule", AttributeType.ofNotInterpolated(BedRule.CODEC));
  
  public static final AttributeType<ParticleOptions> PARTICLE = register("particle", AttributeType.ofNotInterpolated(ParticleTypes.CODEC));
  
  public static final AttributeType<List<AmbientParticle>> AMBIENT_PARTICLES = register("ambient_particles", AttributeType.ofNotInterpolated(AmbientParticle.CODEC.listOf()));
  
  public static final AttributeType<BackgroundMusic> BACKGROUND_MUSIC = register("background_music", AttributeType.ofNotInterpolated(BackgroundMusic.CODEC));
  
  public static final AttributeType<AmbientSounds> AMBIENT_SOUNDS = register("ambient_sounds", AttributeType.ofNotInterpolated(AmbientSounds.CODEC));
  
  public static final Codec<AttributeType<?>> CODEC = BuiltInRegistries.ATTRIBUTE_TYPE.byNameCodec();
  
  static AttributeType<?> bootstrap(Registry<AttributeType<?>> registry) {
    return BOOLEAN;
  }
  
  static <Value> AttributeType<Value> register(String name, AttributeType<Value> type) {
    Registry.register(BuiltInRegistries.ATTRIBUTE_TYPE, Identifier.withDefaultNamespace(name), type);
    return type;
  }
}
