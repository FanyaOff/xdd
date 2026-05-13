package net.minecraft.world.level;

import com.mojang.logging.LogUtils;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityProcessor;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

public abstract class BaseSpawner {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  public static final String SPAWN_DATA_TAG = "SpawnData";
  
  private static final int EVENT_SPAWN = 1;
  
  private static final int DEFAULT_SPAWN_DELAY = 20;
  
  private static final int DEFAULT_MIN_SPAWN_DELAY = 200;
  
  private static final int DEFAULT_MAX_SPAWN_DELAY = 800;
  
  private static final int DEFAULT_SPAWN_COUNT = 4;
  
  private static final int DEFAULT_MAX_NEARBY_ENTITIES = 6;
  
  private static final int DEFAULT_REQUIRED_PLAYER_RANGE = 16;
  
  private static final int DEFAULT_SPAWN_RANGE = 4;
  
  private int spawnDelay = 20;
  
  private WeightedList<SpawnData> spawnPotentials = WeightedList.of();
  
  private SpawnData nextSpawnData;
  
  private double spin;
  
  private double oSpin;
  
  private int minSpawnDelay = 200;
  
  private int maxSpawnDelay = 800;
  
  private int spawnCount = 4;
  
  private Entity displayEntity;
  
  private int maxNearbyEntities = 6;
  
  private int requiredPlayerRange = 16;
  
  private int spawnRange = 4;
  
  public void setEntityId(EntityType<?> type, Level level, RandomSource random, BlockPos pos) {
    getOrCreateNextSpawnData(level, random, pos).getEntityToSpawn().putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(type).toString());
  }
  
  private boolean isNearPlayer(Level level, BlockPos pos) {
    return level.hasNearbyAlivePlayer((double)pos.getX() + 0.5D, (double)pos.getY() + 0.5D, (double)pos.getZ() + 0.5D, (double)this.requiredPlayerRange);
  }
  
  public void clientTick(Level level, BlockPos pos) {
    if (!isNearPlayer(level, pos)) {
      this.oSpin = this.spin;
    } else if (this.displayEntity != null) {
      RandomSource random = level.getRandom();
      double xP = (double)pos.getX() + random.nextDouble();
      double yP = (double)pos.getY() + random.nextDouble();
      double zP = (double)pos.getZ() + random.nextDouble();
      level.addParticle(ParticleTypes.SMOKE, xP, yP, zP, 0.0D, 0.0D, 0.0D);
      level.addParticle(ParticleTypes.FLAME, xP, yP, zP, 0.0D, 0.0D, 0.0D);
      if (this.spawnDelay > 0)
        this.spawnDelay--; 
      this.oSpin = this.spin;
      this.spin = (this.spin + (double)(1000.0F / ((float)this.spawnDelay + 200.0F))) % 360.0D;
    } 
  }
  
  public void serverTick(ServerLevel level, BlockPos pos) {
    assert false : "Decompilation failed at line #90 -> offsets [0]";
    assert false : "Decompilation failed at line #91 -> offsets [16]";
    assert false : "Decompilation failed at line #94 -> offsets [17]";
    assert false : "Decompilation failed at line #95 -> offsets [25]";
    assert false : "Decompilation failed at line #98 -> offsets [31]";
    assert false : "Decompilation failed at line #99 -> offsets [38]";
    assert false : "Decompilation failed at line #100 -> offsets [48]";
    assert false : "Decompilation failed at line #103 -> offsets [49]";
    assert false : "Decompilation failed at line #105 -> offsets [51]";
    assert false : "Decompilation failed at line #106 -> offsets [57]";
    assert false : "Decompilation failed at line #107 -> offsets [67, 730]";
    assert false : "Decompilation failed at line #108 -> offsets [79, 708]";
    assert false : "Decompilation failed at line #109 -> offsets [97]";
    assert false : "Decompilation failed at line #110 -> offsets [113]";
    assert false : "Decompilation failed at line #111 -> offsets [120]";
    assert false : "Decompilation failed at line #112 -> offsets [128]";
    assert false : "Decompilation failed at line #113 -> offsets [139]";
    assert false : "Decompilation failed at line #116 -> offsets [140]";
    assert false : "Decompilation failed at line #122 -> offsets [169]";
    assert false : "Decompilation failed at line #123 -> offsets [207]";
    assert false : "Decompilation failed at line #126 -> offsets [210]";
    assert false : "Decompilation failed at line #127 -> offsets [217]";
    assert false : "Decompilation failed at line #128 -> offsets [228]";
    assert false : "Decompilation failed at line #129 -> offsets [260]";
    assert false : "Decompilation failed at line #132 -> offsets [263]";
    assert false : "Decompilation failed at line #133 -> offsets [276]";
    assert false : "Decompilation failed at line #134 -> offsets [292]";
    assert false : "Decompilation failed at line #136 -> offsets [295]";
    assert false : "Decompilation failed at line #137 -> offsets [298]";
    assert false : "Decompilation failed at line #138 -> offsets [327]";
    assert false : "Decompilation failed at line #142 -> offsets [330]";
    assert false : "Decompilation failed at line #146 -> offsets [348]";
    assert false : "Decompilation failed at line #147 -> offsets [353]";
    assert false : "Decompilation failed at line #148 -> offsets [364]";
    assert false : "Decompilation failed at line #151 -> offsets [365]";
    assert false : "Decompilation failed at line #152 -> offsets [438]";
    assert false : "Decompilation failed at line #153 -> offsets [447]";
    assert false : "Decompilation failed at line #154 -> offsets [458]";
    assert false : "Decompilation failed at line #157 -> offsets [459]";
    assert false : "Decompilation failed at line #158 -> offsets [491]";
    assert false : "Decompilation failed at line #159 -> offsets [506]";
    assert false : "Decompilation failed at line #160 -> offsets [534]";
    assert false : "Decompilation failed at line #162 -> offsets [537]";
    assert false : "Decompilation failed at line #163 -> offsets [551]";
    assert false : "Decompilation failed at line #166 -> offsets [554]";
    assert false : "Decompilation failed at line #167 -> offsets [589]";
    assert false : "Decompilation failed at line #168 -> offsets [594]";
    assert false : "Decompilation failed at line #171 -> offsets [617]";
    assert false : "Decompilation failed at line #174 -> offsets [637]";
    assert false : "Decompilation failed at line #175 -> offsets [646]";
    assert false : "Decompilation failed at line #176 -> offsets [657]";
    assert false : "Decompilation failed at line #179 -> offsets [658]";
    assert false : "Decompilation failed at line #180 -> offsets [667]";
    assert false : "Decompilation failed at line #181 -> offsets [678]";
    assert false : "Decompilation failed at line #182 -> offsets [693]";
    assert false : "Decompilation failed at line #184 -> offsets [698]";
    assert false : "Decompilation failed at line #185 -> offsets [134, 202, 255, 287, 322, 359, 453, 529, 546, 652, 700]";
    assert false : "Decompilation failed at line #188 -> offsets [736]";
    assert false : "Decompilation failed at line #189 -> offsets [740]";
    assert false : "Decompilation failed at line #191 -> offsets [746]";
  }
  
  private void delay(Level level, BlockPos pos) {
    RandomSource random = level.random;
    if (this.maxSpawnDelay <= this.minSpawnDelay) {
      this.spawnDelay = this.minSpawnDelay;
    } else {
      this.spawnDelay = this.minSpawnDelay + random.nextInt(this.maxSpawnDelay - this.minSpawnDelay);
    } 
    this.spawnPotentials.getRandom(random).ifPresent(entry -> setNextSpawnData(level, pos, entry));
    broadcastEvent(level, pos, 1);
  }
  
  public void load(Level level, BlockPos pos, ValueInput input) {
    this.spawnDelay = input.getShortOr("Delay", (short)20);
    input.<SpawnData>read("SpawnData", SpawnData.CODEC)
      .ifPresent(nextSpawnData -> setNextSpawnData(level, pos, nextSpawnData));
    this
      .spawnPotentials = input.<WeightedList<SpawnData>>read("SpawnPotentials", SpawnData.LIST_CODEC).orElseGet(() -> WeightedList.of((this.nextSpawnData != null) ? this.nextSpawnData : new SpawnData()));
    this.minSpawnDelay = input.getIntOr("MinSpawnDelay", 200);
    this.maxSpawnDelay = input.getIntOr("MaxSpawnDelay", 800);
    this.spawnCount = input.getIntOr("SpawnCount", 4);
    this.maxNearbyEntities = input.getIntOr("MaxNearbyEntities", 6);
    this.requiredPlayerRange = input.getIntOr("RequiredPlayerRange", 16);
    this.spawnRange = input.getIntOr("SpawnRange", 4);
    this.displayEntity = null;
  }
  
  public void save(ValueOutput output) {
    output.putShort("Delay", (short)this.spawnDelay);
    output.putShort("MinSpawnDelay", (short)this.minSpawnDelay);
    output.putShort("MaxSpawnDelay", (short)this.maxSpawnDelay);
    output.putShort("SpawnCount", (short)this.spawnCount);
    output.putShort("MaxNearbyEntities", (short)this.maxNearbyEntities);
    output.putShort("RequiredPlayerRange", (short)this.requiredPlayerRange);
    output.putShort("SpawnRange", (short)this.spawnRange);
    output.storeNullable("SpawnData", SpawnData.CODEC, this.nextSpawnData);
    output.store("SpawnPotentials", SpawnData.LIST_CODEC, this.spawnPotentials);
  }
  
  public Entity getOrCreateDisplayEntity(Level level, BlockPos pos) {
    if (this.displayEntity == null) {
      CompoundTag entityToSpawn = getOrCreateNextSpawnData(level, level.getRandom(), pos).getEntityToSpawn();
      if (entityToSpawn.getString("id").isEmpty())
        return null; 
      this.displayEntity = EntityType.loadEntityRecursive(entityToSpawn, level, EntitySpawnReason.SPAWNER, EntityProcessor.NOP);
      if (entityToSpawn.size() != 1 || this.displayEntity instanceof net.minecraft.world.entity.Mob);
    } 
    return this.displayEntity;
  }
  
  public boolean onEventTriggered(Level level, int id) {
    if (id == 1) {
      if (level.isClientSide())
        this.spawnDelay = this.minSpawnDelay; 
      return true;
    } 
    return false;
  }
  
  protected void setNextSpawnData(Level level, BlockPos pos, SpawnData nextSpawnData) {
    this.nextSpawnData = nextSpawnData;
  }
  
  private SpawnData getOrCreateNextSpawnData(Level level, RandomSource random, BlockPos pos) {
    if (this.nextSpawnData != null)
      return this.nextSpawnData; 
    setNextSpawnData(level, pos, this.spawnPotentials.getRandom(random).orElseGet(SpawnData::new));
    return this.nextSpawnData;
  }
  
  public double getSpin() {
    return this.spin;
  }
  
  public double getOSpin() {
    return this.oSpin;
  }
  
  public abstract void broadcastEvent(Level paramLevel, BlockPos paramBlockPos, int paramInt);
}
