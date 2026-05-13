package net.minecraft.world.level;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Pair;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMaps;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.SharedConstants;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkLevel;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.Ticket;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.slf4j.Logger;

public class TicketStorage extends SavedData {
  private static final int INITIAL_TICKET_LIST_CAPACITY = 4;
  
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final Codec<Pair<ChunkPos, Ticket>> TICKET_ENTRY = Codec.mapPair(
      ChunkPos.CODEC.fieldOf("chunk_pos"), Ticket.CODEC)
    
    .codec();
  
  public static final Codec<TicketStorage> CODEC = RecordCodecBuilder.create(i -> i.group((App)
        TICKET_ENTRY.listOf().optionalFieldOf("tickets", List.of()).forGetter(TicketStorage::packTickets))
      .apply((Applicative)i, TicketStorage::fromPacked));
  
  public static final SavedDataType<TicketStorage> TYPE = new SavedDataType<>(Identifier.withDefaultNamespace("chunk_tickets"), TicketStorage::new, CODEC, DataFixTypes.SAVED_DATA_FORCED_CHUNKS);
  
  private final Long2ObjectOpenHashMap<List<Ticket>> tickets;
  
  private final Long2ObjectOpenHashMap<List<Ticket>> deactivatedTickets;
  
  private LongSet chunksWithForcedTickets = new LongOpenHashSet();
  
  private ChunkUpdated loadingChunkUpdatedListener;
  
  private ChunkUpdated simulationChunkUpdatedListener;
  
  private TicketStorage(Long2ObjectOpenHashMap<List<Ticket>> tickets, Long2ObjectOpenHashMap<List<Ticket>> deactivatedTickets) {
    this.tickets = tickets;
    this.deactivatedTickets = deactivatedTickets;
    updateForcedChunks();
  }
  
  public TicketStorage() {
    this(new Long2ObjectOpenHashMap(4), new Long2ObjectOpenHashMap());
  }
  
  private static TicketStorage fromPacked(List<Pair<ChunkPos, Ticket>> tickets) {
    Long2ObjectOpenHashMap<List<Ticket>> ticketsToLoad = new Long2ObjectOpenHashMap();
    for (Pair<ChunkPos, Ticket> ticket : tickets) {
      ChunkPos pos = (ChunkPos)ticket.getFirst();
      List<Ticket> ticketsInChunk = (List<Ticket>)ticketsToLoad.computeIfAbsent(pos.pack(), k -> new ObjectArrayList(4));
      ticketsInChunk.add((Ticket)ticket.getSecond());
    } 
    return new TicketStorage(new Long2ObjectOpenHashMap(4), ticketsToLoad);
  }
  
  private List<Pair<ChunkPos, Ticket>> packTickets() {
    List<Pair<ChunkPos, Ticket>> tickets = new ArrayList<>();
    forEachTicket((pos, ticket) -> {
          if (ticket.getType().persist())
            tickets.add(new Pair(pos, ticket)); 
        });
    return tickets;
  }
  
  private void forEachTicket(BiConsumer<ChunkPos, Ticket> output) {
    forEachTicket(output, this.tickets);
    forEachTicket(output, this.deactivatedTickets);
  }
  
  private static void forEachTicket(BiConsumer<ChunkPos, Ticket> output, Long2ObjectOpenHashMap<List<Ticket>> tickets) {
    for (ObjectIterator<Long2ObjectMap.Entry<List<Ticket>>> objectIterator = Long2ObjectMaps.fastIterable((Long2ObjectMap)tickets).iterator(); objectIterator.hasNext(); ) {
      Long2ObjectMap.Entry<List<Ticket>> entry = objectIterator.next();
      ChunkPos chunkPos = ChunkPos.unpack(entry.getLongKey());
      for (Ticket ticket : (Iterable<Ticket>)entry.getValue())
        output.accept(chunkPos, ticket); 
    } 
  }
  
  public void activateAllDeactivatedTickets() {
    for (ObjectIterator<Long2ObjectMap.Entry<List<Ticket>>> objectIterator = Long2ObjectMaps.fastIterable((Long2ObjectMap)this.deactivatedTickets).iterator(); objectIterator.hasNext(); ) {
      Long2ObjectMap.Entry<List<Ticket>> entry = objectIterator.next();
      for (Ticket ticket : (Iterable<Ticket>)entry.getValue())
        addTicket(entry.getLongKey(), ticket); 
    } 
    this.deactivatedTickets.clear();
  }
  
  public void setLoadingChunkUpdatedListener(ChunkUpdated loadingChunkUpdatedListener) {
    this.loadingChunkUpdatedListener = loadingChunkUpdatedListener;
  }
  
  public void setSimulationChunkUpdatedListener(ChunkUpdated simulationChunkUpdatedListener) {
    this.simulationChunkUpdatedListener = simulationChunkUpdatedListener;
  }
  
  public boolean hasTickets() {
    return !this.tickets.isEmpty();
  }
  
  public boolean shouldKeepDimensionActive() {
    for (ObjectIterator<List<Ticket>> objectIterator = this.tickets.values().iterator(); objectIterator.hasNext(); ) {
      List<Ticket> group = objectIterator.next();
      for (Ticket ticket : group) {
        if (ticket.getType().shouldKeepDimensionActive())
          return true; 
      } 
    } 
    return false;
  }
  
  public List<Ticket> getTickets(long key) {
    return (List<Ticket>)this.tickets.getOrDefault(key, List.of());
  }
  
  private List<Ticket> getOrCreateTickets(long key) {
    return (List<Ticket>)this.tickets.computeIfAbsent(key, k -> new ObjectArrayList(4));
  }
  
  public void addTicketWithRadius(TicketType type, ChunkPos chunkPos, int radius) {
    Ticket ticket = new Ticket(type, ChunkLevel.byStatus(FullChunkStatus.FULL) - radius);
    addTicket(chunkPos.pack(), ticket);
  }
  
  public void addTicket(Ticket ticket, ChunkPos chunkPos) {
    addTicket(chunkPos.pack(), ticket);
  }
  
  public boolean addTicket(long key, Ticket ticket) {
    List<Ticket> tickets = getOrCreateTickets(key);
    for (Ticket t : tickets) {
      if (isTicketSameTypeAndLevel(ticket, t)) {
        t.resetTicksLeft();
        setDirty();
        return false;
      } 
    } 
    int oldSimulationTicketLevel = getTicketLevelAt(tickets, true);
    int oldLoadingTicketLevel = getTicketLevelAt(tickets, false);
    tickets.add(ticket);
    if (SharedConstants.DEBUG_VERBOSE_SERVER_EVENTS)
      LOGGER.debug("ATI {} {}", ChunkPos.unpack(key), ticket); 
    if (ticket.getType().doesSimulate() && 
      ticket.getTicketLevel() < oldSimulationTicketLevel && this.simulationChunkUpdatedListener != null)
      this.simulationChunkUpdatedListener.update(key, ticket.getTicketLevel(), true); 
    if (ticket.getType().doesLoad() && 
      ticket.getTicketLevel() < oldLoadingTicketLevel && this.loadingChunkUpdatedListener != null)
      this.loadingChunkUpdatedListener.update(key, ticket.getTicketLevel(), true); 
    if (ticket.getType().equals(TicketType.FORCED))
      this.chunksWithForcedTickets.add(key); 
    setDirty();
    return true;
  }
  
  private static boolean isTicketSameTypeAndLevel(Ticket ticket, Ticket t) {
    return (t.getType() == ticket.getType() && t.getTicketLevel() == ticket.getTicketLevel());
  }
  
  public int getTicketLevelAt(long key, boolean simulation) {
    return getTicketLevelAt(getTickets(key), simulation);
  }
  
  private static int getTicketLevelAt(List<Ticket> tickets, boolean simulation) {
    Ticket lowestTicket = getLowestTicket(tickets, simulation);
    return (lowestTicket == null) ? (ChunkLevel.MAX_LEVEL + 1) : lowestTicket.getTicketLevel();
  }
  
  private static Ticket getLowestTicket(List<Ticket> tickets, boolean simulation) {
    if (tickets == null)
      return null; 
    Ticket t = null;
    for (Ticket ticket : tickets) {
      if (t == null || ticket.getTicketLevel() < t.getTicketLevel()) {
        if (simulation && ticket.getType().doesSimulate()) {
          t = ticket;
          continue;
        } 
        if (!simulation && ticket.getType().doesLoad())
          t = ticket; 
      } 
    } 
    return t;
  }
  
  public void removeTicketWithRadius(TicketType type, ChunkPos chunkPos, int radius) {
    Ticket ticket = new Ticket(type, ChunkLevel.byStatus(FullChunkStatus.FULL) - radius);
    removeTicket(chunkPos.pack(), ticket);
  }
  
  public void removeTicket(Ticket ticket, ChunkPos chunkPos) {
    removeTicket(chunkPos.pack(), ticket);
  }
  
  public boolean removeTicket(long key, Ticket ticket) {
    List<Ticket> tickets = (List<Ticket>)this.tickets.get(key);
    if (tickets == null)
      return false; 
    boolean found = false;
    for (Iterator<Ticket> iterator = tickets.iterator(); iterator.hasNext(); ) {
      Ticket t = iterator.next();
      if (isTicketSameTypeAndLevel(ticket, t)) {
        iterator.remove();
        if (SharedConstants.DEBUG_VERBOSE_SERVER_EVENTS)
          LOGGER.debug("RTI {} {}", ChunkPos.unpack(key), t); 
        found = true;
        break;
      } 
    } 
    if (!found)
      return false; 
    if (tickets.isEmpty())
      this.tickets.remove(key); 
    if (ticket.getType().doesSimulate() && this.simulationChunkUpdatedListener != null)
      this.simulationChunkUpdatedListener.update(key, getTicketLevelAt(tickets, true), false); 
    if (ticket.getType().doesLoad() && this.loadingChunkUpdatedListener != null)
      this.loadingChunkUpdatedListener.update(key, getTicketLevelAt(tickets, false), false); 
    if (ticket.getType().equals(TicketType.FORCED))
      updateForcedChunks(); 
    setDirty();
    return true;
  }
  
  private void updateForcedChunks() {
    this.chunksWithForcedTickets = getAllChunksWithTicketThat(t -> t.getType().equals(TicketType.FORCED));
  }
  
  public String getTicketDebugString(long key, boolean simulation) {
    List<Ticket> tickets = getTickets(key);
    Ticket lowestTicket = getLowestTicket(tickets, simulation);
    return (lowestTicket == null) ? "no_ticket" : lowestTicket.toString();
  }
  
  public void purgeStaleTickets(ChunkMap chunkMap) {
    removeTicketIf((ticket, chunkPos) -> {
          if (canTicketExpire(chunkMap, ticket, chunkPos)) {
            ticket.decreaseTicksLeft();
            return ticket.isTimedOut();
          } 
          return false;
        }, null);
    setDirty();
  }
  
  private boolean canTicketExpire(ChunkMap chunkMap, Ticket ticket, long chunkPos) {
    if (!ticket.getType().hasTimeout())
      return false; 
    if (ticket.getType().canExpireIfUnloaded())
      return true; 
    ChunkHolder updatingChunk = chunkMap.getUpdatingChunkIfPresent(chunkPos);
    return (updatingChunk == null || updatingChunk.isReadyForSaving());
  }
  
  public void deactivateTicketsOnClosing() {
    removeTicketIf((ticket, chunkPos) -> (ticket.getType() != TicketType.UNKNOWN), this.deactivatedTickets);
  }
  
  public void removeTicketIf(TicketPredicate predicate, Long2ObjectOpenHashMap<List<Ticket>> removedTickets) {
    ObjectIterator<Long2ObjectMap.Entry<List<Ticket>>> ticketsPerChunkIterator = this.tickets.long2ObjectEntrySet().fastIterator();
    boolean removedForced = false;
    while (ticketsPerChunkIterator.hasNext()) {
      Long2ObjectMap.Entry<List<Ticket>> entry = (Long2ObjectMap.Entry<List<Ticket>>)ticketsPerChunkIterator.next();
      Iterator<Ticket> chunkTicketsIterator = ((List<Ticket>)entry.getValue()).iterator();
      long chunkPos = entry.getLongKey();
      boolean removedSimulation = false;
      boolean removedLoading = false;
      while (chunkTicketsIterator.hasNext()) {
        Ticket ticket = chunkTicketsIterator.next();
        if (predicate.test(ticket, chunkPos)) {
          if (removedTickets != null) {
            List<Ticket> tickets = (List<Ticket>)removedTickets.computeIfAbsent(chunkPos, k -> new ObjectArrayList(((List)entry.getValue()).size()));
            tickets.add(ticket);
          } 
          chunkTicketsIterator.remove();
          if (ticket.getType().doesLoad())
            removedLoading = true; 
          if (ticket.getType().doesSimulate())
            removedSimulation = true; 
          if (ticket.getType().equals(TicketType.FORCED))
            removedForced = true; 
        } 
      } 
      if (!removedLoading && !removedSimulation)
        continue; 
      if (removedLoading && this.loadingChunkUpdatedListener != null)
        this.loadingChunkUpdatedListener.update(chunkPos, getTicketLevelAt((List<Ticket>)entry.getValue(), false), false); 
      if (removedSimulation && this.simulationChunkUpdatedListener != null)
        this.simulationChunkUpdatedListener.update(chunkPos, getTicketLevelAt((List<Ticket>)entry.getValue(), true), false); 
      setDirty();
      if (((List)entry.getValue()).isEmpty())
        ticketsPerChunkIterator.remove(); 
    } 
    if (removedForced)
      updateForcedChunks(); 
  }
  
  public void replaceTicketLevelOfType(int newLevel, TicketType ticketType) {
    List<Pair<Ticket, Long>> affectedTickets = new ArrayList<>();
    for (ObjectIterator<Long2ObjectMap.Entry<List<Ticket>>> objectIterator = this.tickets.long2ObjectEntrySet().iterator(); objectIterator.hasNext(); ) {
      Long2ObjectMap.Entry<List<Ticket>> entry = objectIterator.next();
      for (Ticket ticket : (Iterable<Ticket>)entry.getValue()) {
        if (ticket.getType() == ticketType)
          affectedTickets.add(Pair.of(ticket, Long.valueOf(entry.getLongKey()))); 
      } 
    } 
    for (Pair<Ticket, Long> pair : affectedTickets) {
      Long key = (Long)pair.getSecond();
      Ticket ticket = (Ticket)pair.getFirst();
      removeTicket(key.longValue(), ticket);
      TicketType type = ticket.getType();
      addTicket(key.longValue(), new Ticket(type, newLevel));
    } 
  }
  
  public boolean updateChunkForced(ChunkPos chunkPos, boolean forced) {
    Ticket ticket = new Ticket(TicketType.FORCED, ChunkMap.FORCED_TICKET_LEVEL);
    if (forced)
      return addTicket(chunkPos.pack(), ticket); 
    return removeTicket(chunkPos.pack(), ticket);
  }
  
  public LongSet getForceLoadedChunks() {
    return this.chunksWithForcedTickets;
  }
  
  private LongSet getAllChunksWithTicketThat(Predicate<Ticket> ticketCheck) {
    LongOpenHashSet chunks = new LongOpenHashSet();
    for (ObjectIterator<Long2ObjectMap.Entry<List<Ticket>>> objectIterator = Long2ObjectMaps.fastIterable((Long2ObjectMap)this.tickets).iterator(); objectIterator.hasNext(); ) {
      Long2ObjectMap.Entry<List<Ticket>> entry = objectIterator.next();
      for (Ticket ticket : (Iterable<Ticket>)entry.getValue()) {
        if (ticketCheck.test(ticket))
          chunks.add(entry.getLongKey()); 
      } 
    } 
    return (LongSet)chunks;
  }
  
  @FunctionalInterface
  public static interface ChunkUpdated {
    void update(long param1Long, int param1Int, boolean param1Boolean);
  }
  
  public static interface TicketPredicate {
    boolean test(Ticket param1Ticket, long param1Long);
  }
}
