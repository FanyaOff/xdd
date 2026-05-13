package net.minecraft.util.datafix.fixes;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Lists;
import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.DataFixUtils;
import com.mojang.datafixers.OpticFinder;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.datafixers.types.Type;
import com.mojang.datafixers.types.templates.List;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Dynamic;
import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntIterator;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.Arrays;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.util.datafix.PackedBitStorage;

public class LeavesFix extends DataFix {
  private static final int NORTH_WEST_MASK = 128;
  
  private static final int WEST_MASK = 64;
  
  private static final int SOUTH_WEST_MASK = 32;
  
  private static final int SOUTH_MASK = 16;
  
  private static final int SOUTH_EAST_MASK = 8;
  
  private static final int EAST_MASK = 4;
  
  private static final int NORTH_EAST_MASK = 2;
  
  private static final int NORTH_MASK = 1;
  
  private static final int[][] DIRECTIONS = new int[][] { new int[] { -1, 0, 0 }, new int[] { 1, 0, 0 }, new int[] { 0, -1, 0 }, new int[] { 0, 1, 0 }, new int[] { 0, 0, -1 }, new int[] { 0, 0, 1 } };
  
  private static final int DECAY_DISTANCE = 7;
  
  private static final int SIZE_BITS = 12;
  
  private static final int SIZE = 4096;
  
  private static final Object2IntMap<String> LEAVES = (Object2IntMap<String>)DataFixUtils.make(new Object2IntOpenHashMap(), map -> {
        map.put("minecraft:acacia_leaves", 0);
        map.put("minecraft:birch_leaves", 1);
        map.put("minecraft:dark_oak_leaves", 2);
        map.put("minecraft:jungle_leaves", 3);
        map.put("minecraft:oak_leaves", 4);
        map.put("minecraft:spruce_leaves", 5);
      });
  
  private static final Set<String> LOGS = (Set<String>)ImmutableSet.of("minecraft:acacia_bark", "minecraft:birch_bark", "minecraft:dark_oak_bark", "minecraft:jungle_bark", "minecraft:oak_bark", "minecraft:spruce_bark", new String[] { 
        "minecraft:acacia_log", "minecraft:birch_log", "minecraft:dark_oak_log", "minecraft:jungle_log", "minecraft:oak_log", "minecraft:spruce_log", "minecraft:stripped_acacia_log", "minecraft:stripped_birch_log", "minecraft:stripped_dark_oak_log", "minecraft:stripped_jungle_log", 
        "minecraft:stripped_oak_log", "minecraft:stripped_spruce_log" });
  
  public LeavesFix(Schema outputSchema, boolean changesType) {
    super(outputSchema, changesType);
  }
  
  protected TypeRewriteRule makeRule() {
    Type<?> chunkType = getInputSchema().getType(References.CHUNK);
    OpticFinder<?> levelFinder = chunkType.findField("Level");
    OpticFinder<?> sectionsFinder = levelFinder.type().findField("Sections");
    Type<?> sectionsType = sectionsFinder.type();
    if (!(sectionsType instanceof List.ListType))
      throw new IllegalStateException("Expecting sections to be a list."); 
    Type<?> sectionType = ((List.ListType)sectionsType).getElement();
    OpticFinder<?> sectionFinder = DSL.typeFinder(sectionType);
    return fixTypeEverywhereTyped("Leaves fix", chunkType, chunk -> chunk.updateTyped(levelFinder, level -> {
            int[] sides = { 0 };
            Typed<?> newLevel = level.updateTyped(sectionsFinder, sections -> {
                  Int2ObjectOpenHashMap int2ObjectOpenHashMap = new Int2ObjectOpenHashMap((Map)sections.getAllTyped(sectionFinder).stream().map(section -> new LeavesSection(section, getInputSchema())).collect(Collectors.toMap(Section::getIndex, s -> s)));
                  if (int2ObjectOpenHashMap.values().stream().allMatch(Section::isSkippable))
                    return sections; 
                  java.util.List<IntSet> queue = Lists.newArrayList();
                  for (int j = 0; j < 7; j++)
                    queue.add(new IntOpenHashSet()); 
                  for (ObjectIterator<LeavesSection> objectIterator = int2ObjectOpenHashMap.values().iterator(); objectIterator.hasNext(); ) {
                    LeavesSection section = objectIterator.next();
                    if (section.isSkippable())
                      continue; 
                    for (int k = 0; k < 4096; k++) {
                      int block = section.getBlock(k);
                      if (section.isLog(block)) {
                        queue.get(0).add(section.getIndex() << 12 | k);
                      } else if (section.isLeaf(block)) {
                        int x = getX(k);
                        int z = getZ(k);
                        sides[0] = sides[0] | getSideMask((x == 0), (x == 15), (z == 0), (z == 15));
                      } 
                    } 
                  } 
                  for (int i = 1; i < 7; i++) {
                    IntSet set = queue.get(i - 1);
                    IntSet newSet = queue.get(i);
                    IntIterator iterator = set.iterator();
                    while (iterator.hasNext()) {
                      int posChunk = iterator.nextInt();
                      int x = getX(posChunk);
                      int y = getY(posChunk);
                      int z = getZ(posChunk);
                      for (int[] direction : DIRECTIONS) {
                        int nx = x + direction[0];
                        int nyChunk = y + direction[1];
                        int nz = z + direction[2];
                        if (nx >= 0 && nx <= 15 && nz >= 0 && nz <= 15 && nyChunk >= 0 && nyChunk <= 255) {
                          LeavesSection section = (LeavesSection)int2ObjectOpenHashMap.get(nyChunk >> 4);
                          if (section != null && !section.isSkippable()) {
                            int posSection = getIndex(nx, nyChunk & 0xF, nz);
                            int block = section.getBlock(posSection);
                            if (section.isLeaf(block)) {
                              int oldDistance = section.getDistance(block);
                              if (oldDistance > i) {
                                section.setDistance(posSection, block, i);
                                newSet.add(getIndex(nx, nyChunk, nz));
                              } 
                            } 
                          } 
                        } 
                      } 
                    } 
                  } 
                  return sections.updateTyped(sectionFinder, section -> ((LeavesSection)sectionMap.get(((Dynamic)section.get(DSL.remainderFinder())).get("Y").asInt(0))).write(section));
                });
            if (sides[0] != 0)
              newLevel = newLevel.update(DSL.remainderFinder(), tag -> {
                    Dynamic<?> upgradeData = (Dynamic)DataFixUtils.orElse(tag.get("UpgradeData").result(), tag.emptyMap());
                    return tag.set("UpgradeData", upgradeData.set("Sides", tag.createByte((byte)(upgradeData.get("Sides").asByte((byte)0) | sides[0]))));
                  }); 
            return newLevel;
          }));
  }
  
  public static abstract class Section {
    protected static final String BLOCK_STATES_TAG = "BlockStates";
    
    protected static final String NAME_TAG = "Name";
    
    protected static final String PROPERTIES_TAG = "Properties";
    
    private final Type<Pair<String, Dynamic<?>>> blockStateType = DSL.named(References.BLOCK_STATE.typeName(), DSL.remainderType());
    
    protected final OpticFinder<java.util.List<Pair<String, Dynamic<?>>>> paletteFinder = DSL.fieldFinder("Palette", (Type)DSL.list(this.blockStateType));
    
    protected final java.util.List<Dynamic<?>> palette;
    
    protected final int index;
    
    protected PackedBitStorage storage;
    
    public Section(Typed<?> section, Schema inputSchema) {
      if (!Objects.equals(inputSchema.getType(References.BLOCK_STATE), this.blockStateType))
        throw new IllegalStateException("Block state type is not what was expected."); 
      Optional<java.util.List<Pair<String, Dynamic<?>>>> typedPalette = section.getOptional(this.paletteFinder);
      this.palette = (java.util.List<Dynamic<?>>)typedPalette.map(p -> p.stream().map(Pair::getSecond).collect(Collectors.toList())).orElse(ImmutableList.of());
      Dynamic<?> tag = (Dynamic)section.get(DSL.remainderFinder());
      this.index = tag.get("Y").asInt(0);
      readStorage(tag);
    }
    
    protected void readStorage(Dynamic<?> tag) {
      if (skippable()) {
        this.storage = null;
      } else {
        long[] states = tag.get("BlockStates").asLongStream().toArray();
        int size = Math.max(4, DataFixUtils.ceillog2(this.palette.size()));
        this.storage = new PackedBitStorage(size, 4096, states);
      } 
    }
    
    public Typed<?> write(Typed<?> section) {
      if (isSkippable())
        return section; 
      return 
        section.update(DSL.remainderFinder(), tag -> tag.set("BlockStates", tag.createLongList(Arrays.stream(this.storage.getRaw()))))
        .set(this.paletteFinder, this.palette.stream().map(b -> Pair.of(References.BLOCK_STATE.typeName(), b)).collect(Collectors.toList()));
    }
    
    public boolean isSkippable() {
      return (this.storage == null);
    }
    
    public int getBlock(int pos) {
      return this.storage.get(pos);
    }
    
    protected static int getStateId(String blockName, boolean persistent, int distance) {
      return LeavesFix.LEAVES.get(blockName) << 5 | (persistent ? 16 : 0) | distance;
    }
    
    public int getIndex() {
      return this.index;
    }
    
    protected abstract boolean skippable();
  }
  
  public static final class LeavesSection extends Section {
    private static final String PERSISTENT = "persistent";
    
    private static final String DECAYABLE = "decayable";
    
    private static final String DISTANCE = "distance";
    
    private IntSet leaveIds;
    
    private IntSet logIds;
    
    private Int2IntMap stateToIdMap;
    
    public LeavesSection(Typed<?> section, Schema inputSchema) {
      super(section, inputSchema);
    }
    
    protected boolean skippable() {
      this.leaveIds = new IntOpenHashSet();
      this.logIds = new IntOpenHashSet();
      this.stateToIdMap = new Int2IntOpenHashMap();
      for (int i = 0; i < this.palette.size(); i++) {
        Dynamic<?> paletteTag = this.palette.get(i);
        String blockName = paletteTag.get("Name").asString("");
        if (LeavesFix.LEAVES.containsKey(blockName)) {
          boolean persistent = Objects.equals(paletteTag.get("Properties").get("decayable").asString(""), "false");
          this.leaveIds.add(i);
          this.stateToIdMap.put(getStateId(blockName, persistent, 7), i);
          this.palette.set(i, makeLeafTag(paletteTag, blockName, persistent, 7));
        } 
        if (LeavesFix.LOGS.contains(blockName))
          this.logIds.add(i); 
      } 
      return (this.leaveIds.isEmpty() && this.logIds.isEmpty());
    }
    
    private Dynamic<?> makeLeafTag(Dynamic<?> input, String blockName, boolean persistent, int distance) {
      Dynamic<?> properties = input.emptyMap();
      properties = properties.set("persistent", properties.createString(persistent ? "true" : "false"));
      properties = properties.set("distance", properties.createString(Integer.toString(distance)));
      Dynamic<?> tag = input.emptyMap();
      tag = tag.set("Properties", properties);
      tag = tag.set("Name", tag.createString(blockName));
      return tag;
    }
    
    public boolean isLog(int block) {
      return this.logIds.contains(block);
    }
    
    public boolean isLeaf(int block) {
      return this.leaveIds.contains(block);
    }
    
    private int getDistance(int block) {
      if (isLog(block))
        return 0; 
      return Integer.parseInt(this.palette.get(block).get("Properties").get("distance").asString(""));
    }
    
    private void setDistance(int pos, int block, int distance) {
      Dynamic<?> baseTag = this.palette.get(block);
      String blockName = baseTag.get("Name").asString("");
      boolean persistent = Objects.equals(baseTag.get("Properties").get("persistent").asString(""), "true");
      int stateId = getStateId(blockName, persistent, distance);
      if (!this.stateToIdMap.containsKey(stateId)) {
        int i = this.palette.size();
        this.leaveIds.add(i);
        this.stateToIdMap.put(stateId, i);
        this.palette.add(makeLeafTag(baseTag, blockName, persistent, distance));
      } 
      int id = this.stateToIdMap.get(stateId);
      if (1 << this.storage.getBits() <= id) {
        PackedBitStorage newStorage = new PackedBitStorage(this.storage.getBits() + 1, 4096);
        for (int i = 0; i < 4096; i++)
          newStorage.set(i, this.storage.get(i)); 
        this.storage = newStorage;
      } 
      this.storage.set(pos, id);
    }
  }
  
  public static int getIndex(int x, int y, int z) {
    return y << 8 | z << 4 | x;
  }
  
  private int getX(int index) {
    return index & 0xF;
  }
  
  private int getY(int index) {
    return index >> 8 & 0xFF;
  }
  
  private int getZ(int index) {
    return index >> 4 & 0xF;
  }
  
  public static int getSideMask(boolean west, boolean east, boolean north, boolean south) {
    int s = 0;
    if (north) {
      if (east) {
        s |= 0x2;
      } else if (west) {
        s |= 0x80;
      } else {
        s |= 0x1;
      } 
    } else if (south) {
      if (west) {
        s |= 0x20;
      } else if (east) {
        s |= 0x8;
      } else {
        s |= 0x10;
      } 
    } else if (east) {
      s |= 0x4;
    } else if (west) {
      s |= 0x40;
    } 
    return s;
  }
}
