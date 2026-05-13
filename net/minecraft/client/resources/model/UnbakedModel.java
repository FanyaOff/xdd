package net.minecraft.client.resources.model;

import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.client.resources.model.geometry.UnbakedGeometry;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.resources.Identifier;

public interface UnbakedModel {
  public static final String PARTICLE_TEXTURE_REFERENCE = "particle";
  
  default Boolean ambientOcclusion() {
    return null;
  }
  
  default GuiLight guiLight() {
    return null;
  }
  
  default ItemTransforms transforms() {
    return null;
  }
  
  default TextureSlots.Data textureSlots() {
    return TextureSlots.Data.EMPTY;
  }
  
  default UnbakedGeometry geometry() {
    return null;
  }
  
  default Identifier parent() {
    return null;
  }
  
  public enum GuiLight {
    FRONT("front"),
    SIDE("side");
    
    private final String name;
    
    GuiLight(String name) {
      this.name = name;
    }
    
    public static GuiLight getByName(String name) {
      for (GuiLight target : values()) {
        if (target.name.equals(name))
          return target; 
      } 
      throw new IllegalArgumentException("Invalid gui light: " + name);
    }
    
    public boolean lightLikeBlock() {
      return (this == SIDE);
    }
  }
}
