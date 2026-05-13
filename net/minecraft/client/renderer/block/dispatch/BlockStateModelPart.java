package net.minecraft.client.renderer.block.dispatch;

import java.util.List;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;

public interface BlockStateModelPart {
  List<BakedQuad> getQuads(Direction paramDirection);
  
  boolean useAmbientOcclusion();
  
  Material.Baked particleMaterial();
  
  int materialFlags();
  
  public static interface Unbaked extends ResolvableModel {
    BlockStateModelPart bake(ModelBaker param1ModelBaker);
  }
}
