package net.minecraft.world.level.storage.loot.functions;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function3;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

public class SetFireworksFunction extends LootItemConditionalFunction {
  public static final MapCodec<SetFireworksFunction> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> commonFields(i).and(i.group(
          (App)ListOperation.StandAlone.codec(FireworkExplosion.CODEC, 256).optionalFieldOf("explosions").forGetter(f -> f.explosions), (App)
          ExtraCodecs.UNSIGNED_BYTE.optionalFieldOf("flight_duration").forGetter(f -> f.flightDuration)))
      .apply((Applicative)i, SetFireworksFunction::new));
  
  public static final Fireworks DEFAULT_VALUE = new Fireworks(0, List.of());
  
  private final Optional<ListOperation.StandAlone<FireworkExplosion>> explosions;
  
  private final Optional<Integer> flightDuration;
  
  protected SetFireworksFunction(List<LootItemCondition> predicates, Optional<ListOperation.StandAlone<FireworkExplosion>> explosions, Optional<Integer> flightDuration) {
    super(predicates);
    this.explosions = explosions;
    this.flightDuration = flightDuration;
  }
  
  protected ItemStack run(ItemStack itemStack, LootContext context) {
    itemStack.update(DataComponents.FIREWORKS, DEFAULT_VALUE, this::apply);
    return itemStack;
  }
  
  private Fireworks apply(Fireworks old) {
    Objects.requireNonNull(old);
    return new Fireworks(this.flightDuration.orElseGet(old::flightDuration), 
        this.explosions.map(operation -> operation.apply(old.explosions())).orElse(old.explosions()));
  }
  
  public MapCodec<SetFireworksFunction> codec() {
    return MAP_CODEC;
  }
}
