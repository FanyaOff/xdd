package net.minecraft.commands.arguments.selector;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.advancements.predicates.MinMaxBounds;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.util.CompilableString;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class EntitySelector {
  public static final int INFINITE = 2147483647;
  
  public static final BiConsumer<Vec3, List<? extends Entity>> ORDER_ARBITRARY = (p, c) -> {
    
    };
  
  private static final EntityTypeTest<Entity, ?> ANY_TYPE = new EntityTypeTest<>() {
      public Entity tryCast(Entity entity) {
        return entity;
      }
      
      public Class<? extends Entity> getBaseClass() {
        return Entity.class;
      }
    };
  
  public static final Codec<CompilableString<EntitySelector>> COMPILABLE_CODEC = CompilableString.codec(new CompilableString.CommandParserHelper<>() {
        protected EntitySelector parse(StringReader reader) throws CommandSyntaxException {
          return new EntitySelectorParser(reader, true).parse();
        }
        
        protected String errorMessage(String original, CommandSyntaxException exception) {
          return "Invalid selector component: " + original + ": " + exception.getMessage();
        }
      });
  
  private final int maxResults;
  
  private final boolean includesEntities;
  
  private final boolean worldLimited;
  
  private final List<Predicate<Entity>> contextFreePredicates;
  
  private final MinMaxBounds.Doubles range;
  
  private final Function<Vec3, Vec3> position;
  
  private final AABB aabb;
  
  private final BiConsumer<Vec3, List<? extends Entity>> order;
  
  private final boolean currentEntity;
  
  private final String playerName;
  
  private final UUID entityUUID;
  
  private final EntityTypeTest<Entity, ?> type;
  
  private final boolean usesSelector;
  
  public EntitySelector(int maxResults, boolean includesEntities, boolean worldLimited, List<Predicate<Entity>> contextFreePredicates, MinMaxBounds.Doubles range, Function<Vec3, Vec3> position, AABB aabb, BiConsumer<Vec3, List<? extends Entity>> order, boolean currentEntity, String playerName, UUID entityUUID, EntityType<?> type, boolean usesSelector) {
    this.maxResults = maxResults;
    this.includesEntities = includesEntities;
    this.worldLimited = worldLimited;
    this.contextFreePredicates = contextFreePredicates;
    this.range = range;
    this.position = position;
    this.aabb = aabb;
    this.order = order;
    this.currentEntity = currentEntity;
    this.playerName = playerName;
    this.entityUUID = entityUUID;
    this.type = (type == null) ? ANY_TYPE : type;
    this.usesSelector = usesSelector;
  }
  
  public int getMaxResults() {
    return this.maxResults;
  }
  
  public boolean includesEntities() {
    return this.includesEntities;
  }
  
  public boolean isSelfSelector() {
    return this.currentEntity;
  }
  
  public boolean isWorldLimited() {
    return this.worldLimited;
  }
  
  public boolean usesSelector() {
    return this.usesSelector;
  }
  
  private void checkPermissions(CommandSourceStack sender) throws CommandSyntaxException {
    if (this.usesSelector && !sender.permissions().hasPermission(Permissions.COMMANDS_ENTITY_SELECTORS))
      throw EntityArgument.ERROR_SELECTORS_NOT_ALLOWED.create(); 
  }
  
  public Entity findSingleEntity(CommandSourceStack sender) throws CommandSyntaxException {
    checkPermissions(sender);
    List<? extends Entity> entities = findEntities(sender);
    if (entities.isEmpty())
      throw EntityArgument.NO_ENTITIES_FOUND.create(); 
    if (entities.size() > 1)
      throw EntityArgument.ERROR_NOT_SINGLE_ENTITY.create(); 
    return entities.get(0);
  }
  
  public List<? extends Entity> findEntities(CommandSourceStack sender) throws CommandSyntaxException {
    checkPermissions(sender);
    if (!this.includesEntities)
      return findPlayers(sender); 
    if (this.playerName != null) {
      ServerPlayer result = sender.getServer().getPlayerList().getPlayerByName(this.playerName);
      if (result == null)
        return List.of(); 
      return List.of(result);
    } 
    if (this.entityUUID != null) {
      for (ServerLevel level : sender.getServer().getAllLevels()) {
        Entity entity = level.getEntity(this.entityUUID);
        if (entity != null) {
          if (!entity.getType().isEnabled(sender.enabledFeatures()))
            break; 
          return List.of(entity);
        } 
      } 
      return List.of();
    } 
    Vec3 pos = this.position.apply(sender.getPosition());
    AABB absoluteAabb = getAbsoluteAabb(pos);
    if (this.currentEntity) {
      Predicate<Entity> predicate1 = getPredicate(pos, absoluteAabb, null);
      if (sender.getEntity() != null && predicate1.test(sender.getEntity()))
        return List.of(sender.getEntity()); 
      return List.of();
    } 
    Predicate<Entity> predicate = getPredicate(pos, absoluteAabb, sender.enabledFeatures());
    ObjectArrayList objectArrayList = new ObjectArrayList();
    if (isWorldLimited()) {
      addEntities((List<Entity>)objectArrayList, sender.getLevel(), absoluteAabb, predicate);
    } else {
      for (ServerLevel level : sender.getServer().getAllLevels())
        addEntities((List<Entity>)objectArrayList, level, absoluteAabb, predicate); 
    } 
    return sortAndLimit(pos, (List<? extends Entity>)objectArrayList);
  }
  
  private void addEntities(List<Entity> result, ServerLevel level, AABB absoluteAABB, Predicate<Entity> predicate) {
    int limit = getResultLimit();
    if (result.size() >= limit)
      return; 
    if (absoluteAABB != null) {
      level.getEntities((EntityTypeTest)this.type, absoluteAABB, predicate, result, limit);
    } else {
      level.getEntities((EntityTypeTest)this.type, predicate, result, limit);
    } 
  }
  
  private int getResultLimit() {
    return (this.order == ORDER_ARBITRARY) ? this.maxResults : Integer.MAX_VALUE;
  }
  
  public ServerPlayer findSinglePlayer(CommandSourceStack sender) throws CommandSyntaxException {
    checkPermissions(sender);
    List<ServerPlayer> players = findPlayers(sender);
    if (players.size() != 1)
      throw EntityArgument.NO_PLAYERS_FOUND.create(); 
    return players.get(0);
  }
  
  public List<ServerPlayer> findPlayers(CommandSourceStack sender) throws CommandSyntaxException {
    ObjectArrayList<ServerPlayer> objectArrayList;
    checkPermissions(sender);
    if (this.playerName != null) {
      ServerPlayer result = sender.getServer().getPlayerList().getPlayerByName(this.playerName);
      if (result == null)
        return List.of(); 
      return List.of(result);
    } 
    if (this.entityUUID != null) {
      ServerPlayer result = sender.getServer().getPlayerList().getPlayer(this.entityUUID);
      if (result == null)
        return List.of(); 
      return List.of(result);
    } 
    Vec3 pos = this.position.apply(sender.getPosition());
    AABB absoluteAabb = getAbsoluteAabb(pos);
    Predicate<Entity> predicate = getPredicate(pos, absoluteAabb, null);
    if (this.currentEntity) {
      Entity entity = sender.getEntity();
      if (entity instanceof ServerPlayer) {
        ServerPlayer player = (ServerPlayer)entity;
        if (predicate.test(player))
          return List.of(player); 
      } 
      return List.of();
    } 
    int limit = getResultLimit();
    if (isWorldLimited()) {
      List<ServerPlayer> result = sender.getLevel().getPlayers(predicate, limit);
    } else {
      objectArrayList = new ObjectArrayList();
      for (ServerPlayer player : sender.getServer().getPlayerList().getPlayers()) {
        if (predicate.test(player)) {
          objectArrayList.add(player);
          if (objectArrayList.size() >= limit)
            return (List<ServerPlayer>)objectArrayList; 
        } 
      } 
    } 
    return sortAndLimit(pos, (List<ServerPlayer>)objectArrayList);
  }
  
  private AABB getAbsoluteAabb(Vec3 pos) {
    return (this.aabb != null) ? this.aabb.move(pos) : null;
  }
  
  private Predicate<Entity> getPredicate(Vec3 pos, AABB absoluteAabb, FeatureFlagSet enabledFeatures) {
    ObjectArrayList<Predicate<Entity>> objectArrayList;
    boolean filterFeatures = (enabledFeatures != null);
    boolean filterAabb = (absoluteAabb != null);
    boolean filterRange = (this.range != null);
    int extraCount = (filterFeatures ? 1 : 0) + (filterAabb ? 1 : 0) + (filterRange ? 1 : 0);
    if (extraCount == 0) {
      List<Predicate<Entity>> completePredicates = this.contextFreePredicates;
    } else {
      ObjectArrayList<Predicate<Entity>> objectArrayList1 = new ObjectArrayList(this.contextFreePredicates.size() + extraCount);
      objectArrayList1.addAll(this.contextFreePredicates);
      if (filterFeatures)
        objectArrayList1.add(e -> e.getType().isEnabled(enabledFeatures)); 
      if (filterAabb)
        objectArrayList1.add(e -> absoluteAabb.intersects(e.getBoundingBox())); 
      if (filterRange)
        objectArrayList1.add(e -> this.range.matchesSqr(e.distanceToSqr(pos))); 
      objectArrayList = objectArrayList1;
    } 
    return Util.allOf((List<? extends Predicate<? super Entity>>)objectArrayList);
  }
  
  private <T extends Entity> List<T> sortAndLimit(Vec3 pos, List<T> result) {
    if (result.size() > 1)
      this.order.accept(pos, result); 
    return result.subList(0, Math.min(this.maxResults, result.size()));
  }
  
  public static Component joinNames(List<? extends Entity> entities) {
    return ComponentUtils.formatList(entities, Entity::getDisplayName);
  }
}
