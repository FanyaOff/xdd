package net.minecraft.world.attribute;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

public interface EnvironmentAttributeReader {
  public static final EnvironmentAttributeReader EMPTY = new EnvironmentAttributeReader() {
      public <Value> Value getDimensionValue(EnvironmentAttribute<Value> attribute) {
        return attribute.defaultValue();
      }
      
      public <Value> Value getValue(EnvironmentAttribute<Value> attribute, Vec3 pos, SpatialAttributeInterpolator biomeInterpolator) {
        return attribute.defaultValue();
      }
    };
  
  <Value> Value getDimensionValue(EnvironmentAttribute<Value> paramEnvironmentAttribute);
  
  default <Value> Value getValue(EnvironmentAttribute<Value> attribute, BlockPos pos) {
    return getValue(attribute, Vec3.atCenterOf(pos));
  }
  
  default <Value> Value getValue(EnvironmentAttribute<Value> attribute, Vec3 pos) {
    return getValue(attribute, pos, null);
  }
  
  <Value> Value getValue(EnvironmentAttribute<Value> paramEnvironmentAttribute, Vec3 paramVec3, SpatialAttributeInterpolator paramSpatialAttributeInterpolator);
  
  default <Value> Value getValue(LootContext context, EnvironmentAttribute<Value> attribute) {
    if (attribute.isPositional())
      return getValue(attribute, context.<Vec3>getParameter(LootContextParams.ORIGIN)); 
    return getDimensionValue(attribute);
  }
}
