package net.minecraft.client.resources.model;

import net.minecraft.resources.Identifier;

public interface ResolvableModel {
  void resolveDependencies(Resolver paramResolver);
  
  public static interface Resolver {
    void markDependency(Identifier param1Identifier);
  }
}
