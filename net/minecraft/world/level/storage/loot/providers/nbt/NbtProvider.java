package net.minecraft.world.level.storage.loot.providers.nbt;

import com.mojang.serialization.MapCodec;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootContextUser;

public interface NbtProvider extends LootContextUser {
  Tag get(LootContext paramLootContext);
  
  MapCodec<? extends NbtProvider> codec();
}
