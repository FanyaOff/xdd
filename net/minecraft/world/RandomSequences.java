package net.minecraft.world;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function4;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

public class RandomSequences extends SavedData {
  public static final Codec<RandomSequences> CODEC = RecordCodecBuilder.create(i -> i.group((App)
        Codec.INT.fieldOf("salt").forGetter(RandomSequences::salt), (App)
        Codec.BOOL.optionalFieldOf("include_world_seed", Boolean.valueOf(true)).forGetter(RandomSequences::includeWorldSeed), (App)
        Codec.BOOL.optionalFieldOf("include_sequence_id", Boolean.valueOf(true)).forGetter(RandomSequences::includeSequenceId), 
        (App)Codec.unboundedMap(Identifier.CODEC, RandomSequence.CODEC).fieldOf("sequences").forGetter(rs -> rs.sequences))
      .apply((Applicative)i, RandomSequences::new));
  
  public static final SavedDataType<RandomSequences> TYPE = new SavedDataType<>(
      Identifier.withDefaultNamespace("random_sequences"), RandomSequences::new, CODEC, DataFixTypes.SAVED_DATA_RANDOM_SEQUENCES);
  
  private int salt;
  
  private boolean includeWorldSeed = true;
  
  private boolean includeSequenceId = true;
  
  private final Map<Identifier, RandomSequence> sequences = new Object2ObjectOpenHashMap();
  
  private RandomSequences(int salt, boolean includeWorldSeed, boolean includeSequenceId, Map<Identifier, RandomSequence> sequences) {
    this.salt = salt;
    this.includeWorldSeed = includeWorldSeed;
    this.includeSequenceId = includeSequenceId;
    this.sequences.putAll(sequences);
  }
  
  private class DirtyMarkingRandomSource implements RandomSource {
    private final RandomSource random;
    
    private DirtyMarkingRandomSource(RandomSource random) {
      this.random = random;
    }
    
    public RandomSource fork() {
      RandomSequences.this.setDirty();
      return this.random.fork();
    }
    
    public PositionalRandomFactory forkPositional() {
      RandomSequences.this.setDirty();
      return this.random.forkPositional();
    }
    
    public void setSeed(long seed) {
      RandomSequences.this.setDirty();
      this.random.setSeed(seed);
    }
    
    public int nextInt() {
      RandomSequences.this.setDirty();
      return this.random.nextInt();
    }
    
    public int nextInt(int bound) {
      RandomSequences.this.setDirty();
      return this.random.nextInt(bound);
    }
    
    public long nextLong() {
      RandomSequences.this.setDirty();
      return this.random.nextLong();
    }
    
    public boolean nextBoolean() {
      RandomSequences.this.setDirty();
      return this.random.nextBoolean();
    }
    
    public float nextFloat() {
      RandomSequences.this.setDirty();
      return this.random.nextFloat();
    }
    
    public double nextDouble() {
      RandomSequences.this.setDirty();
      return this.random.nextDouble();
    }
    
    public double nextGaussian() {
      RandomSequences.this.setDirty();
      return this.random.nextGaussian();
    }
    
    public boolean equals(Object obj) {
      if (this == obj)
        return true; 
      if (obj instanceof DirtyMarkingRandomSource) {
        DirtyMarkingRandomSource other = (DirtyMarkingRandomSource)obj;
        return this.random.equals(other.random);
      } 
      return false;
    }
    
    public int hashCode() {
      return Objects.hashCode(this.random);
    }
  }
  
  public RandomSource get(Identifier key, long worldSeed) {
    RandomSource random = this.sequences.computeIfAbsent(key, rl -> createSequence(rl, worldSeed)).random();
    return new DirtyMarkingRandomSource(random);
  }
  
  private RandomSequence createSequence(Identifier key, long worldSeed) {
    return createSequence(key, worldSeed, this.salt, this.includeWorldSeed, this.includeSequenceId);
  }
  
  private RandomSequence createSequence(Identifier key, long worldSeed, int salt, boolean includeWorldSeed, boolean includeSequenceId) {
    long seed = (includeWorldSeed ? worldSeed : 0L) ^ (long)salt;
    return new RandomSequence(seed, includeSequenceId ? Optional.<Identifier>of(key) : Optional.<Identifier>empty());
  }
  
  public void forAllSequences(BiConsumer<Identifier, RandomSequence> consumer) {
    this.sequences.forEach(consumer);
  }
  
  public void setSeedDefaults(int salt, boolean includeWorldSeed, boolean includeSequenceId) {
    this.salt = salt;
    this.includeWorldSeed = includeWorldSeed;
    this.includeSequenceId = includeSequenceId;
  }
  
  public int clear() {
    int count = this.sequences.size();
    this.sequences.clear();
    return count;
  }
  
  public void reset(Identifier id, long worldSeed) {
    this.sequences.put(id, createSequence(id, worldSeed));
  }
  
  public void reset(Identifier id, long worldSeed, int salt, boolean includeWorldSeed, boolean includeSequenceId) {
    this.sequences.put(id, createSequence(id, worldSeed, salt, includeWorldSeed, includeSequenceId));
  }
  
  private int salt() {
    return this.salt;
  }
  
  private boolean includeWorldSeed() {
    return this.includeWorldSeed;
  }
  
  private boolean includeSequenceId() {
    return this.includeSequenceId;
  }
  
  public RandomSequences() {}
}
