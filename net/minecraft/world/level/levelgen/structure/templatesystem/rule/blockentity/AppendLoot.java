package net.minecraft.world.level.levelgen.structure.templatesystem.rule.blockentity;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.Function;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.storage.loot.LootTable;

public class AppendLoot implements RuleBlockEntityModifier {
  public static final MapCodec<AppendLoot> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        LootTable.KEY_CODEC.fieldOf("loot_table").forGetter(c -> c.lootTable))
      .apply((Applicative)i, AppendLoot::new));
  
  private final ResourceKey<LootTable> lootTable;
  
  public AppendLoot(ResourceKey<LootTable> lootTable) {
    this.lootTable = lootTable;
  }
  
  public CompoundTag apply(RandomSource random, CompoundTag existingTag) {
    CompoundTag result = (existingTag == null) ? new CompoundTag() : existingTag.copy();
    result.store("LootTable", LootTable.KEY_CODEC, this.lootTable);
    result.putLong("LootTableSeed", random.nextLong());
    return result;
  }
  
  public RuleBlockEntityModifierType<?> getType() {
    return RuleBlockEntityModifierType.APPEND_LOOT;
  }
}
