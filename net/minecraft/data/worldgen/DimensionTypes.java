package net.minecraft.data.worldgen;

import java.util.Optional;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.biome.OverworldBiomes;
import net.minecraft.sounds.Musics;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TimelineTags;
import net.minecraft.util.ARGB;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.attribute.AmbientSounds;
import net.minecraft.world.attribute.BackgroundMusic;
import net.minecraft.world.attribute.BedRule;
import net.minecraft.world.attribute.EnvironmentAttributeMap;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.timeline.Timeline;
import net.minecraft.world.timeline.Timelines;

public class DimensionTypes {
  public static void bootstrap(BootstrapContext<DimensionType> context) {
    HolderGetter<Block> blocks = context.lookup(Registries.BLOCK);
    HolderGetter<Timeline> timelines = context.lookup(Registries.TIMELINE);
    HolderGetter<WorldClock> clocks = context.lookup(Registries.WORLD_CLOCK);
    EnvironmentAttributeMap overworldAttributes = EnvironmentAttributeMap.builder()
      .<Integer>set(EnvironmentAttributes.FOG_COLOR, Integer.valueOf(-4138753))
      .<Integer>set(EnvironmentAttributes.SKY_COLOR, Integer.valueOf(OverworldBiomes.calculateSkyColor(0.8F)))
      .<Integer>set(EnvironmentAttributes.AMBIENT_LIGHT_COLOR, Integer.valueOf(-16119286))
      .<Integer>set(EnvironmentAttributes.CLOUD_COLOR, Integer.valueOf(ARGB.white(0.8F)))
      .<Float>set(EnvironmentAttributes.CLOUD_HEIGHT, Float.valueOf(192.33F))
      .<BackgroundMusic>set(EnvironmentAttributes.BACKGROUND_MUSIC, BackgroundMusic.OVERWORLD)
      .<BedRule>set(EnvironmentAttributes.BED_RULE, BedRule.CAN_SLEEP_WHEN_DARK)
      .<Boolean>set(EnvironmentAttributes.RESPAWN_ANCHOR_WORKS, Boolean.valueOf(false))
      .<Boolean>set(EnvironmentAttributes.NETHER_PORTAL_SPAWNS_PIGLINS, Boolean.valueOf(true))
      .<AmbientSounds>set(EnvironmentAttributes.AMBIENT_SOUNDS, AmbientSounds.LEGACY_CAVE_SETTINGS)
      .build();
    context.register(BuiltinDimensionTypes.OVERWORLD, new DimensionType(false, true, false, false, 1.0D, -64, 384, 384, 







          
          blocks.getOrThrow(BlockTags.INFINIBURN_OVERWORLD), 0.0F, new DimensionType.MonsterSettings(

            
            UniformInt.of(0, 7), 0), DimensionType.Skybox.OVERWORLD, CardinalLighting.Type.DEFAULT, overworldAttributes, 




          
          timelines.getOrThrow(TimelineTags.IN_OVERWORLD), 
          Optional.of(clocks.getOrThrow(WorldClocks.OVERWORLD))));
    context.register(BuiltinDimensionTypes.NETHER, new DimensionType(true, false, true, false, 8.0D, 0, 256, 128, 







          
          blocks.getOrThrow(BlockTags.INFINIBURN_NETHER), 0.1F, new DimensionType.MonsterSettings(

            
            ConstantInt.of(7), 15), DimensionType.Skybox.NONE, CardinalLighting.Type.NETHER, 



          
          EnvironmentAttributeMap.builder()
          .<Float>set(EnvironmentAttributes.FOG_START_DISTANCE, Float.valueOf(10.0F))
          .<Float>set(EnvironmentAttributes.FOG_END_DISTANCE, Float.valueOf(96.0F))
          .<Integer>set(EnvironmentAttributes.SKY_LIGHT_COLOR, Integer.valueOf(Timelines.NIGHT_SKY_LIGHT_COLOR))
          .<Float>set(EnvironmentAttributes.SKY_LIGHT_LEVEL, Float.valueOf(4.0F))
          .<Float>set(EnvironmentAttributes.SKY_LIGHT_FACTOR, Float.valueOf(0.0F))
          .<Integer>set(EnvironmentAttributes.AMBIENT_LIGHT_COLOR, Integer.valueOf(-13621215))
          .<ParticleOptions>set(EnvironmentAttributes.DEFAULT_DRIPSTONE_PARTICLE, ParticleTypes.DRIPPING_DRIPSTONE_LAVA)
          .<BedRule>set(EnvironmentAttributes.BED_RULE, BedRule.EXPLODES)
          .<Boolean>set(EnvironmentAttributes.RESPAWN_ANCHOR_WORKS, Boolean.valueOf(true))
          .<Boolean>set(EnvironmentAttributes.WATER_EVAPORATES, Boolean.valueOf(true))
          .<Boolean>set(EnvironmentAttributes.FAST_LAVA, Boolean.valueOf(true))
          .<Boolean>set(EnvironmentAttributes.PIGLINS_ZOMBIFY, Boolean.valueOf(false))
          .<Boolean>set(EnvironmentAttributes.CAN_START_RAID, Boolean.valueOf(false))
          .<Boolean>set(EnvironmentAttributes.SNOW_GOLEM_MELTS, Boolean.valueOf(true))
          .build(), 
          timelines.getOrThrow(TimelineTags.IN_NETHER), 
          Optional.empty()));
    context.register(BuiltinDimensionTypes.END, new DimensionType(true, true, false, true, 1.0D, 0, 256, 256, 







          
          blocks.getOrThrow(BlockTags.INFINIBURN_END), 0.25F, new DimensionType.MonsterSettings(

            
            ConstantInt.of(15), 0), DimensionType.Skybox.END, CardinalLighting.Type.DEFAULT, 



          
          EnvironmentAttributeMap.builder()
          .<Integer>set(EnvironmentAttributes.FOG_COLOR, Integer.valueOf(-15199464))
          .<Integer>set(EnvironmentAttributes.SKY_LIGHT_COLOR, Integer.valueOf(-5480243))
          .<Integer>set(EnvironmentAttributes.SKY_COLOR, Integer.valueOf(-16777216))
          .<Float>set(EnvironmentAttributes.SKY_LIGHT_FACTOR, Float.valueOf(0.0F))
          .<Integer>set(EnvironmentAttributes.AMBIENT_LIGHT_COLOR, Integer.valueOf(-12630209))
          .<BackgroundMusic>set(EnvironmentAttributes.BACKGROUND_MUSIC, new BackgroundMusic(Musics.END))
          .<AmbientSounds>set(EnvironmentAttributes.AMBIENT_SOUNDS, AmbientSounds.LEGACY_CAVE_SETTINGS)
          .<BedRule>set(EnvironmentAttributes.BED_RULE, BedRule.EXPLODES)
          .<Boolean>set(EnvironmentAttributes.RESPAWN_ANCHOR_WORKS, Boolean.valueOf(false))
          .build(), 
          timelines.getOrThrow(TimelineTags.IN_END), 
          Optional.of(clocks.getOrThrow(WorldClocks.THE_END))));
    context.register(BuiltinDimensionTypes.OVERWORLD_CAVES, new DimensionType(false, true, true, false, 1.0D, -64, 384, 384, 







          
          blocks.getOrThrow(BlockTags.INFINIBURN_OVERWORLD), 0.0F, new DimensionType.MonsterSettings(

            
            UniformInt.of(0, 7), 0), DimensionType.Skybox.OVERWORLD, CardinalLighting.Type.DEFAULT, overworldAttributes, 




          
          timelines.getOrThrow(TimelineTags.IN_OVERWORLD), 
          Optional.of(clocks.getOrThrow(WorldClocks.OVERWORLD))));
  }
}
