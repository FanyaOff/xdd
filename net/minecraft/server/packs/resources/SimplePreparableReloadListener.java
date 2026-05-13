package net.minecraft.server.packs.resources;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;

public abstract class SimplePreparableReloadListener<T> implements PreparableReloadListener {
  public final CompletableFuture<Void> reload(PreparableReloadListener.SharedState currentReload, Executor taskExecutor, PreparableReloadListener.PreparationBarrier preparationBarrier, Executor reloadExecutor) {
    ResourceManager manager = currentReload.resourceManager();
    Objects.requireNonNull(preparationBarrier);
    return CompletableFuture.supplyAsync(() -> prepare(manager, Profiler.get()), taskExecutor).thenCompose(preparationBarrier::wait)
      .thenAcceptAsync(preparations -> apply(preparations, manager, Profiler.get()), reloadExecutor);
  }
  
  protected abstract T prepare(ResourceManager paramResourceManager, ProfilerFiller paramProfilerFiller);
  
  protected abstract void apply(T paramT, ResourceManager paramResourceManager, ProfilerFiller paramProfilerFiller);
}
