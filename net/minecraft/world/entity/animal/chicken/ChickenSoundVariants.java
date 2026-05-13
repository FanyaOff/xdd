package net.minecraft.world.entity.animal.chicken;

import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;

public class ChickenSoundVariants {
  public enum SoundSet {
    CLASSIC("classic", "chicken"),
    PICKY("picky", "chicken_picky");
    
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
  
  public static final ResourceKey<ChickenSoundVariant> CLASSIC = createKey(SoundSet.CLASSIC);
  
  public static final ResourceKey<ChickenSoundVariant> PICKY = createKey(SoundSet.PICKY);
  
  private static ResourceKey<ChickenSoundVariant> createKey(SoundSet chickenSoundVariant) {
    return ResourceKey.create(Registries.CHICKEN_SOUND_VARIANT, Identifier.withDefaultNamespace(chickenSoundVariant.getIdentifier()));
  }
  
  public static void bootstrap(BootstrapContext<ChickenSoundVariant> context) {
    register(context, CLASSIC, SoundSet.CLASSIC);
    register(context, PICKY, SoundSet.PICKY);
  }
  
  private static void register(BootstrapContext<ChickenSoundVariant> context, ResourceKey<ChickenSoundVariant> key, SoundSet ChickenSoundVariant) {
    context.register(key, SoundEvents.CHICKEN_SOUNDS.get(ChickenSoundVariant));
  }
  
  public static Holder<ChickenSoundVariant> pickRandomSoundVariant(RegistryAccess registryAccess, RandomSource random) {
    return registryAccess.<ChickenSoundVariant>lookupOrThrow(Registries.CHICKEN_SOUND_VARIANT).getRandom(random).orElseThrow();
  }
}
