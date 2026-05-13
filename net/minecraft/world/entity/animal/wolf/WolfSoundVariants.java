package net.minecraft.world.entity.animal.wolf;

import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;

public class WolfSoundVariants {
  public enum SoundSet {
    CLASSIC("classic", "wolf"),
    PUGLIN("puglin", "wolf_puglin"),
    SAD("sad", "wolf_sad"),
    ANGRY("angry", "wolf_angry"),
    GRUMPY("grumpy", "wolf_grumpy"),
    BIG("big", "wolf_big"),
    CUTE("cute", "wolf_cute");
    
    private final String identifier;
    
    private final String soundEventIdentifier;
    
    SoundSet(String identifier, String soundEventIdentifier) {
      this.identifier = identifier;
      this.soundEventIdentifier = soundEventIdentifier;
    }
    
    public String getIdentifier() {
      return this.identifier;
    }
    
    public String getSoundEventIdentifier() {
      return this.soundEventIdentifier;
    }
  }
  
  public static final ResourceKey<WolfSoundVariant> CLASSIC = createKey(SoundSet.CLASSIC);
  
  public static final ResourceKey<WolfSoundVariant> PUGLIN = createKey(SoundSet.PUGLIN);
  
  public static final ResourceKey<WolfSoundVariant> SAD = createKey(SoundSet.SAD);
  
  public static final ResourceKey<WolfSoundVariant> ANGRY = createKey(SoundSet.ANGRY);
  
  public static final ResourceKey<WolfSoundVariant> GRUMPY = createKey(SoundSet.GRUMPY);
  
  public static final ResourceKey<WolfSoundVariant> BIG = createKey(SoundSet.BIG);
  
  public static final ResourceKey<WolfSoundVariant> CUTE = createKey(SoundSet.CUTE);
  
  private static ResourceKey<WolfSoundVariant> createKey(SoundSet wolfSoundVariant) {
    return ResourceKey.create(Registries.WOLF_SOUND_VARIANT, Identifier.withDefaultNamespace(wolfSoundVariant.getIdentifier()));
  }
  
  public static void bootstrap(BootstrapContext<WolfSoundVariant> context) {
    register(context, CLASSIC, SoundSet.CLASSIC);
    register(context, PUGLIN, SoundSet.PUGLIN);
    register(context, SAD, SoundSet.SAD);
    register(context, ANGRY, SoundSet.ANGRY);
    register(context, GRUMPY, SoundSet.GRUMPY);
    register(context, BIG, SoundSet.BIG);
    register(context, CUTE, SoundSet.CUTE);
  }
  
  private static void register(BootstrapContext<WolfSoundVariant> context, ResourceKey<WolfSoundVariant> key, SoundSet wolfSoundVariant) {
    context.register(key, SoundEvents.WOLF_SOUNDS.get(wolfSoundVariant));
  }
  
  public static Holder<WolfSoundVariant> pickRandomSoundVariant(RegistryAccess registryAccess, RandomSource random) {
    return registryAccess.<WolfSoundVariant>lookupOrThrow(Registries.WOLF_SOUND_VARIANT).getRandom(random).orElseThrow();
  }
}
