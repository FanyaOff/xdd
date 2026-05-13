package net.minecraft.client.renderer.state;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class MapRenderState {
  public Identifier texture;
  
  public final List<MapDecorationRenderState> decorations = new ArrayList<>();
  
  public static class MapDecorationRenderState {
    public TextureAtlasSprite atlasSprite;
    
    public byte x;
    
    public byte y;
    
    public byte rot;
    
    public boolean renderOnFrame;
    
    public Component name;
  }
}
