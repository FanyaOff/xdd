package net.minecraft.util.debug;

import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundDebugBlockValuePacket;
import net.minecraft.network.protocol.game.ClientboundDebugChunkValuePacket;
import net.minecraft.network.protocol.game.ClientboundDebugEntityValuePacket;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;

public abstract class TrackingDebugSynchronizer<T> {
  protected final DebugSubscription<T> subscription;
  
  private final Set<UUID> subscribedPlayers = new ObjectOpenHashSet();
  
  public TrackingDebugSynchronizer(DebugSubscription<T> subscription) {
    this.subscription = subscription;
  }
  
  public final void tick(ServerLevel level) {
    for (ServerPlayer player : level.players()) {
      boolean wasSubscribed = this.subscribedPlayers.contains(player.getUUID());
      boolean isSubscribed = player.debugSubscriptions().contains(this.subscription);
      if (isSubscribed == wasSubscribed)
        continue; 
      if (isSubscribed) {
        addSubscriber(player);
        continue;
      } 
      this.subscribedPlayers.remove(player.getUUID());
    } 
    this.subscribedPlayers.removeIf(id -> (level.getPlayerByUUID(id) == null));
    if (!this.subscribedPlayers.isEmpty())
      pollAndSendUpdates(level); 
  }
  
  private void addSubscriber(ServerPlayer player) {
    this.subscribedPlayers.add(player.getUUID());
    player.getChunkTrackingView().forEach(chunkPos -> {
          if (!player.connection.chunkSender.isPending(chunkPos.pack()))
            startTrackingChunk(player, chunkPos); 
        });
    (player.level().getChunkSource()).chunkMap.forEachEntityTrackedBy(player, entity -> 
        startTrackingEntity(player, entity));
  }
  
  protected final void sendToPlayersTrackingChunk(ServerLevel level, ChunkPos trackedChunk, Packet<? super ClientGamePacketListener> packet) {
    ChunkMap chunkMap = (level.getChunkSource()).chunkMap;
    for (UUID playerId : this.subscribedPlayers) {
      Player player = level.getPlayerByUUID(playerId);
      if (player instanceof ServerPlayer) {
        ServerPlayer serverPlayer = (ServerPlayer)player;
        if (chunkMap.isChunkTracked(serverPlayer, trackedChunk.x(), trackedChunk.z()))
          serverPlayer.connection.send(packet); 
      } 
    } 
  }
  
  protected final void sendToPlayersTrackingEntity(ServerLevel level, Entity trackedEntity, Packet<? super ClientGamePacketListener> packet) {
    ChunkMap chunkMap = (level.getChunkSource()).chunkMap;
    chunkMap.sendToTrackingPlayersFiltered(trackedEntity, packet, player -> 

        
        this.subscribedPlayers.contains(player.getUUID()));
  }
  
  public final void startTrackingChunk(ServerPlayer player, ChunkPos chunkPos) {
    if (this.subscribedPlayers.contains(player.getUUID()))
      sendInitialChunk(player, chunkPos); 
  }
  
  public final void startTrackingEntity(ServerPlayer player, Entity entity) {
    if (this.subscribedPlayers.contains(player.getUUID()))
      sendInitialEntity(player, entity); 
  }
  
  protected void clear() {}
  
  protected void pollAndSendUpdates(ServerLevel level) {}
  
  protected void sendInitialChunk(ServerPlayer player, ChunkPos chunkPos) {}
  
  protected void sendInitialEntity(ServerPlayer player, Entity entity) {}
  
  public static class SourceSynchronizer<T> extends TrackingDebugSynchronizer<T> {
    private final Map<ChunkPos, TrackingDebugSynchronizer.ValueSource<T>> chunkSources = new HashMap<>();
    
    private final Map<BlockPos, TrackingDebugSynchronizer.ValueSource<T>> blockEntitySources = new HashMap<>();
    
    private final Map<UUID, TrackingDebugSynchronizer.ValueSource<T>> entitySources = new HashMap<>();
    
    public SourceSynchronizer(DebugSubscription<T> subscription) {
      super(subscription);
    }
    
    protected void clear() {
      this.chunkSources.clear();
      this.blockEntitySources.clear();
      this.entitySources.clear();
    }
    
    protected void pollAndSendUpdates(ServerLevel level) {
      for (Map.Entry<ChunkPos, TrackingDebugSynchronizer.ValueSource<T>> entry : this.chunkSources.entrySet()) {
        DebugSubscription.Update<T> update = entry.getValue().pollUpdate(this.subscription);
        if (update != null) {
          ChunkPos chunkPos = entry.getKey();
          sendToPlayersTrackingChunk(level, chunkPos, new ClientboundDebugChunkValuePacket(chunkPos, update));
        } 
      } 
      for (Map.Entry<BlockPos, TrackingDebugSynchronizer.ValueSource<T>> entry : this.blockEntitySources.entrySet()) {
        DebugSubscription.Update<T> update = entry.getValue().pollUpdate(this.subscription);
        if (update != null) {
          BlockPos blockPos = entry.getKey();
          ChunkPos chunkPos = ChunkPos.containing(blockPos);
          sendToPlayersTrackingChunk(level, chunkPos, new ClientboundDebugBlockValuePacket(blockPos, update));
        } 
      } 
      for (Map.Entry<UUID, TrackingDebugSynchronizer.ValueSource<T>> entry : this.entitySources.entrySet()) {
        DebugSubscription.Update<T> update = entry.getValue().pollUpdate(this.subscription);
        if (update != null) {
          Entity entity = Objects.<Entity>requireNonNull(level.getEntity(entry.getKey()));
          sendToPlayersTrackingEntity(level, entity, new ClientboundDebugEntityValuePacket(entity.getId(), update));
        } 
      } 
    }
    
    public void registerChunk(ChunkPos chunkPos, DebugValueSource.ValueGetter<T> getter) {
      this.chunkSources.put(chunkPos, new TrackingDebugSynchronizer.ValueSource<>(getter));
    }
    
    public void registerBlockEntity(BlockPos blockPos, DebugValueSource.ValueGetter<T> getter) {
      this.blockEntitySources.put(blockPos, new TrackingDebugSynchronizer.ValueSource<>(getter));
    }
    
    public void registerEntity(UUID entityId, DebugValueSource.ValueGetter<T> getter) {
      this.entitySources.put(entityId, new TrackingDebugSynchronizer.ValueSource<>(getter));
    }
    
    public void dropChunk(ChunkPos chunkPos) {
      this.chunkSources.remove(chunkPos);
      Objects.requireNonNull(chunkPos);
      this.blockEntitySources.keySet().removeIf(chunkPos::contains);
    }
    
    public void dropBlockEntity(ServerLevel level, BlockPos blockPos) {
      TrackingDebugSynchronizer.ValueSource<T> source = this.blockEntitySources.remove(blockPos);
      if (source != null) {
        ChunkPos chunkPos = ChunkPos.containing(blockPos);
        sendToPlayersTrackingChunk(level, chunkPos, new ClientboundDebugBlockValuePacket(blockPos, this.subscription.emptyUpdate()));
      } 
    }
    
    public void dropEntity(Entity entity) {
      this.entitySources.remove(entity.getUUID());
    }
    
    protected void sendInitialChunk(ServerPlayer player, ChunkPos chunkPos) {
      TrackingDebugSynchronizer.ValueSource<T> chunkSource = this.chunkSources.get(chunkPos);
      if (chunkSource != null && chunkSource.lastSyncedValue != null)
        player.connection.send(new ClientboundDebugChunkValuePacket(chunkPos, this.subscription.packUpdate(chunkSource.lastSyncedValue))); 
      for (Map.Entry<BlockPos, TrackingDebugSynchronizer.ValueSource<T>> entry : this.blockEntitySources.entrySet()) {
        T lastValue = ((TrackingDebugSynchronizer.ValueSource)entry.getValue()).lastSyncedValue;
        if (lastValue == null)
          continue; 
        BlockPos blockPos = entry.getKey();
        if (chunkPos.contains(blockPos))
          player.connection.send(new ClientboundDebugBlockValuePacket(blockPos, this.subscription.packUpdate(lastValue))); 
      } 
    }
    
    protected void sendInitialEntity(ServerPlayer player, Entity entity) {
      TrackingDebugSynchronizer.ValueSource<T> source = this.entitySources.get(entity.getUUID());
      if (source != null && source.lastSyncedValue != null)
        player.connection.send(new ClientboundDebugEntityValuePacket(entity.getId(), this.subscription.packUpdate(source.lastSyncedValue))); 
    }
  }
  
  private static class ValueSource<T> {
    private final DebugValueSource.ValueGetter<T> getter;
    
    private T lastSyncedValue;
    
    private ValueSource(DebugValueSource.ValueGetter<T> getter) {
      this.getter = getter;
    }
    
    public DebugSubscription.Update<T> pollUpdate(DebugSubscription<T> subscription) {
      T newValue = this.getter.get();
      if (!Objects.equals(newValue, this.lastSyncedValue)) {
        this.lastSyncedValue = newValue;
        return subscription.packUpdate(newValue);
      } 
      return null;
    }
  }
  
  public static class PoiSynchronizer extends TrackingDebugSynchronizer<DebugPoiInfo> {
    public PoiSynchronizer() {
      super(DebugSubscriptions.POIS);
    }
    
    protected void sendInitialChunk(ServerPlayer player, ChunkPos chunkPos) {
      ServerLevel level = player.level();
      PoiManager poiManager = level.getPoiManager();
      poiManager.getInChunk(t -> true, chunkPos, PoiManager.Occupancy.ANY).forEach(record -> 
          player.connection.send(new ClientboundDebugBlockValuePacket(
              record.getPos(), this.subscription.packUpdate(new DebugPoiInfo(record)))));
    }
    
    public void onPoiAdded(ServerLevel level, PoiRecord record) {
      sendToPlayersTrackingChunk(level, ChunkPos.containing(record.getPos()), new ClientboundDebugBlockValuePacket(record.getPos(), this.subscription.packUpdate(new DebugPoiInfo(record))));
    }
    
    public void onPoiRemoved(ServerLevel level, BlockPos poiPos) {
      sendToPlayersTrackingChunk(level, ChunkPos.containing(poiPos), new ClientboundDebugBlockValuePacket(poiPos, this.subscription.emptyUpdate()));
    }
    
    public void onPoiTicketCountChanged(ServerLevel level, BlockPos poiPos) {
      sendToPlayersTrackingChunk(level, ChunkPos.containing(poiPos), new ClientboundDebugBlockValuePacket(poiPos, this.subscription.packUpdate(level.getPoiManager().getDebugPoiInfo(poiPos))));
    }
  }
  
  public static class VillageSectionSynchronizer extends TrackingDebugSynchronizer<Unit> {
    public VillageSectionSynchronizer() {
      super(DebugSubscriptions.VILLAGE_SECTIONS);
    }
    
    protected void sendInitialChunk(ServerPlayer player, ChunkPos chunkPos) {
      ServerLevel level = player.level();
      PoiManager poiManager = level.getPoiManager();
      poiManager.getInChunk(t -> true, chunkPos, PoiManager.Occupancy.ANY).forEach(record -> {
            SectionPos centerSection = SectionPos.of(record.getPos());
            forEachVillageSectionUpdate(level, centerSection, (sectionPos, isVillage) -> {
                  BlockPos sectionBlockPos = sectionPos.center();
                  player.connection.send(new ClientboundDebugBlockValuePacket(sectionBlockPos, 
                        this.subscription.packUpdate(isVillage ? Unit.INSTANCE : null)));
                });
          });
    }
    
    public void onPoiAdded(ServerLevel level, PoiRecord record) {
      sendVillageSectionsPacket(level, record.getPos());
    }
    
    public void onPoiRemoved(ServerLevel level, BlockPos poiPos) {
      sendVillageSectionsPacket(level, poiPos);
    }
    
    private void sendVillageSectionsPacket(ServerLevel level, BlockPos poiPos) {
      forEachVillageSectionUpdate(level, SectionPos.of(poiPos), (sectionPos, isVillage) -> {
            BlockPos sectionBlockPos = sectionPos.center();
            if (isVillage) {
              sendToPlayersTrackingChunk(level, ChunkPos.containing(sectionBlockPos), new ClientboundDebugBlockValuePacket(sectionBlockPos, this.subscription.packUpdate(Unit.INSTANCE)));
            } else {
              sendToPlayersTrackingChunk(level, ChunkPos.containing(sectionBlockPos), new ClientboundDebugBlockValuePacket(sectionBlockPos, this.subscription.emptyUpdate()));
            } 
          });
    }
    
    private static void forEachVillageSectionUpdate(ServerLevel level, SectionPos centerSection, BiConsumer<SectionPos, Boolean> consumer) {
      for (int offsetZ = -1; offsetZ <= 1; offsetZ++) {
        for (int offsetX = -1; offsetX <= 1; offsetX++) {
          for (int offsetY = -1; offsetY <= 1; offsetY++) {
            SectionPos sectionPos = centerSection.offset(offsetX, offsetY, offsetZ);
            if (level.isVillage(sectionPos.center())) {
              consumer.accept(sectionPos, Boolean.valueOf(true));
            } else {
              consumer.accept(sectionPos, Boolean.valueOf(false));
            } 
          } 
        } 
      } 
    }
  }
}
