package net.minecraft.client.resources;

import com.mojang.blaze3d.platform.NativeImage;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

public class MapTextureManager implements AutoCloseable {
  private final Int2ObjectMap<MapInstance> maps = new Int2ObjectOpenHashMap();
  
  private final TextureManager textureManager;
  
  public MapTextureManager(TextureManager textureManager) {
    this.textureManager = textureManager;
  }
  
  public void update(MapId id, MapItemSavedData data) {
    getOrCreateMapInstance(id, data).forceUpload();
  }
  
  public Identifier prepareMapTexture(MapId id, MapItemSavedData data) {
    MapInstance mapInstance = getOrCreateMapInstance(id, data);
    mapInstance.updateTextureIfNeeded();
    return mapInstance.location;
  }
  
  public void resetData() {
    for (ObjectIterator<MapInstance> objectIterator = this.maps.values().iterator(); objectIterator.hasNext(); ) {
      MapInstance mapInstance = objectIterator.next();
      mapInstance.close();
    } 
    this.maps.clear();
  }
  
  private MapInstance getOrCreateMapInstance(MapId id, MapItemSavedData data) {
    return (MapInstance)this.maps.compute(id.id(), (k, instance) -> {
          if (instance == null)
            return new MapInstance(this, k, data); 
          instance.replaceMapData(data);
          return instance;
        });
  }
  
  public void close() {
    resetData();
  }
  
  private class MapInstance implements AutoCloseable {
    private MapItemSavedData data;
    
    private final DynamicTexture texture;
    
    private boolean requiresUpload = true;
    
    private final Identifier location;
    
    private MapInstance(MapTextureManager this$0, int id, MapItemSavedData data) {
      this.data = data;
      this.texture = new DynamicTexture(() -> "Map " + id, 128, 128, true);
      this.location = Identifier.withDefaultNamespace("map/" + id);
      this$0.textureManager.register(this.location, this.texture);
    }
    
    private void replaceMapData(MapItemSavedData data) {
      boolean dataChanged = (this.data != data);
      this.data = data;
      this.requiresUpload |= dataChanged;
    }
    
    public void forceUpload() {
      this.requiresUpload = true;
    }
    
    private void updateTextureIfNeeded() {
      if (this.requiresUpload) {
        NativeImage pixels = this.texture.getPixels();
        for (int y = 0; y < 128; y++) {
          for (int x = 0; x < 128; x++) {
            int i = x + y * 128;
            pixels.setPixel(x, y, MapColor.getColorFromPackedId(this.data.colors[i]));
          } 
        } 
        this.texture.upload();
        this.requiresUpload = false;
      } 
    }
    
    public void close() {
      this.texture.close();
    }
  }
}
