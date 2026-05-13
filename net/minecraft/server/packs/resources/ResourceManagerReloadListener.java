package net.minecraft.server.packs.resources;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import net.minecraft.util.Unit;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;

public interface ResourceManagerReloadListener extends PreparableReloadListener {
  default CompletableFuture<Void> reload(PreparableReloadListener.SharedState currentReload, Executor taskExecutor, PreparableReloadListener.PreparationBarrier preparationBarrier, Executor reloadExecutor) {
    ResourceManager manager = currentReload.resourceManager();
    return preparationBarrier.<Unit>wait(Unit.INSTANCE).thenRunAsync(() -> {
          ProfilerFiller reloadProfiler = Profiler.get();
          reloadProfiler.push("listener");
          onResourceManagerReload(manager);
          reloadProfiler.pop();
        }, reloadExecutor);
  }
  
  void onResourceManagerReload(ResourceManager paramResourceManager);
}
