package net.minecraft.nbt;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Splitter;
import com.google.common.collect.Comparators;
import com.google.common.collect.ImmutableMap;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.StateHolder;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.ValueOutput;
import org.slf4j.Logger;

public final class NbtUtils {
  private static final Comparator<ListTag> YXZ_LISTTAG_INT_COMPARATOR = Comparator.comparingInt(list -> list.getIntOr(1, 0)).thenComparingInt(list -> list.getIntOr(0, 0)).thenComparingInt(list -> list.getIntOr(2, 0));
  
  private static final Comparator<ListTag> YXZ_LISTTAG_DOUBLE_COMPARATOR = Comparator.comparingDouble(list -> list.getDoubleOr(1, 0.0D)).thenComparingDouble(list -> list.getDoubleOr(0, 0.0D)).thenComparingDouble(list -> list.getDoubleOr(2, 0.0D));
  
  private static final Codec<ResourceKey<Block>> BLOCK_NAME_CODEC = ResourceKey.codec(Registries.BLOCK);
  
  public static final String SNBT_DATA_TAG = "data";
  
  private static final char PROPERTIES_START = '{';
  
  private static final char PROPERTIES_END = '}';
  
  private static final String ELEMENT_SEPARATOR = ",";
  
  private static final char KEY_VALUE_SEPARATOR = ':';
  
  private static final Splitter COMMA_SPLITTER = Splitter.on(",");
  
  private static final Splitter COLON_SPLITTER = Splitter.on(':').limit(2);
  
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final int INDENT = 2;
  
  private static final int NOT_FOUND = -1;
  
  @VisibleForTesting
  public static boolean compareNbt(Tag expected, Tag actual, boolean partialListMatches) {
    if (expected == actual)
      return true; 
    if (expected == null)
      return true; 
    if (actual == null)
      return false; 
    if (!expected.getClass().equals(actual.getClass()))
      return false; 
    if (expected instanceof CompoundTag) {
      CompoundTag expectedCompound = (CompoundTag)expected;
      CompoundTag actualCompound = (CompoundTag)actual;
      if (actualCompound.size() < expectedCompound.size())
        return false; 
      for (Map.Entry<String, Tag> entry : expectedCompound.entrySet()) {
        Tag tag = entry.getValue();
        if (!compareNbt(tag, actualCompound.get(entry.getKey()), partialListMatches))
          return false; 
      } 
      return true;
    } 
    if (expected instanceof ListTag) {
      ListTag expectedList = (ListTag)expected;
      if (partialListMatches) {
        ListTag actualList = (ListTag)actual;
        if (expectedList.isEmpty())
          return actualList.isEmpty(); 
        if (actualList.size() < expectedList.size())
          return false; 
        for (Tag tag : (Iterable<Tag>)expectedList) {
          boolean found = false;
          for (Tag value : (Iterable<Tag>)actualList) {
            if (compareNbt(tag, value, partialListMatches)) {
              found = true;
              break;
            } 
          } 
          if (!found)
            return false; 
        } 
        return true;
      } 
    } 
    return expected.equals(actual);
  }
  
  public static BlockState readBlockState(HolderGetter<Block> blocks, CompoundTag tag) {
    Objects.requireNonNull(blocks);
    Optional<? extends Holder<Block>> blockHolder = tag.<ResourceKey<Block>>read("Name", BLOCK_NAME_CODEC).flatMap(blocks::get);
    if (blockHolder.isEmpty())
      return Blocks.AIR.defaultBlockState(); 
    Block block = blockHolder.get().value();
    BlockState result = block.defaultBlockState();
    Optional<CompoundTag> properties = tag.getCompound("Properties");
    if (properties.isPresent()) {
      StateDefinition<Block, BlockState> definition = block.getStateDefinition();
      for (String key : properties.get().keySet()) {
        Property<?> property = definition.getProperty(key);
        if (property != null)
          result = setValueHelper(result, (Property)property, key, properties.get(), tag); 
      } 
    } 
    return result;
  }
  
  private static <S extends StateHolder<?, S>, T extends Comparable<T>> S setValueHelper(S result, Property<T> property, String key, CompoundTag properties, CompoundTag tag) {
    Objects.requireNonNull(property);
    Optional<T> value = properties.getString(key).flatMap(property::getValue);
    if (value.isPresent())
      return result.<T, T>setValue(property, (Comparable)value.get()); 
    LOGGER.warn("Unable to read property: {} with value: {} for blockstate: {}", key, properties.get(key), tag);
    return result;
  }
  
  private static void writeStateProperties(StateHolder<?, ?> state, CompoundTag tag) {
    if (!state.isSingletonState()) {
      CompoundTag properties = new CompoundTag();
      state.getValues().forEach(value -> 
          properties.putString(value.property().getName(), value.valueName()));
      tag.put("Properties", properties);
    } 
  }
  
  public static CompoundTag writeBlockState(BlockState state) {
    CompoundTag tag = new CompoundTag();
    tag.putString("Name", BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
    writeStateProperties(state, tag);
    return tag;
  }
  
  public static CompoundTag writeFluidState(FluidState state) {
    CompoundTag tag = new CompoundTag();
    tag.putString("Name", BuiltInRegistries.FLUID.getKey(state.getType()).toString());
    writeStateProperties(state, tag);
    return tag;
  }
  
  public static String prettyPrint(Tag tag, boolean withBinaryBlobs) {
    return prettyPrint(new StringBuilder(), tag, 0, withBinaryBlobs).toString();
  }
  
  public static StringBuilder prettyPrint(StringBuilder builder, Tag input, int indent, boolean withBinaryBlobs) {
    assert false : "Decompilation failed at line #188 -> offsets [0, 1245]";
    assert false : "Decompilation failed at line #189 -> offsets [74]";
    assert false : "Decompilation failed at line #190 -> offsets [90]";
    assert false : "Decompilation failed at line #191 -> offsets [101]";
    assert false : "Decompilation failed at line #192 -> offsets [108]";
    assert false : "Decompilation failed at line #194 -> offsets [115]";
    assert false : "Decompilation failed at line #196 -> offsets [120]";
    assert false : "Decompilation failed at line #197 -> offsets [143]";
    assert false : "Decompilation failed at line #198 -> offsets [147]";
    assert false : "Decompilation failed at line #199 -> offsets [155, 265]";
    assert false : "Decompilation failed at line #200 -> offsets [166]";
    assert false : "Decompilation failed at line #201 -> offsets [171]";
    assert false : "Decompilation failed at line #203 -> offsets [178]";
    assert false : "Decompilation failed at line #204 -> offsets [194]";
    assert false : "Decompilation failed at line #205 -> offsets [201]";
    assert false : "Decompilation failed at line #206 -> offsets [209]";
    assert false : "Decompilation failed at line #208 -> offsets [220]";
    assert false : "Decompilation failed at line #209 -> offsets [225]";
    assert false : "Decompilation failed at line #211 -> offsets [232]";
    assert false : "Decompilation failed at line #214 -> offsets [274]";
    assert false : "Decompilation failed at line #216 -> offsets [288]";
    assert false : "Decompilation failed at line #217 -> offsets [295]";
    assert false : "Decompilation failed at line #218 -> offsets [306]";
    assert false : "Decompilation failed at line #220 -> offsets [310]";
    assert false : "Decompilation failed at line #221 -> offsets [317]";
    assert false : "Decompilation failed at line #222 -> offsets [324]";
    assert false : "Decompilation failed at line #223 -> offsets [353]";
    assert false : "Decompilation failed at line #224 -> offsets [358]";
    assert false : "Decompilation failed at line #227 -> offsets [365, 412]";
    assert false : "Decompilation failed at line #228 -> offsets [375]";
    assert false : "Decompilation failed at line #229 -> offsets [380]";
    assert false : "Decompilation failed at line #232 -> offsets [388]";
    assert false : "Decompilation failed at line #233 -> offsets [396]";
    assert false : "Decompilation failed at line #235 -> offsets [418]";
    assert false : "Decompilation failed at line #236 -> offsets [423]";
    assert false : "Decompilation failed at line #238 -> offsets [430]";
    assert false : "Decompilation failed at line #239 -> offsets [441]";
    assert false : "Decompilation failed at line #241 -> offsets [445]";
    assert false : "Decompilation failed at line #242 -> offsets [452]";
    assert false : "Decompilation failed at line #244 -> offsets [459]";
    assert false : "Decompilation failed at line #245 -> offsets [462, 519]";
    assert false : "Decompilation failed at line #246 -> offsets [488]";
    assert false : "Decompilation failed at line #249 -> offsets [525]";
    assert false : "Decompilation failed at line #251 -> offsets [530]";
    assert false : "Decompilation failed at line #253 -> offsets [553]";
    assert false : "Decompilation failed at line #254 -> offsets [557]";
    assert false : "Decompilation failed at line #255 -> offsets [565, 675]";
    assert false : "Decompilation failed at line #256 -> offsets [576]";
    assert false : "Decompilation failed at line #257 -> offsets [581]";
    assert false : "Decompilation failed at line #259 -> offsets [588]";
    assert false : "Decompilation failed at line #260 -> offsets [604]";
    assert false : "Decompilation failed at line #261 -> offsets [611]";
    assert false : "Decompilation failed at line #262 -> offsets [619]";
    assert false : "Decompilation failed at line #264 -> offsets [630]";
    assert false : "Decompilation failed at line #265 -> offsets [635]";
    assert false : "Decompilation failed at line #267 -> offsets [642]";
    assert false : "Decompilation failed at line #270 -> offsets [684]";
    assert false : "Decompilation failed at line #273 -> offsets [698]";
    assert false : "Decompilation failed at line #274 -> offsets [705]";
    assert false : "Decompilation failed at line #275 -> offsets [716]";
    assert false : "Decompilation failed at line #277 -> offsets [720]";
    assert false : "Decompilation failed at line #278 -> offsets [727]";
    assert false : "Decompilation failed at line #279 -> offsets [737]";
    assert false : "Decompilation failed at line #281 -> offsets [742]";
    assert false : "Decompilation failed at line #282 -> offsets [753]";
    assert false : "Decompilation failed at line #283 -> offsets [773]";
    assert false : "Decompilation failed at line #284 -> offsets [780]";
    assert false : "Decompilation failed at line #287 -> offsets [788]";
    assert false : "Decompilation failed at line #288 -> offsets [816]";
    assert false : "Decompilation failed at line #290 -> offsets [826, 930]";
    assert false : "Decompilation failed at line #291 -> offsets [841]";
    assert false : "Decompilation failed at line #292 -> offsets [846]";
    assert false : "Decompilation failed at line #295 -> offsets [854]";
    assert false : "Decompilation failed at line #296 -> offsets [868]";
    assert false : "Decompilation failed at line #297 -> offsets [914]";
    assert false : "Decompilation failed at line #300 -> offsets [936]";
    assert false : "Decompilation failed at line #301 -> offsets [946]";
    assert false : "Decompilation failed at line #303 -> offsets [953]";
    assert false : "Decompilation failed at line #304 -> offsets [964]";
    assert false : "Decompilation failed at line #306 -> offsets [968]";
    assert false : "Decompilation failed at line #307 -> offsets [975]";
    assert false : "Decompilation failed at line #309 -> offsets [982]";
    assert false : "Decompilation failed at line #310 -> offsets [985, 1043]";
    assert false : "Decompilation failed at line #311 -> offsets [1011]";
    assert false : "Decompilation failed at line #314 -> offsets [1049]";
    assert false : "Decompilation failed at line #316 -> offsets [1055]";
    assert false : "Decompilation failed at line #318 -> offsets [1078]";
    assert false : "Decompilation failed at line #319 -> offsets [1082]";
    assert false : "Decompilation failed at line #320 -> offsets [1090, 1200]";
    assert false : "Decompilation failed at line #321 -> offsets [1101]";
    assert false : "Decompilation failed at line #322 -> offsets [1106]";
    assert false : "Decompilation failed at line #324 -> offsets [1113]";
    assert false : "Decompilation failed at line #325 -> offsets [1129]";
    assert false : "Decompilation failed at line #326 -> offsets [1136]";
    assert false : "Decompilation failed at line #327 -> offsets [1144]";
    assert false : "Decompilation failed at line #329 -> offsets [1155]";
    assert false : "Decompilation failed at line #330 -> offsets [1160]";
    assert false : "Decompilation failed at line #332 -> offsets [1167]";
    assert false : "Decompilation failed at line #335 -> offsets [1209]";
    assert false : "Decompilation failed at line #338 -> offsets [1223]";
    assert false : "Decompilation failed at line #339 -> offsets [1230]";
    assert false : "Decompilation failed at line #340 -> offsets [1241]";
  }
  
  private static StringBuilder indent(int indent, StringBuilder builder) {
    int index = builder.lastIndexOf("\n") + 1;
    int len = builder.length() - index;
    for (int i = 0; i < 2 * indent - len; i++)
      builder.append(' '); 
    return builder;
  }
  
  public static Component toPrettyComponent(Tag tag) {
    return new TextComponentTagVisitor("").visit(tag);
  }
  
  public static String structureToSnbt(CompoundTag structure) {
    return new SnbtPrinterTagVisitor().visit(packStructureTemplate(structure));
  }
  
  public static CompoundTag snbtToStructure(String snbt) throws CommandSyntaxException {
    return unpackStructureTemplate(TagParser.parseCompoundFully(snbt));
  }
  
  @VisibleForTesting
  static CompoundTag packStructureTemplate(CompoundTag snbt) {
    ListTag palette;
    Optional<ListTag> palettes = snbt.getList("palettes");
    if (palettes.isPresent()) {
      palette = palettes.get().getListOrEmpty(0);
    } else {
      palette = snbt.getListOrEmpty("palette");
    } 
    ListTag deflatedPalette = (ListTag)palette.compoundStream().map(NbtUtils::packBlockState).map(StringTag::valueOf).collect(Collectors.toCollection(ListTag::new));
    snbt.put("palette", deflatedPalette);
    if (palettes.isPresent()) {
      ListTag newPalettes = new ListTag();
      palettes.get().stream().flatMap(tag -> tag.asList().stream()).forEach(oldPalette -> {
            CompoundTag newPalette = new CompoundTag();
            for (int i = 0; i < oldPalette.size(); i++)
              newPalette.putString(deflatedPalette.getString(i).orElseThrow(), packBlockState(oldPalette.getCompound(i).orElseThrow())); 
            newPalettes.add(newPalette);
          });
      snbt.put("palettes", newPalettes);
    } 
    Optional<ListTag> oldEntities = snbt.getList("entities");
    if (oldEntities.isPresent()) {
      ListTag newEntities = (ListTag)oldEntities.get().compoundStream()
        .sorted(Comparator.comparing(tag -> tag.getList("pos"), Comparators.emptiesLast(YXZ_LISTTAG_DOUBLE_COMPARATOR)))
        .collect(Collectors.toCollection(ListTag::new));
      snbt.put("entities", newEntities);
    } 
    ListTag blockData = (ListTag)snbt.getList("blocks").stream().flatMap(ListTag::compoundStream)
      .sorted(Comparator.comparing(tag -> tag.getList("pos"), Comparators.emptiesLast(YXZ_LISTTAG_INT_COMPARATOR)))
      .peek(block -> block.putString("state", deflatedPalette.getString(block.getIntOr("state", 0)).orElseThrow()))
      .collect(Collectors.toCollection(ListTag::new));
    snbt.put("data", blockData);
    snbt.remove("blocks");
    return snbt;
  }
  
  @VisibleForTesting
  static CompoundTag unpackStructureTemplate(CompoundTag template) {
    ListTag packedPalette = template.getListOrEmpty("palette");
    Map<String, Tag> palette = (Map<String, Tag>)packedPalette.stream()
      .flatMap(tag -> tag.asString().stream())
      .collect(ImmutableMap.toImmutableMap(Function.identity(), NbtUtils::unpackBlockState));
    Optional<ListTag> oldPalettes = template.getList("palettes");
    if (oldPalettes.isPresent()) {
      template.put("palettes", (Tag)oldPalettes.get().compoundStream()
          .map(oldPalette -> 



            
            palette.keySet().stream().map(key -> oldPalette.getString(key).orElseThrow()).map(NbtUtils::unpackBlockState).collect(Collectors.toCollection(ListTag::new)))
          .collect(Collectors.toCollection(ListTag::new)));
      template.remove("palette");
    } else {
      template.put("palette", (Tag)palette.values().stream().collect(Collectors.toCollection(ListTag::new)));
    } 
    Optional<ListTag> maybeBlocks = template.getList("data");
    if (maybeBlocks.isPresent()) {
      Object2IntOpenHashMap object2IntOpenHashMap = new Object2IntOpenHashMap();
      object2IntOpenHashMap.defaultReturnValue(-1);
      for (int i = 0; i < packedPalette.size(); i++)
        object2IntOpenHashMap.put(packedPalette.getString(i).orElseThrow(), i); 
      ListTag blocks = maybeBlocks.get();
      for (int j = 0; j < blocks.size(); j++) {
        CompoundTag block = blocks.getCompound(j).orElseThrow();
        String stateName = block.getString("state").orElseThrow();
        int stateId = object2IntOpenHashMap.getInt(stateName);
        if (stateId == -1)
          throw new IllegalStateException("Entry " + stateName + " missing from palette"); 
        block.putInt("state", stateId);
      } 
      template.put("blocks", blocks);
      template.remove("data");
    } 
    return template;
  }
  
  @VisibleForTesting
  static String packBlockState(CompoundTag compound) {
    StringBuilder builder = new StringBuilder(compound.getString("Name").orElseThrow());
    compound.getCompound("Properties").ifPresent(properties -> {
          String keyValues = (String)properties.entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .map(entry -> (String)entry.getKey() + ":" + (String)entry.getKey())
            .collect(Collectors.joining(","));
          builder.append('{').append(keyValues).append('}');
        });
    return builder.toString();
  }
  
  @VisibleForTesting
  static CompoundTag unpackBlockState(String compound) {
    String name;
    CompoundTag tag = new CompoundTag();
    int openIndex = compound.indexOf('{');
    if (openIndex >= 0) {
      name = compound.substring(0, openIndex);
      CompoundTag properties = new CompoundTag();
      if (openIndex + 2 <= compound.length()) {
        String values = compound.substring(openIndex + 1, compound.indexOf('}', openIndex));
        COMMA_SPLITTER.split(values).forEach(keyValue -> {
              List<String> parts = COLON_SPLITTER.splitToList(keyValue);
              if (parts.size() == 2) {
                properties.putString(parts.get(0), parts.get(1));
              } else {
                LOGGER.error("Something went wrong parsing: '{}' -- incorrect gamedata!", compound);
              } 
            });
        tag.put("Properties", properties);
      } 
    } else {
      name = compound;
    } 
    tag.putString("Name", name);
    return tag;
  }
  
  public static CompoundTag addCurrentDataVersion(CompoundTag tag) {
    int version = SharedConstants.getCurrentVersion().dataVersion().version();
    return addDataVersion(tag, version);
  }
  
  public static CompoundTag addDataVersion(CompoundTag tag, int version) {
    tag.putInt("DataVersion", version);
    return tag;
  }
  
  public static <T> Dynamic<T> addDataVersion(Dynamic<T> tag, int version) {
    return tag.set("DataVersion", tag.createInt(version));
  }
  
  public static void addCurrentDataVersion(ValueOutput output) {
    int version = SharedConstants.getCurrentVersion().dataVersion().version();
    addDataVersion(output, version);
  }
  
  public static void addDataVersion(ValueOutput output, int version) {
    output.putInt("DataVersion", version);
  }
  
  public static int getDataVersion(CompoundTag tag) {
    return getDataVersion(tag, -1);
  }
  
  public static int getDataVersion(CompoundTag tag, int _default) {
    return tag.getIntOr("DataVersion", _default);
  }
  
  public static int getDataVersion(Dynamic<?> dynamic) {
    return getDataVersion(dynamic, -1);
  }
  
  public static int getDataVersion(Dynamic<?> dynamic, int _default) {
    return dynamic.get("DataVersion").asInt(_default);
  }
}
