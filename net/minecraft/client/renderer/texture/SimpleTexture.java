package net.minecraft.client.renderer.texture;

import java.io.IOException;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

public class SimpleTexture extends ReloadableTexture {
  public SimpleTexture(Identifier location) {
    super(location);
  }
  
  public TextureContents loadContents(ResourceManager resourceManager) throws IOException {
    return TextureContents.load(resourceManager, resourceId());
  }
}
