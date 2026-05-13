package net.minecraft.world.timeline;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ARGB;
import net.minecraft.util.EasingType;
import net.minecraft.util.KeyframeTrack;
import net.minecraft.util.TriState;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.attribute.modifier.BooleanModifier;
import net.minecraft.world.attribute.modifier.ColorModifier;
import net.minecraft.world.attribute.modifier.FloatModifier;
import net.minecraft.world.clock.ClockTimeMarkers;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.level.MoonPhase;
import net.minecraft.world.level.dimension.DimensionType;

public interface Timelines {
  public static final ResourceKey<Timeline> OVERWORLD_DAY = key("day");
  
  public static final ResourceKey<Timeline> MOON = key("moon");
  
  public static final ResourceKey<Timeline> VILLAGER_SCHEDULE = key("villager_schedule");
  
  public static final ResourceKey<Timeline> EARLY_GAME = key("early_game");
  
  public static final float DAY_SKY_LIGHT_LEVEL = 15.0F;
  
  public static final float NIGHT_SKY_LIGHT_LEVEL = 4.0F;
  
  public static final int NIGHT_SKY_LIGHT_COLOR = ARGB.colorFromFloat(1.0F, 0.48F, 0.48F, 1.0F);
  
  public static final float NIGHT_SKY_LIGHT_FACTOR = 0.24F;
  
  public static final int NIGHT_SKY_COLOR_MULTIPLIER = -16777216;
  
  public static final int NIGHT_FOG_COLOR_MULTIPLIER_START = ARGB.colorFromFloat(1.0F, 0.05F, 0.05F, 0.09F);
  
  public static final int NIGHT_FOG_COLOR_MULTIPLIER_END = ARGB.colorFromFloat(1.0F, 0.09F, 0.09F, 0.09F);
  
  public static final int NIGHT_CLOUD_COLOR_MULTIPLIER = ARGB.colorFromFloat(1.0F, 0.1F, 0.1F, 0.15F);
  
  static void bootstrap(BootstrapContext<Timeline> context) {
    HolderGetter<WorldClock> clocks = context.lookup(Registries.WORLD_CLOCK);
    Holder.Reference<WorldClock> overworldClock = clocks.getOrThrow(WorldClocks.OVERWORLD);
    EasingType skyAngleEase = EasingType.symmetricCubicBezier(0.362F, 0.241F);
    int nightStart = 12600;
    int nightEnd = 23401;
    int noon = 6000;
    context.register(OVERWORLD_DAY, Timeline.builder(overworldClock)
        .setPeriodTicks(24000)
        .addTimeMarker(ClockTimeMarkers.DAY, 1000, true)
        .addTimeMarker(ClockTimeMarkers.NOON, 6000, true)
        .addTimeMarker(ClockTimeMarkers.NIGHT, 13000, true)
        .addTimeMarker(ClockTimeMarkers.MIDNIGHT, 18000, true)
        .addTimeMarker(ClockTimeMarkers.WAKE_UP_FROM_SLEEP, 0)
        .addTimeMarker(ClockTimeMarkers.ROLL_VILLAGE_SIEGE, 18000)
        .<Float>addTrack(EnvironmentAttributes.SUN_ANGLE, track -> 
          track.setEasing(skyAngleEase)
          .addKeyframe(6000, Float.valueOf(360.0F))
          .addKeyframe(6000, Float.valueOf(0.0F)))
        
        .<Float>addTrack(EnvironmentAttributes.MOON_ANGLE, track -> 
          track.setEasing(skyAngleEase)
          .addKeyframe(6000, Float.valueOf(540.0F))
          .addKeyframe(6000, Float.valueOf(180.0F)))
        
        .<Float>addTrack(EnvironmentAttributes.STAR_ANGLE, track -> 
          track.setEasing(skyAngleEase)
          .addKeyframe(6000, Float.valueOf(360.0F))
          .addKeyframe(6000, Float.valueOf(0.0F)))
        
        .addModifierTrack(EnvironmentAttributes.FIREFLY_BUSH_SOUNDS, BooleanModifier.OR, track -> 
          track.addKeyframe(12600, Boolean.valueOf(true))
          .addKeyframe(23401, Boolean.valueOf(false)))
        
        .addModifierTrack(EnvironmentAttributes.FOG_COLOR, ColorModifier.MULTIPLY_RGB, track -> 
          track.addKeyframe(133, Integer.valueOf(-1))
          .addKeyframe(11867, Integer.valueOf(-1))
          .addKeyframe(13670, Integer.valueOf(NIGHT_FOG_COLOR_MULTIPLIER_START))
          .addKeyframe(22330, Integer.valueOf(NIGHT_FOG_COLOR_MULTIPLIER_END)))
        
        .addModifierTrack(EnvironmentAttributes.SKY_COLOR, ColorModifier.MULTIPLY_RGB, track -> 
          track.addKeyframe(133, Integer.valueOf(-1))
          .addKeyframe(11867, Integer.valueOf(-1))
          .addKeyframe(13670, Integer.valueOf(-16777216))
          .addKeyframe(22330, Integer.valueOf(-16777216)))
        
        .addModifierTrack(EnvironmentAttributes.SKY_LIGHT_COLOR, ColorModifier.MULTIPLY_RGB, track -> 
          track.addKeyframe(730, Integer.valueOf(-1))
          .addKeyframe(11270, Integer.valueOf(-1))
          .addKeyframe(13140, Integer.valueOf(NIGHT_SKY_LIGHT_COLOR))
          .addKeyframe(22860, Integer.valueOf(NIGHT_SKY_LIGHT_COLOR)))
        
        .addModifierTrack(EnvironmentAttributes.SKY_LIGHT_FACTOR, FloatModifier.MULTIPLY, track -> 
          track.addKeyframe(730, Float.valueOf(1.0F))
          .addKeyframe(11270, Float.valueOf(1.0F))
          .addKeyframe(13140, Float.valueOf(0.24F))
          .addKeyframe(22860, Float.valueOf(0.24F)))
        
        .addModifierTrack(EnvironmentAttributes.SKY_LIGHT_LEVEL, FloatModifier.MULTIPLY, track -> 
          track.addKeyframe(133, Float.valueOf(1.0F))
          .addKeyframe(11867, Float.valueOf(1.0F))
          .addKeyframe(13670, Float.valueOf(0.26666668F))
          .addKeyframe(22330, Float.valueOf(0.26666668F)))
        
        .<Integer>addTrack(EnvironmentAttributes.SUNRISE_SUNSET_COLOR, track -> 
          track.addKeyframe(71, Integer.valueOf(1609540403))
          .addKeyframe(310, Integer.valueOf(703969843))
          .addKeyframe(565, Integer.valueOf(117167155))
          .addKeyframe(730, Integer.valueOf(16770355))
          .addKeyframe(11270, Integer.valueOf(16770355))
          .addKeyframe(11397, Integer.valueOf(83679283))
          .addKeyframe(11522, Integer.valueOf(268028723))
          .addKeyframe(11690, Integer.valueOf(703969843))
          .addKeyframe(11929, Integer.valueOf(1609540403))
          .addKeyframe(12243, Integer.valueOf(-1310226637))
          .addKeyframe(12358, Integer.valueOf(-857440717))
          .addKeyframe(12512, Integer.valueOf(-371166669))
          .addKeyframe(12613, Integer.valueOf(-153261261))
          .addKeyframe(12732, Integer.valueOf(-19242189))
          .addKeyframe(12841, Integer.valueOf(-19440589))
          .addKeyframe(13035, Integer.valueOf(-321760973))
          .addKeyframe(13252, Integer.valueOf(-1043577037))
          .addKeyframe(13775, Integer.valueOf(918435635))
          .addKeyframe(13888, Integer.valueOf(532362547))
          .addKeyframe(14039, Integer.valueOf(163001139))
          .addKeyframe(14192, Integer.valueOf(11744051))
          .addKeyframe(21807, Integer.valueOf(11678515))
          .addKeyframe(21961, Integer.valueOf(163001139))
          .addKeyframe(22112, Integer.valueOf(532362547))
          .addKeyframe(22225, Integer.valueOf(918435635))
          .addKeyframe(22748, Integer.valueOf(-1043577037))
          .addKeyframe(22965, Integer.valueOf(-321760973))
          .addKeyframe(23159, Integer.valueOf(-19440589))
          .addKeyframe(23272, Integer.valueOf(-19242189))
          .addKeyframe(23488, Integer.valueOf(-371166669))
          .addKeyframe(23642, Integer.valueOf(-857440717))
          .addKeyframe(23757, Integer.valueOf(-1310226637)))
        
        .addModifierTrack(EnvironmentAttributes.STAR_BRIGHTNESS, FloatModifier.MAXIMUM, track -> 
          track.addKeyframe(92, Float.valueOf(0.037F))
          .addKeyframe(627, Float.valueOf(0.0F))
          .addKeyframe(11373, Float.valueOf(0.0F))
          .addKeyframe(11732, Float.valueOf(0.016F))
          .addKeyframe(11959, Float.valueOf(0.044F))
          .addKeyframe(12399, Float.valueOf(0.143F))
          .addKeyframe(12729, Float.valueOf(0.258F))
          .addKeyframe(13228, Float.valueOf(0.5F))
          .addKeyframe(22772, Float.valueOf(0.5F))
          .addKeyframe(23032, Float.valueOf(0.364F))
          .addKeyframe(23356, Float.valueOf(0.225F))
          .addKeyframe(23758, Float.valueOf(0.101F)))
        
        .addModifierTrack(EnvironmentAttributes.CLOUD_COLOR, ColorModifier.MULTIPLY_ARGB, track -> 
          track.addKeyframe(133, Integer.valueOf(-1))
          .addKeyframe(11867, Integer.valueOf(-1))
          .addKeyframe(13670, Integer.valueOf(NIGHT_CLOUD_COLOR_MULTIPLIER))
          .addKeyframe(22330, Integer.valueOf(NIGHT_CLOUD_COLOR_MULTIPLIER)))
        
        .<TriState>addTrack(EnvironmentAttributes.EYEBLOSSOM_OPEN, track -> 
          track.addKeyframe(12600, TriState.TRUE)
          .addKeyframe(23401, TriState.FALSE))
        
        .addModifierTrack(EnvironmentAttributes.CREAKING_ACTIVE, BooleanModifier.OR, track -> 
          track.addKeyframe(12600, Boolean.valueOf(true))
          .addKeyframe(23401, Boolean.valueOf(false)))
        
        .addModifierTrack(EnvironmentAttributes.TURTLE_EGG_HATCH_CHANCE, FloatModifier.MAXIMUM, track -> 
          track.setEasing(EasingType.CONSTANT)
          .addKeyframe(21062, Float.valueOf(1.0F))
          .addKeyframe(21905, Float.valueOf(0.002F)))
        
        .addModifierTrack(EnvironmentAttributes.CAT_WAKING_UP_GIFT_CHANCE, FloatModifier.MAXIMUM, track -> 
          track.setEasing(EasingType.CONSTANT)
          .addKeyframe(362, Float.valueOf(0.0F))
          .addKeyframe(23667, Float.valueOf(0.7F)))
        
        .addModifierTrack(EnvironmentAttributes.BEES_STAY_IN_HIVE, BooleanModifier.OR, track -> 
          track.addKeyframe(12542, Boolean.valueOf(true))
          .addKeyframe(23460, Boolean.valueOf(false)))
        
        .addModifierTrack(EnvironmentAttributes.MONSTERS_BURN, BooleanModifier.OR, track -> 
          track.addKeyframe(12542, Boolean.valueOf(false))
          .addKeyframe(23460, Boolean.valueOf(true)))
        
        .build());
    Timeline.Builder moonPhases = Timeline.builder(overworldClock)
      .setPeriodTicks(24000 * MoonPhase.COUNT)
      .<MoonPhase>addTrack(EnvironmentAttributes.MOON_PHASE, track -> {
          for (MoonPhase phase : MoonPhase.values())
            track.addKeyframe(phase.startTick(), phase); 
        }).addModifierTrack(EnvironmentAttributes.SURFACE_SLIME_SPAWN_CHANCE, FloatModifier.MAXIMUM, track -> {
          track.setEasing(EasingType.CONSTANT);
          for (MoonPhase phase : MoonPhase.values())
            track.addKeyframe(phase.startTick(), Float.valueOf(DimensionType.MOON_BRIGHTNESS_PER_PHASE[phase.index()] * 0.5F)); 
        });
    context.register(MOON, moonPhases.build());
    int workStartTime = 2000;
    int totalWorkTime = 7000;
    context.register(VILLAGER_SCHEDULE, Timeline.builder(overworldClock)
        .setPeriodTicks(24000)
        .<Activity>addTrack(EnvironmentAttributes.VILLAGER_ACTIVITY, track -> 
          track.addKeyframe(10, Activity.IDLE)
          .addKeyframe(2000, Activity.WORK)
          .addKeyframe(9000, Activity.MEET)
          .addKeyframe(11000, Activity.IDLE)
          .addKeyframe(12000, Activity.REST))
        
        .<Activity>addTrack(EnvironmentAttributes.BABY_VILLAGER_ACTIVITY, track -> 
          track.addKeyframe(10, Activity.IDLE)
          .addKeyframe(3000, Activity.PLAY)
          .addKeyframe(6000, Activity.IDLE)
          .addKeyframe(10000, Activity.PLAY)
          .addKeyframe(12000, Activity.REST))
        
        .build());
    context.register(EARLY_GAME, Timeline.builder(overworldClock)
        .addModifierTrack(EnvironmentAttributes.CAN_PILLAGER_PATROL_SPAWN, BooleanModifier.AND, track -> 
          track.addKeyframe(0, Boolean.valueOf(false))
          .addKeyframe(120000, Boolean.valueOf(true)))
        
        .build());
  }
  
  private static ResourceKey<Timeline> key(String id) {
    return ResourceKey.create(Registries.TIMELINE, Identifier.withDefaultNamespace(id));
  }
}
