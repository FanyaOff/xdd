package net.minecraft.world.level.storage.loot.providers.score;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootContextUser;
import net.minecraft.world.scores.ScoreHolder;

public interface ScoreboardNameProvider extends LootContextUser {
  ScoreHolder getScoreHolder(LootContext paramLootContext);
  
  MapCodec<? extends ScoreboardNameProvider> codec();
}
