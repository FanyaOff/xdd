package net.minecraft.util.profiling.jfr;

import com.mojang.logging.LogUtils;
import java.net.SocketAddress;
import java.nio.file.Path;
import jdk.jfr.FlightRecorder;
import net.minecraft.core.Holder;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.protocol.PacketType;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.profiling.jfr.callback.ProfiledDuration;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.storage.RegionFileVersion;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.slf4j.Logger;

public interface JvmProfiler {
  public static final JvmProfiler INSTANCE = (Runtime.class.getModule().getLayer().findModule("jdk.jfr").isPresent() && FlightRecorder.isAvailable()) ? JfrProfiler.getInstance() : new NoOpProfiler();
  
  boolean start(Environment paramEnvironment);
  
  Path stop();
  
  boolean isRunning();
  
  boolean isAvailable();
  
  void onServerTick(float paramFloat);
  
  void onClientTick(int paramInt);
  
  void onPacketReceived(ConnectionProtocol paramConnectionProtocol, PacketType<?> paramPacketType, SocketAddress paramSocketAddress, int paramInt);
  
  void onPacketSent(ConnectionProtocol paramConnectionProtocol, PacketType<?> paramPacketType, SocketAddress paramSocketAddress, int paramInt);
  
  void onRegionFileRead(RegionStorageInfo paramRegionStorageInfo, ChunkPos paramChunkPos, RegionFileVersion paramRegionFileVersion, int paramInt);
  
  void onRegionFileWrite(RegionStorageInfo paramRegionStorageInfo, ChunkPos paramChunkPos, RegionFileVersion paramRegionFileVersion, int paramInt);
  
  ProfiledDuration onWorldLoadedStarted();
  
  ProfiledDuration onChunkGenerate(ChunkPos paramChunkPos, ResourceKey<Level> paramResourceKey, String paramString);
  
  ProfiledDuration onStructureGenerate(ChunkPos paramChunkPos, ResourceKey<Level> paramResourceKey, Holder<Structure> paramHolder);
  
  public static class NoOpProfiler implements JvmProfiler {
    private static final Logger LOGGER = LogUtils.getLogger();
    
    private static final ProfiledDuration NO_OP_COMMIT = ignored -> {
      
      };
    
    public boolean start(Environment environment) {
      LOGGER.warn("Attempted to start Flight Recorder, but it's not supported on this JVM");
      return false;
    }
    
    public Path stop() {
      throw new IllegalStateException("Attempted to stop Flight Recorder, but it's not supported on this JVM");
    }
    
    public boolean isRunning() {
      return false;
    }
    
    public boolean isAvailable() {
      return false;
    }
    
    public void onPacketReceived(ConnectionProtocol protocol, PacketType<?> packetId, SocketAddress remoteAddress, int readableBytes) {}
    
    public void onPacketSent(ConnectionProtocol protocol, PacketType<?> packetId, SocketAddress remoteAddress, int writtenBytes) {}
    
    public void onRegionFileRead(RegionStorageInfo info, ChunkPos pos, RegionFileVersion version, int readBytes) {}
    
    public void onRegionFileWrite(RegionStorageInfo info, ChunkPos pos, RegionFileVersion version, int writtenBytes) {}
    
    public void onServerTick(float averageTickTime) {}
    
    public void onClientTick(int fps) {}
    
    public ProfiledDuration onWorldLoadedStarted() {
      return NO_OP_COMMIT;
    }
    
    public ProfiledDuration onChunkGenerate(ChunkPos pos, ResourceKey<Level> dimension, String name) {
      return null;
    }
    
    public ProfiledDuration onStructureGenerate(ChunkPos sourceChunkPos, ResourceKey<Level> dimension, Holder<Structure> structure) {
      return NO_OP_COMMIT;
    }
  }
}
