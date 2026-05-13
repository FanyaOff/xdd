package net.minecraft.resources;

import com.mojang.datafixers.util.Either;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;

public class HolderSetCodec<E> implements Codec<HolderSet<E>> {
  private final ResourceKey<? extends Registry<E>> registryKey;
  
  private final Codec<Holder<E>> elementCodec;
  
  private final Codec<List<Holder<E>>> homogenousListCodec;
  
  private final Codec<Either<TagKey<E>, List<Holder<E>>>> registryAwareCodec;
  
  private static <E> Codec<List<Holder<E>>> homogenousList(Codec<Holder<E>> elementCodec, boolean alwaysUseList) {
    Codec<List<Holder<E>>> listCodec = elementCodec.listOf().validate(ExtraCodecs.ensureHomogenous(Holder::kind));
    if (alwaysUseList)
      return listCodec; 
    return ExtraCodecs.compactListCodec(elementCodec, listCodec);
  }
  
  public static <E> Codec<HolderSet<E>> create(ResourceKey<? extends Registry<E>> registryKey, Codec<Holder<E>> elementCodec, boolean alwaysUseList) {
    return new HolderSetCodec<>(registryKey, elementCodec, alwaysUseList);
  }
  
  private HolderSetCodec(ResourceKey<? extends Registry<E>> registryKey, Codec<Holder<E>> elementCodec, boolean alwaysUseList) {
    this.registryKey = registryKey;
    this.elementCodec = elementCodec;
    this.homogenousListCodec = homogenousList(elementCodec, alwaysUseList);
    this.registryAwareCodec = Codec.either(
        TagKey.hashedCodec(registryKey), this.homogenousListCodec);
  }
  
  public <T> DataResult<Pair<HolderSet<E>, T>> decode(DynamicOps<T> ops, T input) {
    if (ops instanceof RegistryOps) {
      RegistryOps<T> registryOps = (RegistryOps<T>)ops;
      Optional<HolderGetter<E>> registryOptional = registryOps.getter(this.registryKey);
      if (registryOptional.isPresent()) {
        HolderGetter<E> registry = registryOptional.get();
        return 
          this.registryAwareCodec.decode(ops, input)
          .flatMap(p -> {
              DataResult<HolderSet<E>> result = (DataResult<HolderSet<E>>)((Either)p.getFirst()).map(tag -> 
                  lookupTag(registry, tag), values -> 
                  DataResult.success(HolderSet.direct(values)));
              return result.map(holders -> Pair.of(holders, p.getSecond()));
            });
      } 
    } 
    return decodeWithoutRegistry(ops, input);
  }
  
  private static <E> DataResult<HolderSet<E>> lookupTag(HolderGetter<E> registry, TagKey<E> key) {
    return registry.get(key)
      .map(DataResult::success)
      .orElseGet(() -> DataResult.error(() -> "Missing tag: '" + String.valueOf(key.location()) + "' in '" + String.valueOf(key.registry().identifier()) + "'"));
  }
  
  public <T> DataResult<T> encode(HolderSet<E> input, DynamicOps<T> ops, T prefix) {
    if (ops instanceof RegistryOps) {
      RegistryOps<T> registryOps = (RegistryOps<T>)ops;
      Optional<HolderOwner<E>> maybeOwner = registryOps.owner(this.registryKey);
      if (maybeOwner.isPresent()) {
        if (!input.canSerializeIn((HolderOwner<T>)maybeOwner.get()))
          return DataResult.error(() -> "HolderSet " + String.valueOf(input) + " is not valid in current registry set"); 
        return this.registryAwareCodec.encode(input.unwrap().mapRight(List::copyOf), ops, prefix);
      } 
    } 
    return encodeWithoutRegistry(input, ops, prefix);
  }
  
  private <T> DataResult<Pair<HolderSet<E>, T>> decodeWithoutRegistry(DynamicOps<T> ops, T input) {
    return this.elementCodec.listOf().decode(ops, input).flatMap(p -> {
          List<Holder.Direct<E>> directHolders = new ArrayList<>();
          for (Holder<E> holder : (Iterable<Holder<E>>)p.getFirst()) {
            if (holder instanceof Holder.Direct) {
              Holder.Direct<E> direct = (Holder.Direct<E>)holder;
              directHolders.add(direct);
              continue;
            } 
            return DataResult.error(() -> "Can't decode element " + String.valueOf(holder) + " without registry");
          } 
          return DataResult.success(new Pair(HolderSet.direct(directHolders), p.getSecond()));
        });
  }
  
  private <T> DataResult<T> encodeWithoutRegistry(HolderSet<E> input, DynamicOps<T> ops, T prefix) {
    return this.homogenousListCodec.encode(input.stream().toList(), ops, prefix);
  }
}
