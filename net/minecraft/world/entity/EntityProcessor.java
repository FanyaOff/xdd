package net.minecraft.world.entity;

@FunctionalInterface
public interface EntityProcessor {
  public static final EntityProcessor NOP = input -> input;
  
  Entity process(Entity paramEntity);
}
