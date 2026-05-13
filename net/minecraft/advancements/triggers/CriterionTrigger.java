package net.minecraft.advancements.triggers;

import com.mojang.serialization.Codec;

public interface CriterionTrigger<T extends net.minecraft.advancements.CriterionTriggerInstance> {
  Codec<T> codec();
  
  default Criterion<T> createCriterion(T instance) {
    return new Criterion<>(this, instance);
  }
}
