package net.minecraft.world.level.material;

import com.google.common.collect.UnmodifiableIterator;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;

public class Fluids {
  public static final Fluid EMPTY = register(FluidIds.EMPTY, new EmptyFluid());
  
  public static final FlowingFluid FLOWING_WATER = Fluids.<FlowingFluid>register(FluidIds.FLOWING_WATER, new WaterFluid.Flowing());
  
  public static final FlowingFluid WATER = Fluids.<FlowingFluid>register(FluidIds.WATER, new WaterFluid.Source());
  
  public static final FlowingFluid FLOWING_LAVA = Fluids.<FlowingFluid>register(FluidIds.FLOWING_LAVA, new LavaFluid.Flowing());
  
  public static final FlowingFluid LAVA = Fluids.<FlowingFluid>register(FluidIds.LAVA, new LavaFluid.Source());
  
  private static <T extends Fluid> T register(ResourceKey<Fluid> id, T fluid) {
    return (T)Registry.register(BuiltInRegistries.FLUID, id, fluid);
  }
  
  static {
    for (Fluid fluid : BuiltInRegistries.FLUID) {
      for (UnmodifiableIterator<FluidState> unmodifiableIterator = fluid.getStateDefinition().getPossibleStates().iterator(); unmodifiableIterator.hasNext(); ) {
        FluidState state = unmodifiableIterator.next();
        Fluid.FLUID_STATE_REGISTRY.add(state);
      } 
    } 
  }
}
