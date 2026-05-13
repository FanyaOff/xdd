package net.minecraft.util;

import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.Lifecycle;
import com.mojang.serialization.ListBuilder;
import java.util.function.UnaryOperator;

public abstract class AbstractListBuilder<T, B> implements ListBuilder<T> {
  private final DynamicOps<T> ops;
  
  protected DataResult<B> builder = DataResult.success(initBuilder(), Lifecycle.stable());
  
  protected AbstractListBuilder(DynamicOps<T> ops) {
    this.ops = ops;
  }
  
  public DynamicOps<T> ops() {
    return this.ops;
  }
  
  public ListBuilder<T> add(T value) {
    this.builder = this.builder.map(b -> append(b, value));
    return this;
  }
  
  public ListBuilder<T> add(DataResult<T> value) {
    this.builder = this.builder.apply2stable(this::append, value);
    return this;
  }
  
  public ListBuilder<T> withErrorsFrom(DataResult<?> result) {
    this.builder = this.builder.flatMap(r -> result.map(v -> r));
    return this;
  }
  
  public ListBuilder<T> mapError(UnaryOperator<String> onError) {
    this.builder = this.builder.mapError(onError);
    return this;
  }
  
  public DataResult<T> build(T prefix) {
    DataResult<T> result = this.builder.flatMap(b -> build(b, prefix));
    this.builder = DataResult.success(initBuilder(), Lifecycle.stable());
    return result;
  }
  
  protected abstract B initBuilder();
  
  protected abstract B append(B paramB, T paramT);
  
  protected abstract DataResult<T> build(B paramB, T paramT);
}
