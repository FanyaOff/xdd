package net.minecraft.data.tags;

import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;

public class DamageTypeTagsProvider extends TagsProvider<DamageType> {
  public DamageTypeTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
    super(output, Registries.DAMAGE_TYPE, lookupProvider);
  }
  
  protected void addTags(HolderLookup.Provider registries) {
    tag(DamageTypeTags.DAMAGES_HELMET).add(new ResourceKey[] { DamageTypes.FALLING_ANVIL, DamageTypes.FALLING_BLOCK, DamageTypes.FALLING_STALACTITE });
    tag(DamageTypeTags.BYPASSES_ARMOR).add(new ResourceKey[] { 
          DamageTypes.ON_FIRE, DamageTypes.IN_WALL, DamageTypes.CRAMMING, DamageTypes.DROWN, DamageTypes.FLY_INTO_WALL, DamageTypes.GENERIC, DamageTypes.WITHER, DamageTypes.DRAGON_BREATH, DamageTypes.STARVE, DamageTypes.FALL, 
          DamageTypes.ENDER_PEARL, DamageTypes.FREEZE, DamageTypes.STALAGMITE, DamageTypes.MAGIC, DamageTypes.INDIRECT_MAGIC, DamageTypes.FELL_OUT_OF_WORLD, DamageTypes.GENERIC_KILL, DamageTypes.SONIC_BOOM, DamageTypes.OUTSIDE_BORDER });
    tag(DamageTypeTags.BYPASSES_SHIELD).addTag(DamageTypeTags.BYPASSES_ARMOR).add(new ResourceKey[] { DamageTypes.CACTUS, DamageTypes.CAMPFIRE, DamageTypes.DRY_OUT, DamageTypes.FALLING_ANVIL, DamageTypes.FALLING_STALACTITE, DamageTypes.HOT_FLOOR, DamageTypes.IN_FIRE, DamageTypes.LAVA, DamageTypes.LIGHTNING_BOLT, DamageTypes.SWEET_BERRY_BUSH });
    tag(DamageTypeTags.BYPASSES_INVULNERABILITY).add(new ResourceKey[] { DamageTypes.FELL_OUT_OF_WORLD, DamageTypes.GENERIC_KILL });
    tag(DamageTypeTags.BYPASSES_EFFECTS).add(DamageTypes.STARVE);
    tag(DamageTypeTags.BYPASSES_RESISTANCE).add(new ResourceKey[] { DamageTypes.FELL_OUT_OF_WORLD, DamageTypes.GENERIC_KILL });
    tag(DamageTypeTags.BYPASSES_ENCHANTMENTS).add(DamageTypes.SONIC_BOOM);
    tag(DamageTypeTags.IS_FIRE).add(new ResourceKey[] { DamageTypes.IN_FIRE, DamageTypes.CAMPFIRE, DamageTypes.ON_FIRE, DamageTypes.LAVA, DamageTypes.HOT_FLOOR, DamageTypes.UNATTRIBUTED_FIREBALL, DamageTypes.FIREBALL });
    tag(DamageTypeTags.IS_PROJECTILE).add(new ResourceKey[] { DamageTypes.ARROW, DamageTypes.TRIDENT, DamageTypes.MOB_PROJECTILE, DamageTypes.UNATTRIBUTED_FIREBALL, DamageTypes.FIREBALL, DamageTypes.WITHER_SKULL, DamageTypes.THROWN, DamageTypes.WIND_CHARGE });
    tag(DamageTypeTags.WITCH_RESISTANT_TO).add(new ResourceKey[] { DamageTypes.MAGIC, DamageTypes.INDIRECT_MAGIC, DamageTypes.SONIC_BOOM, DamageTypes.THORNS });
    tag(DamageTypeTags.IS_EXPLOSION).add(new ResourceKey[] { DamageTypes.FIREWORKS, DamageTypes.EXPLOSION, DamageTypes.PLAYER_EXPLOSION, DamageTypes.BAD_RESPAWN_POINT });
    tag(DamageTypeTags.IS_FALL).add(new ResourceKey[] { DamageTypes.FALL, DamageTypes.ENDER_PEARL, DamageTypes.STALAGMITE });
    tag(DamageTypeTags.IS_DROWNING).add(DamageTypes.DROWN);
    tag(DamageTypeTags.IS_FREEZING).add(DamageTypes.FREEZE);
    tag(DamageTypeTags.IS_LIGHTNING).add(DamageTypes.LIGHTNING_BOLT);
    tag(DamageTypeTags.NO_ANGER).add(DamageTypes.MOB_ATTACK_NO_AGGRO);
    tag(DamageTypeTags.NO_IMPACT).add(DamageTypes.DROWN);
    tag(DamageTypeTags.ALWAYS_MOST_SIGNIFICANT_FALL).add(DamageTypes.FELL_OUT_OF_WORLD);
    tag(DamageTypeTags.WITHER_IMMUNE_TO).add(DamageTypes.DROWN);
    tag(DamageTypeTags.SULFUR_CUBE_WITH_BLOCK_IMMUNE_TO).add(new ResourceKey[] { 
          DamageTypes.ARROW, DamageTypes.CACTUS, DamageTypes.DRY_OUT, DamageTypes.FALL, DamageTypes.FALLING_ANVIL, DamageTypes.FALLING_BLOCK, DamageTypes.FALLING_STALACTITE, DamageTypes.FREEZE, DamageTypes.MACE_SMASH, DamageTypes.MOB_ATTACK, 
          DamageTypes.MOB_ATTACK_NO_AGGRO, DamageTypes.MOB_PROJECTILE, DamageTypes.PLAYER_ATTACK, DamageTypes.SPEAR, DamageTypes.SPIT, DamageTypes.STALAGMITE, DamageTypes.STING, DamageTypes.SWEET_BERRY_BUSH, DamageTypes.THROWN, DamageTypes.TRIDENT, 
          DamageTypes.WIND_CHARGE }).addTag(DamageTypeTags.IS_EXPLOSION);
    tag(DamageTypeTags.IGNITES_ARMOR_STANDS).add(new ResourceKey[] { DamageTypes.IN_FIRE, DamageTypes.CAMPFIRE });
    tag(DamageTypeTags.BURNS_ARMOR_STANDS).add(DamageTypes.ON_FIRE);
    tag(DamageTypeTags.AVOIDS_GUARDIAN_THORNS).add(new ResourceKey[] { DamageTypes.MAGIC, DamageTypes.THORNS }).addTag(DamageTypeTags.IS_EXPLOSION);
    tag(DamageTypeTags.ALWAYS_TRIGGERS_SILVERFISH).add(DamageTypes.MAGIC);
    tag(DamageTypeTags.ALWAYS_HURTS_ENDER_DRAGONS).addTag(DamageTypeTags.IS_EXPLOSION);
    tag(DamageTypeTags.NO_KNOCKBACK).add(new ResourceKey[] { 
          DamageTypes.EXPLOSION, DamageTypes.PLAYER_EXPLOSION, DamageTypes.BAD_RESPAWN_POINT, DamageTypes.IN_FIRE, DamageTypes.LIGHTNING_BOLT, DamageTypes.ON_FIRE, DamageTypes.LAVA, DamageTypes.HOT_FLOOR, DamageTypes.IN_WALL, DamageTypes.CRAMMING, 
          DamageTypes.DROWN, DamageTypes.STARVE, DamageTypes.CACTUS, DamageTypes.FALL, DamageTypes.ENDER_PEARL, DamageTypes.FLY_INTO_WALL, DamageTypes.FELL_OUT_OF_WORLD, DamageTypes.GENERIC, DamageTypes.MAGIC, DamageTypes.WITHER, 
          DamageTypes.DRAGON_BREATH, DamageTypes.DRY_OUT, DamageTypes.SWEET_BERRY_BUSH, DamageTypes.FREEZE, DamageTypes.STALAGMITE, DamageTypes.OUTSIDE_BORDER, DamageTypes.GENERIC_KILL, DamageTypes.CAMPFIRE, DamageTypes.SPEAR });
    tag(DamageTypeTags.ALWAYS_KILLS_ARMOR_STANDS).add(new ResourceKey[] { DamageTypes.ARROW, DamageTypes.TRIDENT, DamageTypes.FIREBALL, DamageTypes.WITHER_SKULL, DamageTypes.WIND_CHARGE });
    tag(DamageTypeTags.CAN_BREAK_ARMOR_STAND).add(DamageTypes.PLAYER_EXPLOSION)
      
      .addTag(DamageTypeTags.IS_PLAYER_ATTACK);
    tag(DamageTypeTags.BYPASSES_WOLF_ARMOR).addTag(DamageTypeTags.BYPASSES_INVULNERABILITY).add(new ResourceKey[] { 
          DamageTypes.CRAMMING, DamageTypes.DROWN, DamageTypes.DRY_OUT, DamageTypes.FREEZE, DamageTypes.IN_WALL, DamageTypes.INDIRECT_MAGIC, DamageTypes.MAGIC, DamageTypes.OUTSIDE_BORDER, DamageTypes.STARVE, DamageTypes.THORNS, 
          DamageTypes.WITHER });
    tag(DamageTypeTags.IS_PLAYER_ATTACK).add(new ResourceKey[] { DamageTypes.PLAYER_ATTACK, DamageTypes.SPEAR, DamageTypes.MACE_SMASH });
    tag(DamageTypeTags.BURN_FROM_STEPPING).add(new ResourceKey[] { DamageTypes.CAMPFIRE, DamageTypes.HOT_FLOOR });
    tag(DamageTypeTags.PANIC_ENVIRONMENTAL_CAUSES).add(new ResourceKey[] { DamageTypes.CACTUS, DamageTypes.FREEZE, DamageTypes.HOT_FLOOR, DamageTypes.IN_FIRE, DamageTypes.LAVA, DamageTypes.LIGHTNING_BOLT, DamageTypes.ON_FIRE });
    tag(DamageTypeTags.PANIC_CAUSES).addTag(DamageTypeTags.PANIC_ENVIRONMENTAL_CAUSES).add(new ResourceKey[] { 
          DamageTypes.ARROW, DamageTypes.DRAGON_BREATH, DamageTypes.EXPLOSION, DamageTypes.FIREBALL, DamageTypes.FIREWORKS, DamageTypes.INDIRECT_MAGIC, DamageTypes.MAGIC, DamageTypes.MOB_ATTACK, DamageTypes.MOB_PROJECTILE, DamageTypes.PLAYER_EXPLOSION, 
          DamageTypes.SONIC_BOOM, DamageTypes.STING, DamageTypes.THROWN, DamageTypes.TRIDENT, DamageTypes.UNATTRIBUTED_FIREBALL, DamageTypes.WIND_CHARGE, DamageTypes.WITHER, DamageTypes.WITHER_SKULL }).addTag(DamageTypeTags.IS_PLAYER_ATTACK);
    tag(DamageTypeTags.IS_MACE_SMASH).add(DamageTypes.MACE_SMASH);
  }
}
