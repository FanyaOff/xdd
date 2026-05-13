package net.minecraft.world.level.storage.loot;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.BiFunction;
import java.util.function.Function;
import net.minecraft.util.Mth;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;
import net.minecraft.world.level.storage.loot.providers.number.NumberProviders;

public class IntRange implements LootContextUser {
  private static final Codec<IntRange> RECORD_CODEC = RecordCodecBuilder.create(i -> i.group((App)
        NumberProviders.CODEC.optionalFieldOf("min").forGetter(r -> Optional.ofNullable(r.min)), (App)
        NumberProviders.CODEC.optionalFieldOf("max").forGetter(r -> Optional.ofNullable(r.max)))
      .apply((Applicative)i, IntRange::new));
  
  public static final Codec<IntRange> CODEC = Codec.either((Codec)Codec.INT, RECORD_CODEC).xmap(e -> 
      e.map(IntRange::exact, Function.identity()), range -> {
        OptionalInt exact = range.unpackExact();
        if (exact.isPresent())
          return Either.left(Integer.valueOf(exact.getAsInt())); 
        return Either.right(range);
      });
  
  private final NumberProvider min;
  
  private final NumberProvider max;
  
  private final IntLimiter limiter;
  
  private final IntChecker predicate;
  
  public void validate(ValidationContext context) {
    LootContextUser.super.validate(context);
    if (this.min != null)
      Validatable.validate(context, "min", this.min); 
    if (this.max != null)
      Validatable.validate(context, "max", this.max); 
  }
  
  private IntRange(Optional<NumberProvider> min, Optional<NumberProvider> max) {
    this(min.orElse(null), max.orElse(null));
  }
  
  private IntRange(NumberProvider min, NumberProvider max) {
    this.min = min;
    this.max = max;
    if (min == null) {
      if (max == null) {
        this.limiter = ((context, value) -> value);
        this.predicate = ((context, value) -> true);
      } else {
        this.limiter = ((context, value) -> Math.min(max.getInt(context), value));
        this.predicate = ((context, value) -> (value <= max.getInt(context)));
      } 
    } else if (max == null) {
      this.limiter = ((context, value) -> Math.max(min.getInt(context), value));
      this.predicate = ((context, value) -> (value >= min.getInt(context)));
    } else {
      this.limiter = ((context, value) -> Mth.clamp(value, min.getInt(context), max.getInt(context)));
      this.predicate = ((context, value) -> (value >= min.getInt(context) && value <= max.getInt(context)));
    } 
  }
  
  public static IntRange exact(int value) {
    ConstantValue c = ConstantValue.exactly((float)value);
    return new IntRange(Optional.of(c), Optional.of(c));
  }
  
  public static IntRange range(int min, int max) {
    return new IntRange(Optional.of(ConstantValue.exactly((float)min)), Optional.of(ConstantValue.exactly((float)max)));
  }
  
  public static IntRange lowerBound(int value) {
    return new IntRange(Optional.of(ConstantValue.exactly((float)value)), Optional.empty());
  }
  
  public static IntRange upperBound(int value) {
    return new IntRange(Optional.empty(), Optional.of(ConstantValue.exactly((float)value)));
  }
  
  public int clamp(LootContext context, int value) {
    return this.limiter.apply(context, value);
  }
  
  public boolean test(LootContext context, int value) {
    return this.predicate.test(context, value);
  }
  
  private OptionalInt unpackExact() {
    if (Objects.equals(this.min, this.max)) {
      NumberProvider numberProvider = this.min;
      if (numberProvider instanceof ConstantValue) {
        ConstantValue constant = (ConstantValue)numberProvider;
        if (Math.floor((double)constant.value()) == (double)constant.value())
          return OptionalInt.of((int)constant.value()); 
      } 
    } 
    return OptionalInt.empty();
  }
  
  @FunctionalInterface
  private static interface IntLimiter {
    int apply(LootContext param1LootContext, int param1Int);
  }
  
  @FunctionalInterface
  private static interface IntChecker {
    boolean test(LootContext param1LootContext, int param1Int);
  }
}
