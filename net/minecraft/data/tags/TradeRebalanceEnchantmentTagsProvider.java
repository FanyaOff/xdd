package net.minecraft.data.tags;

import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

public class TradeRebalanceEnchantmentTagsProvider extends TagsProvider<Enchantment> {
  public TradeRebalanceEnchantmentTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
    super(output, Registries.ENCHANTMENT, lookupProvider);
  }
  
  protected void addTags(HolderLookup.Provider registries) {
    tag(EnchantmentTags.TRADES_DESERT_COMMON).add(new ResourceKey[] { Enchantments.FIRE_PROTECTION, Enchantments.THORNS, Enchantments.INFINITY });
    tag(EnchantmentTags.TRADES_JUNGLE_COMMON).add(new ResourceKey[] { Enchantments.FEATHER_FALLING, Enchantments.PROJECTILE_PROTECTION, Enchantments.POWER });
    tag(EnchantmentTags.TRADES_PLAINS_COMMON).add(new ResourceKey[] { Enchantments.PUNCH, Enchantments.SMITE, Enchantments.BANE_OF_ARTHROPODS });
    tag(EnchantmentTags.TRADES_SAVANNA_COMMON).add(new ResourceKey[] { Enchantments.KNOCKBACK, Enchantments.BINDING_CURSE, Enchantments.SWEEPING_EDGE });
    tag(EnchantmentTags.TRADES_SNOW_COMMON).add(new ResourceKey[] { Enchantments.AQUA_AFFINITY, Enchantments.LOOTING, Enchantments.FROST_WALKER });
    tag(EnchantmentTags.TRADES_SWAMP_COMMON).add(new ResourceKey[] { Enchantments.DEPTH_STRIDER, Enchantments.RESPIRATION, Enchantments.VANISHING_CURSE });
    tag(EnchantmentTags.TRADES_TAIGA_COMMON).add(new ResourceKey[] { Enchantments.BLAST_PROTECTION, Enchantments.FIRE_ASPECT, Enchantments.FLAME });
  }
}
