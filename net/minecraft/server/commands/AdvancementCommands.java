package net.minecraft.server.commands;

import com.google.common.collect.Iterables;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.Message;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.advancements.AdvancementTree;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceKeyArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class AdvancementCommands {
  private static final DynamicCommandExceptionType ERROR_NO_ACTION_PERFORMED = new DynamicCommandExceptionType(msg -> msg);
  
  private static final Dynamic2CommandExceptionType ERROR_CRITERION_NOT_FOUND = new Dynamic2CommandExceptionType((name, criterion) -> Component.translatableEscape("commands.advancement.criterionNotFound", new Object[] { name, criterion }));
  
  public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
    dispatcher.register(
        (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("advancement")
        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)))
        .then(
          Commands.literal("grant")
          .then((
            (RequiredArgumentBuilder)((RequiredArgumentBuilder)((RequiredArgumentBuilder)((RequiredArgumentBuilder)Commands.argument("targets", EntityArgument.players())
            .then(
              Commands.literal("only")
              .then((
                (RequiredArgumentBuilder)Commands.argument("advancement", ResourceKeyArgument.key(Registries.ADVANCEMENT))
                .executes(c -> perform((CommandSourceStack)c.getSource(), EntityArgument.getPlayers(c, "targets"), Action.GRANT, getAdvancements(c, ResourceKeyArgument.getAdvancement(c, "advancement"), Mode.ONLY))))
                .then(
                  Commands.argument("criterion", StringArgumentType.greedyString())
                  .suggests((c, p) -> SharedSuggestionProvider.suggest(ResourceKeyArgument.getAdvancement(c, "advancement").value().criteria().keySet(), p))
                  .executes(c -> performCriterion((CommandSourceStack)c.getSource(), EntityArgument.getPlayers(c, "targets"), Action.GRANT, ResourceKeyArgument.getAdvancement(c, "advancement"), StringArgumentType.getString(c, "criterion")))))))


            
            .then(
              Commands.literal("from")
              .then(
                Commands.argument("advancement", ResourceKeyArgument.key(Registries.ADVANCEMENT))
                .executes(c -> perform((CommandSourceStack)c.getSource(), EntityArgument.getPlayers(c, "targets"), Action.GRANT, getAdvancements(c, ResourceKeyArgument.getAdvancement(c, "advancement"), Mode.FROM))))))

            
            .then(
              Commands.literal("until")
              .then(
                Commands.argument("advancement", ResourceKeyArgument.key(Registries.ADVANCEMENT))
                .executes(c -> perform((CommandSourceStack)c.getSource(), EntityArgument.getPlayers(c, "targets"), Action.GRANT, getAdvancements(c, ResourceKeyArgument.getAdvancement(c, "advancement"), Mode.UNTIL))))))

            
            .then(
              Commands.literal("through")
              .then(
                Commands.argument("advancement", ResourceKeyArgument.key(Registries.ADVANCEMENT))
                .executes(c -> perform((CommandSourceStack)c.getSource(), EntityArgument.getPlayers(c, "targets"), Action.GRANT, getAdvancements(c, ResourceKeyArgument.getAdvancement(c, "advancement"), Mode.THROUGH))))))

            
            .then(
              Commands.literal("everything")
              .executes(c -> perform((CommandSourceStack)c.getSource(), EntityArgument.getPlayers(c, "targets"), Action.GRANT, ((CommandSourceStack)c.getSource()).getServer().getAdvancements().getAllAdvancements(), false))))))


        
        .then(
          Commands.literal("revoke")
          .then((
            (RequiredArgumentBuilder)((RequiredArgumentBuilder)((RequiredArgumentBuilder)((RequiredArgumentBuilder)Commands.argument("targets", EntityArgument.players())
            .then(
              Commands.literal("only")
              .then((
                (RequiredArgumentBuilder)Commands.argument("advancement", ResourceKeyArgument.key(Registries.ADVANCEMENT))
                .executes(c -> perform((CommandSourceStack)c.getSource(), EntityArgument.getPlayers(c, "targets"), Action.REVOKE, getAdvancements(c, ResourceKeyArgument.getAdvancement(c, "advancement"), Mode.ONLY))))
                .then(
                  Commands.argument("criterion", StringArgumentType.greedyString())
                  .suggests((c, p) -> SharedSuggestionProvider.suggest(ResourceKeyArgument.getAdvancement(c, "advancement").value().criteria().keySet(), p))
                  .executes(c -> performCriterion((CommandSourceStack)c.getSource(), EntityArgument.getPlayers(c, "targets"), Action.REVOKE, ResourceKeyArgument.getAdvancement(c, "advancement"), StringArgumentType.getString(c, "criterion")))))))


            
            .then(
              Commands.literal("from")
              .then(
                Commands.argument("advancement", ResourceKeyArgument.key(Registries.ADVANCEMENT))
                .executes(c -> perform((CommandSourceStack)c.getSource(), EntityArgument.getPlayers(c, "targets"), Action.REVOKE, getAdvancements(c, ResourceKeyArgument.getAdvancement(c, "advancement"), Mode.FROM))))))

            
            .then(
              Commands.literal("until")
              .then(
                Commands.argument("advancement", ResourceKeyArgument.key(Registries.ADVANCEMENT))
                .executes(c -> perform((CommandSourceStack)c.getSource(), EntityArgument.getPlayers(c, "targets"), Action.REVOKE, getAdvancements(c, ResourceKeyArgument.getAdvancement(c, "advancement"), Mode.UNTIL))))))

            
            .then(
              Commands.literal("through")
              .then(
                Commands.argument("advancement", ResourceKeyArgument.key(Registries.ADVANCEMENT))
                .executes(c -> perform((CommandSourceStack)c.getSource(), EntityArgument.getPlayers(c, "targets"), Action.REVOKE, getAdvancements(c, ResourceKeyArgument.getAdvancement(c, "advancement"), Mode.THROUGH))))))

            
            .then(
              Commands.literal("everything")
              .executes(c -> perform((CommandSourceStack)c.getSource(), EntityArgument.getPlayers(c, "targets"), Action.REVOKE, ((CommandSourceStack)c.getSource()).getServer().getAdvancements().getAllAdvancements()))))));
  }
  
  private static int perform(CommandSourceStack source, Collection<ServerPlayer> players, Action action, Collection<AdvancementHolder> advancements) throws CommandSyntaxException {
    return perform(source, players, action, advancements, true);
  }
  
  private static int perform(CommandSourceStack source, Collection<ServerPlayer> players, Action action, Collection<AdvancementHolder> advancements, boolean showAdvancements) throws CommandSyntaxException {
    int advancementCount = 0;
    int playerCount = 0;
    for (ServerPlayer player : players) {
      int changedAdvancements = action.perform(player, advancements, showAdvancements);
      if (changedAdvancements > 0)
        playerCount++; 
      advancementCount += changedAdvancements;
    } 
    if (advancementCount == 0) {
      if (advancements.size() == 1) {
        Component advancementName = Advancement.name((AdvancementHolder)Iterables.getOnlyElement(advancements));
        if (players.size() == 1)
          throw ERROR_NO_ACTION_PERFORMED.create(Component.translatable(action.getKey() + ".one.to.one.failure", new Object[] { advancementName, ((ServerPlayer)Iterables.getOnlyElement(players)).getDisplayName() })); 
        throw ERROR_NO_ACTION_PERFORMED.create(Component.translatable(action.getKey() + ".one.to.many.failure", new Object[] { advancementName, players.size() }));
      } 
      if (players.size() == 1)
        throw ERROR_NO_ACTION_PERFORMED.create(Component.translatable(action.getKey() + ".many.to.one.failure", new Object[] { advancements.size(), ((ServerPlayer)Iterables.getOnlyElement(players)).getDisplayName() })); 
      throw ERROR_NO_ACTION_PERFORMED.create(Component.translatable(action.getKey() + ".many.to.many.failure", new Object[] { advancements.size(), players.size() }));
    } 
    if (advancements.size() == 1) {
      Component advancementName = Advancement.name((AdvancementHolder)Iterables.getOnlyElement(advancements));
      if (players.size() == 1) {
        source.sendSuccess(() -> Component.translatable(action.getKey() + ".one.to.one.success", new Object[] { advancementName, ((ServerPlayer)Iterables.getOnlyElement(players)).getDisplayName() }), true);
      } else {
        int finalPlayerCount = playerCount;
        source.sendSuccess(() -> Component.translatable(action.getKey() + ".one.to.many.success", new Object[] { advancementName, finalPlayerCount }), true);
      } 
    } else {
      int finalAdvancementCount = advancementCount;
      if (players.size() == 1) {
        source.sendSuccess(() -> Component.translatable(action.getKey() + ".many.to.one.success", new Object[] { finalAdvancementCount, ((ServerPlayer)Iterables.getOnlyElement(players)).getDisplayName() }), true);
      } else {
        int finalPlayerCount = playerCount;
        source.sendSuccess(() -> Component.translatable(action.getKey() + ".many.to.many.success", new Object[] { finalAdvancementCount, finalPlayerCount }), true);
      } 
    } 
    return advancementCount;
  }
  
  private static int performCriterion(CommandSourceStack source, Collection<ServerPlayer> players, Action action, AdvancementHolder holder, String criterion) throws CommandSyntaxException {
    int playerCount = 0;
    Advancement advancement = holder.value();
    if (!advancement.criteria().containsKey(criterion))
      throw ERROR_CRITERION_NOT_FOUND.create(Advancement.name(holder), criterion); 
    for (ServerPlayer player : players) {
      if (action.performCriterion(player, holder, criterion))
        playerCount++; 
    } 
    if (playerCount == 0) {
      if (players.size() == 1)
        throw ERROR_NO_ACTION_PERFORMED.create(Component.translatable(action.getKey() + ".criterion.to.one.failure", new Object[] { criterion, Advancement.name(holder), ((ServerPlayer)Iterables.getOnlyElement(players)).getDisplayName() })); 
      throw ERROR_NO_ACTION_PERFORMED.create(Component.translatable(action.getKey() + ".criterion.to.many.failure", new Object[] { criterion, Advancement.name(holder), players.size() }));
    } 
    if (players.size() == 1) {
      source.sendSuccess(() -> Component.translatable(action.getKey() + ".criterion.to.one.success", new Object[] { criterion, Advancement.name(holder), ((ServerPlayer)Iterables.getOnlyElement(players)).getDisplayName() }), true);
    } else {
      int finalPlayerCount = playerCount;
      source.sendSuccess(() -> Component.translatable(action.getKey() + ".criterion.to.many.success", new Object[] { criterion, Advancement.name(holder), finalPlayerCount }), true);
    } 
    return playerCount;
  }
  
  private static List<AdvancementHolder> getAdvancements(CommandContext<CommandSourceStack> context, AdvancementHolder target, Mode mode) {
    AdvancementTree advancementTree = ((CommandSourceStack)context.getSource()).getServer().getAdvancements().tree();
    AdvancementNode targetNode = advancementTree.get(target);
    if (targetNode == null)
      return List.of(target); 
    List<AdvancementHolder> advancements = new ArrayList<>();
    if (mode.parents) {
      AdvancementNode parent = targetNode.parent();
      while (parent != null) {
        advancements.add(parent.holder());
        parent = parent.parent();
      } 
    } 
    advancements.add(target);
    if (mode.children)
      addChildren(targetNode, advancements); 
    return advancements;
  }
  
  private static void addChildren(AdvancementNode parent, List<AdvancementHolder> output) {
    for (AdvancementNode child : parent.children()) {
      output.add(child.holder());
      addChildren(child, output);
    } 
  }
  
  private enum Action {
    GRANT("grant") {
      protected boolean perform(ServerPlayer player, AdvancementHolder advancement) {
        AdvancementProgress progress = player.getAdvancements().getOrStartProgress(advancement);
        if (progress.isDone())
          return false; 
        for (String criterion : progress.getRemainingCriteria())
          player.getAdvancements().award(advancement, criterion); 
        return true;
      }
      
      protected boolean performCriterion(ServerPlayer player, AdvancementHolder advancement, String criterion) {
        return player.getAdvancements().award(advancement, criterion);
      }
    },
    REVOKE("revoke") {
      protected boolean perform(ServerPlayer player, AdvancementHolder advancement) {
        AdvancementProgress progress = player.getAdvancements().getOrStartProgress(advancement);
        if (!progress.hasProgress())
          return false; 
        for (String criterion : progress.getCompletedCriteria())
          player.getAdvancements().revoke(advancement, criterion); 
        return true;
      }
      
      protected boolean performCriterion(ServerPlayer player, AdvancementHolder advancement, String criterion) {
        return player.getAdvancements().revoke(advancement, criterion);
      }
    };
    
    private final String key;
    
    Action(String key) {
      this.key = "commands.advancement." + key;
    }
    
    public int perform(ServerPlayer player, Iterable<AdvancementHolder> advancements, boolean showAdvancements) {
      int count = 0;
      if (!showAdvancements)
        player.getAdvancements().flushDirty(player, true); 
      for (AdvancementHolder advancement : advancements) {
        if (perform(player, advancement))
          count++; 
      } 
      if (!showAdvancements)
        player.getAdvancements().flushDirty(player, false); 
      return count;
    }
    
    protected String getKey() {
      return this.key;
    }
    
    protected abstract boolean perform(ServerPlayer param1ServerPlayer, AdvancementHolder param1AdvancementHolder);
    
    protected abstract boolean performCriterion(ServerPlayer param1ServerPlayer, AdvancementHolder param1AdvancementHolder, String param1String);
  }
  
  enum null {
    protected boolean perform(ServerPlayer player, AdvancementHolder advancement) {
      AdvancementProgress progress = player.getAdvancements().getOrStartProgress(advancement);
      if (progress.isDone())
        return false; 
      for (String criterion : progress.getRemainingCriteria())
        player.getAdvancements().award(advancement, criterion); 
      return true;
    }
    
    protected boolean performCriterion(ServerPlayer player, AdvancementHolder advancement, String criterion) {
      return player.getAdvancements().award(advancement, criterion);
    }
  }
  
  enum null {
    protected boolean perform(ServerPlayer player, AdvancementHolder advancement) {
      AdvancementProgress progress = player.getAdvancements().getOrStartProgress(advancement);
      if (!progress.hasProgress())
        return false; 
      for (String criterion : progress.getCompletedCriteria())
        player.getAdvancements().revoke(advancement, criterion); 
      return true;
    }
    
    protected boolean performCriterion(ServerPlayer player, AdvancementHolder advancement, String criterion) {
      return player.getAdvancements().revoke(advancement, criterion);
    }
  }
  
  private enum Mode {
    ONLY(false, false),
    THROUGH(true, true),
    FROM(false, true),
    UNTIL(true, false),
    EVERYTHING(true, true);
    
    private final boolean parents;
    
    private final boolean children;
    
    Mode(boolean parents, boolean children) {
      this.parents = parents;
      this.children = children;
    }
  }
}
