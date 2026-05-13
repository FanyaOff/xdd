package net.minecraft.client.renderer.block.dispatch.multipart;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.state.StateDefinition;

@FunctionalInterface
public interface Condition {
  public static final Codec<Condition> CODEC = Codec.recursive("condition", self -> {
        Codec<CombinedCondition> combinerCodec = Codec.simpleMap(CombinedCondition.Operation.CODEC, 
            
            self.listOf(), 
            StringRepresentable.keys(CombinedCondition.Operation.values()))
          .codec().comapFlatMap(map -> {
              if (map.size() != 1)
                return DataResult.error(() -> "Invalid map size for combiner condition, expected exactly one element"); 
              Map.Entry<CombinedCondition.Operation, List<Condition>> entry = map.entrySet().iterator().next();
              return DataResult.success(new CombinedCondition(entry.getKey(), entry.getValue()));
            }, condition -> Map.of(condition.operation(), condition.terms()));
        return Codec.either(combinerCodec, KeyValueCondition.CODEC)
          .flatComapMap(either -> 
            either.map(l -> l, r -> r), condition -> {
              assert false : "Decompilation failed at line #38 -> offsets [0]";
              assert false : "Decompilation failed at line #39 -> offsets [44]";
              assert false : "Decompilation failed at line #40 -> offsets [61]";
              assert false : "Decompilation failed at line #41 -> offsets [78]";
              assert false : "Decompilation failed at line #42 -> offsets [86]";
              assert false : "Decompilation failed at line #43 -> offsets [87]";
            });
      });
  
  <O, S extends net.minecraft.world.level.block.state.StateHolder<O, S>> Predicate<S> instantiate(StateDefinition<O, S> paramStateDefinition);
}
