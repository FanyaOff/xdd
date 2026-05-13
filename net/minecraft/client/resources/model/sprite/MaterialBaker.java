package net.minecraft.client.resources.model.sprite;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.Multimaps;
import com.mojang.logging.LogUtils;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.SpriteLoader;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;

public abstract class MaterialBaker {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private final Material.Baked missingSprite;
  
  private final Material.Baked missingSpriteForceTranslucent;
  
  private final Multimap<String, Identifier> missingSprites = Multimaps.synchronizedMultimap((Multimap)HashMultimap.create());
  
  private final Multimap<String, String> missingReferences = Multimaps.synchronizedMultimap((Multimap)HashMultimap.create());
  
  private final Map<Material, Material.Baked> bakedMaterials = new ConcurrentHashMap<>();
  
  private final Function<Material, Material.Baked> bakerFunction = this::bake;
  
  public MaterialBaker(TextureAtlasSprite missingSprite) {
    this.missingSprite = new Material.Baked(missingSprite, false);
    this.missingSpriteForceTranslucent = new Material.Baked(missingSprite, true);
  }
  
  public Material.Baked replacementForMissingMaterial(Material material) {
    return material.forceTranslucent() ? this.missingSpriteForceTranslucent : this.missingSprite;
  }
  
  public Material.Baked get(Material material, ModelDebugName name) {
    if (material.sprite().equals(MissingTextureAtlasSprite.getLocation()))
      return replacementForMissingMaterial(material); 
    Material.Baked baked = this.bakedMaterials.computeIfAbsent(material, this.bakerFunction);
    if (baked == null) {
      this.missingSprites.put(name.debugName(), material.sprite());
      return replacementForMissingMaterial(material);
    } 
    return baked;
  }
  
  protected static Material.Baked bakeForAtlas(Material material, SpriteLoader.Preparations atlas) {
    TextureAtlasSprite sprite = atlas.getSprite(material.sprite());
    if (sprite != null)
      return new Material.Baked(sprite, material.forceTranslucent()); 
    return null;
  }
  
  public Material.Baked resolveSlot(TextureSlots slots, String id, ModelDebugName name) {
    Material resolvedMaterial = slots.getMaterial(id);
    return (resolvedMaterial != null) ? get(resolvedMaterial, name) : reportMissingReference(id, name);
  }
  
  public Material.Baked reportMissingReference(String reference, ModelDebugName responsibleModel) {
    this.missingReferences.put(responsibleModel.debugName(), reference);
    return this.missingSprite;
  }
  
  public void logMissingTextures() {
    this.missingSprites.asMap().forEach((location, sprites) -> 
        LOGGER.warn("Missing textures in model {}:\n{}", location, sprites.stream().sorted().map(sprite -> "    " + String.valueOf(sprite)).collect(Collectors.joining("\n"))));
    this.missingReferences.asMap().forEach((location, references) -> 
        LOGGER.warn("Missing texture references in model {}:\n{}", location, references.stream().sorted().map(reference -> "    " + reference).collect(Collectors.joining("\n"))));
  }
  
  protected abstract Material.Baked bake(Material paramMaterial);
}
