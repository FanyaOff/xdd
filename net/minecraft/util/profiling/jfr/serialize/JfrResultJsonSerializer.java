package net.minecraft.util.profiling.jfr.serialize;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.LongSerializationPolicy;
import com.mojang.datafixers.util.Pair;
import java.time.Duration;
import java.util.DoubleSummaryStatistics;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import java.util.stream.Collectors;
import java.util.stream.DoubleStream;
import java.util.stream.IntStream;
import net.minecraft.util.Util;
import net.minecraft.util.profiling.jfr.Percentiles;
import net.minecraft.util.profiling.jfr.parse.JfrStatsResult;
import net.minecraft.util.profiling.jfr.stats.ChunkGenStat;
import net.minecraft.util.profiling.jfr.stats.ChunkIdentification;
import net.minecraft.util.profiling.jfr.stats.CpuLoadStat;
import net.minecraft.util.profiling.jfr.stats.FileIOStat;
import net.minecraft.util.profiling.jfr.stats.FpsStat;
import net.minecraft.util.profiling.jfr.stats.GcHeapStat;
import net.minecraft.util.profiling.jfr.stats.IoSummary;
import net.minecraft.util.profiling.jfr.stats.PacketIdentification;
import net.minecraft.util.profiling.jfr.stats.StructureGenStat;
import net.minecraft.util.profiling.jfr.stats.ThreadAllocationStat;
import net.minecraft.util.profiling.jfr.stats.TickTimeStat;
import net.minecraft.util.profiling.jfr.stats.TimedStatSummary;
import net.minecraft.world.level.chunk.status.ChunkStatus;

public class JfrResultJsonSerializer {
  private static final String BYTES_PER_SECOND = "bytesPerSecond";
  
  private static final String COUNT = "count";
  
  private static final String DURATION_NANOS_TOTAL = "durationNanosTotal";
  
  private static final String TOTAL_BYTES = "totalBytes";
  
  private static final String COUNT_PER_SECOND = "countPerSecond";
  
  private final Gson gson = new GsonBuilder()
    .setPrettyPrinting()
    .setLongSerializationPolicy(LongSerializationPolicy.DEFAULT)
    .create();
  
  private static void serializePacketId(PacketIdentification identifier, JsonObject output) {
    output.addProperty("protocolId", identifier.protocolId());
    output.addProperty("packetId", identifier.packetId());
  }
  
  private static void serializeChunkId(ChunkIdentification identifier, JsonObject output) {
    output.addProperty("level", identifier.level());
    output.addProperty("dimension", identifier.dimension());
    output.addProperty("x", Integer.valueOf(identifier.x()));
    output.addProperty("z", Integer.valueOf(identifier.z()));
  }
  
  public String format(JfrStatsResult jfrStats) {
    JsonObject root = new JsonObject();
    root.addProperty("startedEpoch", Long.valueOf(jfrStats.recordingStarted().toEpochMilli()));
    root.addProperty("endedEpoch", Long.valueOf(jfrStats.recordingEnded().toEpochMilli()));
    root.addProperty("durationMs", Long.valueOf(jfrStats.recordingDuration().toMillis()));
    Duration worldCreationDuration = jfrStats.worldCreationDuration();
    if (worldCreationDuration != null)
      root.addProperty("worldGenDurationMs", Long.valueOf(worldCreationDuration.toMillis())); 
    root.add("heap", heap(jfrStats.heapSummary()));
    root.add("cpuPercent", cpu(jfrStats.cpuLoadStats()));
    root.add("network", network(jfrStats));
    root.add("fileIO", fileIO(jfrStats));
    root.add("fps", fps(jfrStats.fps()));
    root.add("serverTick", serverTicks(jfrStats.serverTickTimes()));
    root.add("threadAllocation", threadAllocations(jfrStats.threadAllocationSummary()));
    root.add("chunkGen", chunkGen(jfrStats.chunkGenSummary()));
    root.add("structureGen", structureGen(jfrStats.structureGenStats()));
    return this.gson.toJson((JsonElement)root);
  }
  
  private JsonElement heap(GcHeapStat.Summary heapSummary) {
    JsonObject json = new JsonObject();
    json.addProperty("allocationRateBytesPerSecond", Double.valueOf(heapSummary.allocationRateBytesPerSecond()));
    json.addProperty("gcCount", Integer.valueOf(heapSummary.totalGCs()));
    json.addProperty("gcOverHeadPercent", Float.valueOf(heapSummary.gcOverHead()));
    json.addProperty("gcTotalDurationMs", Long.valueOf(heapSummary.gcTotalDuration().toMillis()));
    return (JsonElement)json;
  }
  
  private JsonElement structureGen(List<StructureGenStat> structureGenStats) {
    JsonObject root = new JsonObject();
    Optional<TimedStatSummary<StructureGenStat>> optionalSummary = TimedStatSummary.summary(structureGenStats);
    if (optionalSummary.isEmpty())
      return (JsonElement)root; 
    TimedStatSummary<StructureGenStat> summary = optionalSummary.get();
    JsonArray structureJsonArray = new JsonArray();
    root.add("structure", (JsonElement)structureJsonArray);
    ((Map)structureGenStats.stream()
      .collect(Collectors.groupingBy(StructureGenStat::structureName)))
      .forEach((structureName, timedStat) -> {
          Optional<TimedStatSummary<StructureGenStat>> optionalStatSummary = TimedStatSummary.summary(timedStat);
          if (optionalStatSummary.isEmpty())
            return; 
          TimedStatSummary<StructureGenStat> statSummary = optionalStatSummary.get();
          JsonObject structureJson = new JsonObject();
          structureJsonArray.add((JsonElement)structureJson);
          structureJson.addProperty("name", structureName);
          structureJson.addProperty("count", Integer.valueOf(statSummary.count()));
          structureJson.addProperty("durationNanosTotal", Long.valueOf(statSummary.totalDuration().toNanos()));
          structureJson.addProperty("durationNanosAvg", Long.valueOf(statSummary.totalDuration().toNanos() / (long)statSummary.count()));
          JsonObject percentiles = Util.<JsonObject>make(new JsonObject(), self -> structureJson.add("durationNanosPercentiles", (JsonElement)self));
          statSummary.percentilesNanos().forEach((percentile, v) -> percentiles.addProperty("p" + percentile, v));
          Function<StructureGenStat, JsonElement> structureGenStatJsonGenerator = structureGen -> {
              JsonObject result = new JsonObject();
              result.addProperty("durationNanos", Long.valueOf(structureGen.duration().toNanos()));
              result.addProperty("chunkPosX", Integer.valueOf(structureGen.chunkPos().x()));
              result.addProperty("chunkPosZ", Integer.valueOf(structureGen.chunkPos().z()));
              result.addProperty("structureName", structureGen.structureName());
              result.addProperty("level", structureGen.level());
              result.addProperty("success", Boolean.valueOf(structureGen.success()));
              return result;
            };
          root.add("fastest", structureGenStatJsonGenerator.apply(summary.fastest()));
          root.add("slowest", structureGenStatJsonGenerator.apply(summary.slowest()));
          root.add("secondSlowest", (summary.secondSlowest() != null) ? 
              structureGenStatJsonGenerator.apply(summary.secondSlowest()) : 
              (JsonElement)JsonNull.INSTANCE);
        });
    return (JsonElement)root;
  }
  
  private JsonElement chunkGen(List<Pair<ChunkStatus, TimedStatSummary<ChunkGenStat>>> chunkGenSummary) {
    JsonObject json = new JsonObject();
    if (chunkGenSummary.isEmpty())
      return (JsonElement)json; 
    json.addProperty("durationNanosTotal", Double.valueOf(chunkGenSummary.stream().mapToDouble(it -> (double)((TimedStatSummary)it.getSecond()).totalDuration().toNanos()).sum()));
    JsonArray chunkJsonArray = Util.<JsonArray>make(new JsonArray(), self -> json.add("status", (JsonElement)self));
    for (Pair<ChunkStatus, TimedStatSummary<ChunkGenStat>> summaryByStatus : chunkGenSummary) {
      TimedStatSummary<ChunkGenStat> chunkStat = (TimedStatSummary<ChunkGenStat>)summaryByStatus.getSecond();
      Objects.requireNonNull(chunkJsonArray);
      JsonObject chunkStatusJson = Util.<JsonObject>make(new JsonObject(), chunkJsonArray::add);
      chunkStatusJson.addProperty("state", ((ChunkStatus)summaryByStatus.getFirst()).toString());
      chunkStatusJson.addProperty("count", Integer.valueOf(chunkStat.count()));
      chunkStatusJson.addProperty("durationNanosTotal", Long.valueOf(chunkStat.totalDuration().toNanos()));
      chunkStatusJson.addProperty("durationNanosAvg", Long.valueOf(chunkStat.totalDuration().toNanos() / (long)chunkStat.count()));
      JsonObject percentiles = Util.<JsonObject>make(new JsonObject(), self -> chunkStatusJson.add("durationNanosPercentiles", (JsonElement)self));
      chunkStat.percentilesNanos().forEach((percentile, value) -> percentiles.addProperty("p" + percentile, value));
      Function<ChunkGenStat, JsonElement> chunkGenStatJsonGenerator = chunk -> {
          JsonObject chunkGenStatJson = new JsonObject();
          chunkGenStatJson.addProperty("durationNanos", Long.valueOf(chunk.duration().toNanos()));
          chunkGenStatJson.addProperty("level", chunk.level());
          chunkGenStatJson.addProperty("chunkPosX", Integer.valueOf(chunk.chunkPos().x()));
          chunkGenStatJson.addProperty("chunkPosZ", Integer.valueOf(chunk.chunkPos().z()));
          chunkGenStatJson.addProperty("worldPosX", Integer.valueOf(chunk.worldPos().x()));
          chunkGenStatJson.addProperty("worldPosZ", Integer.valueOf(chunk.worldPos().z()));
          return chunkGenStatJson;
        };
      chunkStatusJson.add("fastest", chunkGenStatJsonGenerator.apply(chunkStat.fastest()));
      chunkStatusJson.add("slowest", chunkGenStatJsonGenerator.apply(chunkStat.slowest()));
      chunkStatusJson.add("secondSlowest", (chunkStat.secondSlowest() != null) ? 
          chunkGenStatJsonGenerator.apply(chunkStat.secondSlowest()) : 
          (JsonElement)JsonNull.INSTANCE);
    } 
    return (JsonElement)json;
  }
  
  private JsonElement threadAllocations(ThreadAllocationStat.Summary threadAllocationSummary) {
    JsonArray threads = new JsonArray();
    threadAllocationSummary.allocationsPerSecondByThread().forEach((threadName, bytesPerSecond) -> 
        threads.add((JsonElement)Util.make(new JsonObject(), json -> {
              json.addProperty("thread", threadName);
              json.addProperty("bytesPerSecond", bytesPerSecond);
            })));
    return (JsonElement)threads;
  }
  
  private JsonElement serverTicks(List<TickTimeStat> tickTimeStats) {
    if (tickTimeStats.isEmpty())
      return (JsonElement)JsonNull.INSTANCE; 
    JsonObject json = new JsonObject();
    double[] tickTimesMs = tickTimeStats.stream().mapToDouble(tickTimeStat -> (double)tickTimeStat.currentAverage().toNanos() / 1000000.0D).toArray();
    DoubleSummaryStatistics summary = DoubleStream.of(tickTimesMs).summaryStatistics();
    json.addProperty("minMs", Double.valueOf(summary.getMin()));
    json.addProperty("averageMs", Double.valueOf(summary.getAverage()));
    json.addProperty("maxMs", Double.valueOf(summary.getMax()));
    Map<Integer, Double> percentiles = Percentiles.evaluate(tickTimesMs);
    percentiles.forEach((percentile, value) -> json.addProperty("p" + percentile, value));
    return (JsonElement)json;
  }
  
  private JsonElement fps(List<FpsStat> fpsStats) {
    if (fpsStats.isEmpty())
      return (JsonElement)JsonNull.INSTANCE; 
    JsonObject json = new JsonObject();
    int[] fps = fpsStats.stream().mapToInt(FpsStat::fps).toArray();
    IntSummaryStatistics summary = IntStream.of(fps).summaryStatistics();
    json.addProperty("minFPS", Integer.valueOf(summary.getMin()));
    json.addProperty("averageFPS", Double.valueOf(summary.getAverage()));
    json.addProperty("maxFPS", Integer.valueOf(summary.getMax()));
    Map<Integer, Double> percentiles = Percentiles.evaluate(fps);
    percentiles.forEach((percentile, value) -> json.addProperty("p" + percentile, value));
    return (JsonElement)json;
  }
  
  private JsonElement fileIO(JfrStatsResult jfrStats) {
    JsonObject json = new JsonObject();
    json.add("write", fileIoSummary(jfrStats.fileWrites()));
    json.add("read", fileIoSummary(jfrStats.fileReads()));
    json.add("chunksRead", ioSummary(jfrStats.readChunks(), JfrResultJsonSerializer::serializeChunkId));
    json.add("chunksWritten", ioSummary(jfrStats.writtenChunks(), JfrResultJsonSerializer::serializeChunkId));
    return (JsonElement)json;
  }
  
  private JsonElement fileIoSummary(FileIOStat.Summary io) {
    JsonObject json = new JsonObject();
    json.addProperty("totalBytes", Long.valueOf(io.totalBytes()));
    json.addProperty("count", Long.valueOf(io.counts()));
    json.addProperty("bytesPerSecond", Double.valueOf(io.bytesPerSecond()));
    json.addProperty("countPerSecond", Double.valueOf(io.countsPerSecond()));
    JsonArray topContributors = new JsonArray();
    json.add("topContributors", (JsonElement)topContributors);
    io.topTenContributorsByTotalBytes().forEach(contributor -> {
          JsonObject contributorJson = new JsonObject();
          topContributors.add((JsonElement)contributorJson);
          contributorJson.addProperty("path", (String)contributor.getFirst());
          contributorJson.addProperty("totalBytes", (Number)contributor.getSecond());
        });
    return (JsonElement)json;
  }
  
  private JsonElement network(JfrStatsResult jfrStats) {
    JsonObject json = new JsonObject();
    json.add("sent", ioSummary(jfrStats.sentPacketsSummary(), JfrResultJsonSerializer::serializePacketId));
    json.add("received", ioSummary(jfrStats.receivedPacketsSummary(), JfrResultJsonSerializer::serializePacketId));
    return (JsonElement)json;
  }
  
  private <T> JsonElement ioSummary(IoSummary<T> summary, BiConsumer<T, JsonObject> elementWriter) {
    JsonObject json = new JsonObject();
    json.addProperty("totalBytes", Long.valueOf(summary.getTotalSize()));
    json.addProperty("count", Long.valueOf(summary.getTotalCount()));
    json.addProperty("bytesPerSecond", Double.valueOf(summary.getSizePerSecond()));
    json.addProperty("countPerSecond", Double.valueOf(summary.getCountsPerSecond()));
    JsonArray topContributors = new JsonArray();
    json.add("topContributors", (JsonElement)topContributors);
    summary.largestSizeContributors().forEach(contributor -> {
          JsonObject contributorJson = new JsonObject();
          topContributors.add((JsonElement)contributorJson);
          T identifier = contributor.getFirst();
          IoSummary.CountAndSize countAndSize = (IoSummary.CountAndSize)contributor.getSecond();
          elementWriter.accept(identifier, contributorJson);
          contributorJson.addProperty("totalBytes", Long.valueOf(countAndSize.totalSize()));
          contributorJson.addProperty("count", Long.valueOf(countAndSize.totalCount()));
          contributorJson.addProperty("averageSize", Float.valueOf(countAndSize.averageSize()));
        });
    return (JsonElement)json;
  }
  
  private JsonElement cpu(List<CpuLoadStat> cpuStats) {
    JsonObject json = new JsonObject();
    BiFunction<List<CpuLoadStat>, ToDoubleFunction<CpuLoadStat>, JsonObject> transformer = (cpuLoadStats, extractor) -> {
        JsonObject jsonGroup = new JsonObject();
        DoubleSummaryStatistics stats = cpuLoadStats.stream().mapToDouble(extractor).summaryStatistics();
        jsonGroup.addProperty("min", Double.valueOf(stats.getMin()));
        jsonGroup.addProperty("average", Double.valueOf(stats.getAverage()));
        jsonGroup.addProperty("max", Double.valueOf(stats.getMax()));
        return jsonGroup;
      };
    json.add("jvm", (JsonElement)transformer.apply(cpuStats, CpuLoadStat::jvm));
    json.add("userJvm", (JsonElement)transformer.apply(cpuStats, CpuLoadStat::userJvm));
    json.add("system", (JsonElement)transformer.apply(cpuStats, CpuLoadStat::system));
    return (JsonElement)json;
  }
}
