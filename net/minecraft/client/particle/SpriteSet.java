package net.minecraft.client.particle;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.RandomSource;

public interface SpriteSet {
  TextureAtlasSprite get(int paramInt1, int paramInt2);
  
  TextureAtlasSprite get(RandomSource paramRandomSource);
  
  TextureAtlasSprite first();
}
