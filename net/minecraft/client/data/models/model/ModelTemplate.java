package net.minecraft.client.data.models.model;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Streams;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public class ModelTemplate {
  private final Optional<Identifier> model;
  
  private final Set<TextureSlot> requiredSlots;
  
  private final Optional<String> suffix;
  
  public ModelTemplate(Optional<Identifier> model, Optional<String> suffix, TextureSlot... requiredSlots) {
    this.model = model;
    this.suffix = suffix;
    this.requiredSlots = (Set<TextureSlot>)ImmutableSet.copyOf(requiredSlots);
  }
  
  public Identifier getDefaultModelLocation(Block block) {
    return ModelLocationUtils.getModelLocation(block, this.suffix.orElse(""));
  }
  
  public Identifier create(Block block, TextureMapping textures, BiConsumer<Identifier, ModelInstance> output) {
    return create(ModelLocationUtils.getModelLocation(block, this.suffix.orElse("")), textures, output);
  }
  
  public Identifier createWithSuffix(Block block, String extraSuffix, TextureMapping textures, BiConsumer<Identifier, ModelInstance> output) {
    return create(ModelLocationUtils.getModelLocation(block, extraSuffix + extraSuffix), textures, output);
  }
  
  public Identifier createWithOverride(Block block, String suffixOverride, TextureMapping textures, BiConsumer<Identifier, ModelInstance> output) {
    return create(ModelLocationUtils.getModelLocation(block, suffixOverride), textures, output);
  }
  
  public Identifier create(Item item, TextureMapping textures, BiConsumer<Identifier, ModelInstance> output) {
    return create(ModelLocationUtils.getModelLocation(item, this.suffix.orElse("")), textures, output);
  }
  
  public Identifier create(Identifier target, TextureMapping textures, BiConsumer<Identifier, ModelInstance> output) {
    Map<TextureSlot, Material> slots = createMap(textures);
    output.accept(target, () -> {
          JsonObject result = new JsonObject();
          this.model.ifPresent(m -> result.addProperty("parent", m.toString()));
          if (!slots.isEmpty()) {
            JsonObject textureObj = new JsonObject();
            slots.forEach((slot, value) -> {
                  JsonElement valueJson = (JsonElement)Material.CODEC.encodeStart((DynamicOps)JsonOps.INSTANCE, value).getOrThrow();
                  textureObj.add(slot.getId(), valueJson);
                });
            result.add("textures", (JsonElement)textureObj);
          } 
          return result;
        });
    return target;
  }
  
  private Map<TextureSlot, Material> createMap(TextureMapping mapping) {
    Objects.requireNonNull(mapping);
    return (Map<TextureSlot, Material>)Streams.concat(new Stream[] { this.requiredSlots.stream(), mapping.getForced() }).collect(ImmutableMap.toImmutableMap(Function.identity(), mapping::get));
  }
}
