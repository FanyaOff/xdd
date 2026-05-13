package net.minecraft.client.renderer.texture.atlas;

import com.google.common.collect.ImmutableList;
import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import java.io.BufferedReader;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.StrictJsonParser;
import org.slf4j.Logger;

public class SpriteSourceList {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final FileToIdConverter ATLAS_INFO_CONVERTER = new FileToIdConverter("atlases", ".json");
  
  private final List<SpriteSource> sources;
  
  private SpriteSourceList(List<SpriteSource> sources) {
    this.sources = sources;
  }
  
  public List<SpriteSource.Loader> list(ResourceManager resourceManager) {
    final Map<Identifier, SpriteSource.DiscardableLoader> sprites = new HashMap<>();
    SpriteSource.Output output = new SpriteSource.Output(this) {
        public void add(Identifier id, SpriteSource.DiscardableLoader sprite) {
          SpriteSource.DiscardableLoader previous = sprites.put(id, sprite);
          if (previous != null)
            previous.discard(); 
        }
        
        public void removeAll(Predicate<Identifier> predicate) {
          Iterator<Map.Entry<Identifier, SpriteSource.DiscardableLoader>> it = sprites.entrySet().iterator();
          while (it.hasNext()) {
            Map.Entry<Identifier, SpriteSource.DiscardableLoader> entry = it.next();
            if (predicate.test(entry.getKey())) {
              entry.getValue().discard();
              it.remove();
            } 
          } 
        }
      };
    this.sources.forEach(s -> s.run(resourceManager, output));
    ImmutableList.Builder<SpriteSource.Loader> result = ImmutableList.builder();
    result.add(loader -> MissingTextureAtlasSprite.create());
    result.addAll(sprites.values());
    return (List<SpriteSource.Loader>)result.build();
  }
  
  public static SpriteSourceList load(ResourceManager resourceManager, Identifier atlasId) {
    Identifier resourceId = ATLAS_INFO_CONVERTER.idToFile(atlasId);
    List<SpriteSource> loaders = new ArrayList<>();
    for (Resource entry : resourceManager.getResourceStack(resourceId)) {
      try (BufferedReader reader = entry.openAsReader()) {
        Dynamic<JsonElement> contents = new Dynamic((DynamicOps)JsonOps.INSTANCE, StrictJsonParser.parse(reader));
        loaders.addAll((Collection<? extends SpriteSource>)SpriteSources.FILE_CODEC.parse(contents).getOrThrow());
      } catch (Exception e) {
        LOGGER.error("Failed to parse atlas definition {} in pack {}", resourceId, entry.sourcePackId(), e);
      } 
    } 
    return new SpriteSourceList(loaders);
  }
}
