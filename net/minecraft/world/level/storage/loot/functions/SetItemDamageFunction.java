package net.minecraft.world.level.storage.loot.functions;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function3;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.Validatable;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;
import net.minecraft.world.level.storage.loot.providers.number.NumberProviders;
import org.slf4j.Logger;

public class SetItemDamageFunction extends LootItemConditionalFunction {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  public static final MapCodec<SetItemDamageFunction> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> commonFields(i).and(i.group((App)
          NumberProviders.CODEC.fieldOf("damage").forGetter(f -> f.damage), (App)
          Codec.BOOL.optionalFieldOf("add", Boolean.valueOf(false)).forGetter(f -> f.add)))
      .apply((Applicative)i, SetItemDamageFunction::new));
  
  private final NumberProvider damage;
  
  private final boolean add;
  
  private SetItemDamageFunction(List<LootItemCondition> predicates, NumberProvider damage, boolean add) {
    super(predicates);
    this.damage = damage;
    this.add = add;
  }
  
  public MapCodec<SetItemDamageFunction> codec() {
    return MAP_CODEC;
  }
  
  public void validate(ValidationContext context) {
    super.validate(context);
    Validatable.validate(context, "damage", this.damage);
  }
  
  public ItemStack run(ItemStack itemStack, LootContext context) {
    if (itemStack.isDamageableItem()) {
      int maxDamage = itemStack.getMaxDamage();
      float base = this.add ? (1.0F - (float)itemStack.getDamageValue() / (float)maxDamage) : 0.0F;
      float pct = 1.0F - Mth.clamp(this.damage.getFloat(context) + base, 0.0F, 1.0F);
      itemStack.setDamageValue(Mth.floor(pct * (float)maxDamage));
    } else {
      LOGGER.warn("Couldn't set damage of loot item {}", itemStack);
    } 
    return itemStack;
  }
  
  public static LootItemConditionalFunction.Builder<?> setDamage(NumberProvider value) {
    return simpleBuilder(conditions -> new SetItemDamageFunction(conditions, value, false));
  }
  
  public static LootItemConditionalFunction.Builder<?> setDamage(NumberProvider value, boolean add) {
    return simpleBuilder(conditions -> new SetItemDamageFunction(conditions, value, add));
  }
}
