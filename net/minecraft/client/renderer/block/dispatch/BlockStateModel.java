package net.minecraft.client.renderer.block.dispatch;

import com.google.common.collect.Lists;
import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.Weighted;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.level.block.state.BlockState;

public interface BlockStateModel {
  void collectParts(RandomSource paramRandomSource, List<BlockStateModelPart> paramList);
  
  Material.Baked particleMaterial();
  
  int materialFlags();
  
  default boolean hasMaterialFlag(int flag) {
    return ((materialFlags() & flag) != 0);
  }
  
  public static interface UnbakedRoot extends ResolvableModel {
    BlockStateModel bake(BlockState param1BlockState, ModelBaker param1ModelBaker);
    
    Object visualEqualityGroup(BlockState param1BlockState);
  }
  
  public static interface Unbaked extends ResolvableModel {
    public static final Codec<Weighted<Variant>> ELEMENT_CODEC = RecordCodecBuilder.create(i -> i.group((App)
          Variant.MAP_CODEC.forGetter(Weighted::value), (App)
          ExtraCodecs.POSITIVE_INT.optionalFieldOf("weight", Integer.valueOf(1)).forGetter(Weighted::weight))
        .apply((Applicative)i, Weighted::new));
    
    public static final Codec<WeightedVariants.Unbaked> HARDCODED_WEIGHTED_CODEC;
    
    public static final Codec<Unbaked> CODEC = Codec.either(HARDCODED_WEIGHTED_CODEC, SingleVariant.Unbaked.CODEC)
      .flatComapMap(v -> 
        v.map(l -> l, r -> r), o -> {
          assert false : "Decompilation failed at line #70 -> offsets [0]";
          assert false : "Decompilation failed at line #71 -> offsets [44]";
          assert false : "Decompilation failed at line #72 -> offsets [59, 84]";
          assert false : "Decompilation failed at line #73 -> offsets [76]";
        });
    
    default BlockStateModel.UnbakedRoot asRoot() {
      return new BlockStateModel.SimpleCachedUnbakedRoot(this);
    }
    
    BlockStateModel bake(ModelBaker param1ModelBaker);
  }
  
  public static class SimpleCachedUnbakedRoot implements UnbakedRoot {
    private final BlockStateModel.Unbaked contents;
    
    private final ModelBaker.SharedOperationKey<BlockStateModel> bakingKey = new ModelBaker.SharedOperationKey<>() {
        public BlockStateModel compute(ModelBaker modelBakery) {
          return SimpleCachedUnbakedRoot.this.contents.bake(modelBakery);
        }
      };
    
    public SimpleCachedUnbakedRoot(BlockStateModel.Unbaked contents) {
      this.contents = contents;
    }
    
    public void resolveDependencies(ResolvableModel.Resolver resolver) {
      this.contents.resolveDependencies(resolver);
    }
    
    public BlockStateModel bake(BlockState blockState, ModelBaker modelBakery) {
      return modelBakery.<BlockStateModel>compute(this.bakingKey);
    }
    
    public Object visualEqualityGroup(BlockState blockState) {
      return this;
    }
  }
}
