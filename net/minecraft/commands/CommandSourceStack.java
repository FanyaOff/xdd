package net.minecraft.commands;

import com.google.common.collect.Lists;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.Message;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandExceptionType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.Collection;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.BinaryOperator;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.commands.execution.TraceCallbacks;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.OutgoingChatMessage;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.TaskChainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public class CommandSourceStack implements SharedSuggestionProvider, ExecutionCommandSource<CommandSourceStack> {
  public static final SimpleCommandExceptionType ERROR_NOT_PLAYER = new SimpleCommandExceptionType(Component.translatable("permissions.requires.player"));
  
  public static final SimpleCommandExceptionType ERROR_NOT_ENTITY = new SimpleCommandExceptionType(Component.translatable("permissions.requires.entity"));
  
  private final CommandSource source;
  
  private final Vec3 worldPosition;
  
  private final ServerLevel level;
  
  private final PermissionSet permissions;
  
  private final String textName;
  
  private final Component displayName;
  
  private final MinecraftServer server;
  
  private final boolean silent;
  
  private final Entity entity;
  
  private final CommandResultCallback resultCallback;
  
  private final EntityAnchorArgument.Anchor anchor;
  
  private final Vec2 rotation;
  
  private final CommandSigningContext signingContext;
  
  private final TaskChainer chatMessageChainer;
  
  public CommandSourceStack(CommandSource source, Vec3 position, Vec2 rotation, ServerLevel level, PermissionSet permissions, String textName, Component displayName, MinecraftServer server, Entity entity) {
    this(source, position, rotation, level, permissions, textName, displayName, server, entity, false, CommandResultCallback.EMPTY, EntityAnchorArgument.Anchor.FEET, CommandSigningContext.ANONYMOUS, TaskChainer.immediate(server));
  }
  
  private CommandSourceStack(CommandSource source, Vec3 position, Vec2 rotation, ServerLevel level, PermissionSet permissions, String textName, Component displayName, MinecraftServer server, Entity entity, boolean silent, CommandResultCallback resultCallback, EntityAnchorArgument.Anchor anchor, CommandSigningContext signingContext, TaskChainer chatMessageChainer) {
    this.source = source;
    this.worldPosition = position;
    this.level = level;
    this.silent = silent;
    this.entity = entity;
    this.permissions = permissions;
    this.textName = textName;
    this.displayName = displayName;
    this.server = server;
    this.resultCallback = resultCallback;
    this.anchor = anchor;
    this.rotation = rotation;
    this.signingContext = signingContext;
    this.chatMessageChainer = chatMessageChainer;
  }
  
  public CommandSourceStack withSource(CommandSource source) {
    if (this.source == source)
      return this; 
    return new CommandSourceStack(source, this.worldPosition, this.rotation, this.level, this.permissions, this.textName, this.displayName, this.server, this.entity, this.silent, this.resultCallback, this.anchor, this.signingContext, this.chatMessageChainer);
  }
  
  public CommandSourceStack withEntity(Entity entity) {
    if (this.entity == entity)
      return this; 
    return new CommandSourceStack(this.source, this.worldPosition, this.rotation, this.level, this.permissions, entity.getPlainTextName(), entity.getDisplayName(), this.server, entity, this.silent, this.resultCallback, this.anchor, this.signingContext, this.chatMessageChainer);
  }
  
  public CommandSourceStack withPosition(Vec3 pos) {
    if (this.worldPosition.equals(pos))
      return this; 
    return new CommandSourceStack(this.source, pos, this.rotation, this.level, this.permissions, this.textName, this.displayName, this.server, this.entity, this.silent, this.resultCallback, this.anchor, this.signingContext, this.chatMessageChainer);
  }
  
  public CommandSourceStack withRotation(Vec2 rotation) {
    if (this.rotation.equals(rotation))
      return this; 
    return new CommandSourceStack(this.source, this.worldPosition, rotation, this.level, this.permissions, this.textName, this.displayName, this.server, this.entity, this.silent, this.resultCallback, this.anchor, this.signingContext, this.chatMessageChainer);
  }
  
  public CommandSourceStack withCallback(CommandResultCallback resultCallback) {
    if (Objects.equals(this.resultCallback, resultCallback))
      return this; 
    return new CommandSourceStack(this.source, this.worldPosition, this.rotation, this.level, this.permissions, this.textName, this.displayName, this.server, this.entity, this.silent, resultCallback, this.anchor, this.signingContext, this.chatMessageChainer);
  }
  
  public CommandSourceStack withCallback(CommandResultCallback newCallback, BinaryOperator<CommandResultCallback> combiner) {
    CommandResultCallback newCompositeCallback = combiner.apply(this.resultCallback, newCallback);
    return withCallback(newCompositeCallback);
  }
  
  public CommandSourceStack withSuppressedOutput() {
    if (this.silent || this.source.alwaysAccepts())
      return this; 
    return new CommandSourceStack(this.source, this.worldPosition, this.rotation, this.level, this.permissions, this.textName, this.displayName, this.server, this.entity, true, this.resultCallback, this.anchor, this.signingContext, this.chatMessageChainer);
  }
  
  public CommandSourceStack withPermission(PermissionSet permissions) {
    if (permissions == this.permissions)
      return this; 
    return new CommandSourceStack(this.source, this.worldPosition, this.rotation, this.level, permissions, this.textName, this.displayName, this.server, this.entity, this.silent, this.resultCallback, this.anchor, this.signingContext, this.chatMessageChainer);
  }
  
  public CommandSourceStack withMaximumPermission(PermissionSet newPermissions) {
    return withPermission(this.permissions.union(newPermissions));
  }
  
  public CommandSourceStack withAnchor(EntityAnchorArgument.Anchor anchor) {
    if (anchor == this.anchor)
      return this; 
    return new CommandSourceStack(this.source, this.worldPosition, this.rotation, this.level, this.permissions, this.textName, this.displayName, this.server, this.entity, this.silent, this.resultCallback, anchor, this.signingContext, this.chatMessageChainer);
  }
  
  public CommandSourceStack withLevel(ServerLevel level) {
    if (level == this.level)
      return this; 
    double scale = DimensionType.getTeleportationScale(this.level.dimensionType(), level.dimensionType());
    Vec3 pos = new Vec3(this.worldPosition.x * scale, this.worldPosition.y, this.worldPosition.z * scale);
    return new CommandSourceStack(this.source, pos, this.rotation, level, this.permissions, this.textName, this.displayName, this.server, this.entity, this.silent, this.resultCallback, this.anchor, this.signingContext, this.chatMessageChainer);
  }
  
  public CommandSourceStack facing(Entity entity, EntityAnchorArgument.Anchor anchor) {
    return facing(anchor.apply(entity));
  }
  
  public CommandSourceStack facing(Vec3 pos) {
    Vec3 from = this.anchor.apply(this);
    double xd = pos.x - from.x;
    double yd = pos.y - from.y;
    double zd = pos.z - from.z;
    double sd = Math.sqrt(xd * xd + zd * zd);
    float xRot = Mth.wrapDegrees((float)-(Mth.atan2(yd, sd) * 57.2957763671875D));
    float yRot = Mth.wrapDegrees((float)(Mth.atan2(zd, xd) * 57.2957763671875D) - 90.0F);
    return withRotation(new Vec2(xRot, yRot));
  }
  
  public CommandSourceStack withSigningContext(CommandSigningContext signingContext, TaskChainer chatMessageChainer) {
    if (signingContext == this.signingContext && chatMessageChainer == this.chatMessageChainer)
      return this; 
    return new CommandSourceStack(this.source, this.worldPosition, this.rotation, this.level, this.permissions, this.textName, this.displayName, this.server, this.entity, this.silent, this.resultCallback, this.anchor, signingContext, chatMessageChainer);
  }
  
  public Component getDisplayName() {
    return this.displayName;
  }
  
  public String getTextName() {
    return this.textName;
  }
  
  public PermissionSet permissions() {
    return this.permissions;
  }
  
  public Vec3 getPosition() {
    return this.worldPosition;
  }
  
  public ServerLevel getLevel() {
    return this.level;
  }
  
  public Entity getEntity() {
    return this.entity;
  }
  
  public Entity getEntityOrException() throws CommandSyntaxException {
    if (this.entity == null)
      throw ERROR_NOT_ENTITY.create(); 
    return this.entity;
  }
  
  public ServerPlayer getPlayerOrException() throws CommandSyntaxException {
    Entity entity = this.entity;
    if (entity instanceof ServerPlayer) {
      ServerPlayer player = (ServerPlayer)entity;
      return player;
    } 
    throw ERROR_NOT_PLAYER.create();
  }
  
  public ServerPlayer getPlayer() {
    Entity entity = this.entity;
    ServerPlayer player = (ServerPlayer)entity;
    return (entity instanceof ServerPlayer) ? player : null;
  }
  
  public boolean isPlayer() {
    return this.entity instanceof ServerPlayer;
  }
  
  public Vec2 getRotation() {
    return this.rotation;
  }
  
  public MinecraftServer getServer() {
    return this.server;
  }
  
  public EntityAnchorArgument.Anchor getAnchor() {
    return this.anchor;
  }
  
  public CommandSigningContext getSigningContext() {
    return this.signingContext;
  }
  
  public TaskChainer getChatMessageChainer() {
    return this.chatMessageChainer;
  }
  
  public boolean shouldFilterMessageTo(ServerPlayer receiver) {
    ServerPlayer player = getPlayer();
    if (receiver == player)
      return false; 
    return ((player != null && player.isTextFilteringEnabled()) || receiver.isTextFilteringEnabled());
  }
  
  public void sendChatMessage(OutgoingChatMessage message, boolean filtered, ChatType.Bound chatType) {
    if (this.silent)
      return; 
    ServerPlayer player = getPlayer();
    if (player != null) {
      player.sendChatMessage(message, filtered, chatType);
    } else {
      this.source.sendSystemMessage(chatType.decorate(message.content()));
    } 
  }
  
  public void sendSystemMessage(Component message) {
    if (this.silent)
      return; 
    ServerPlayer player = getPlayer();
    if (player != null) {
      player.sendSystemMessage(message);
    } else {
      this.source.sendSystemMessage(message);
    } 
  }
  
  public void sendSuccess(Supplier<Component> messageSupplier, boolean broadcast) {
    boolean shouldSendSystemMessage = (this.source.acceptsSuccess() && !this.silent);
    boolean shouldBroadcast = (broadcast && this.source.shouldInformAdmins() && !this.silent);
    if (!shouldSendSystemMessage && !shouldBroadcast)
      return; 
    Component message = messageSupplier.get();
    if (shouldSendSystemMessage)
      this.source.sendSystemMessage(message); 
    if (shouldBroadcast)
      broadcastToAdmins(message); 
  }
  
  private void broadcastToAdmins(Component message) {
    Component broadcast = Component.translatable("chat.type.admin", new Object[] { getDisplayName(), message }).withStyle(new ChatFormatting[] { ChatFormatting.GRAY, ChatFormatting.ITALIC });
    GameRules gameRules = this.level.getGameRules();
    if (gameRules.get(GameRules.SEND_COMMAND_FEEDBACK))
      for (ServerPlayer player : this.server.getPlayerList().getPlayers()) {
        if (player.commandSource() != this.source && this.server.getPlayerList().isOp(player.nameAndId()))
          player.sendSystemMessage(broadcast); 
      }  
    if (this.source != this.server && gameRules.get(GameRules.LOG_ADMIN_COMMANDS))
      this.server.sendSystemMessage(broadcast); 
  }
  
  public void sendFailure(Component message) {
    if (this.source.acceptsFailure() && !this.silent)
      this.source.sendSystemMessage(Component.empty().append(message).withStyle(ChatFormatting.RED)); 
  }
  
  public CommandResultCallback callback() {
    return this.resultCallback;
  }
  
  public Collection<String> getOnlinePlayerNames() {
    return Lists.newArrayList(this.server.getPlayerNames());
  }
  
  public Collection<String> getAllTeams() {
    return this.server.getScoreboard().getTeamNames();
  }
  
  public Stream<Identifier> getAvailableSounds() {
    return BuiltInRegistries.SOUND_EVENT.stream().map(SoundEvent::location);
  }
  
  public CompletableFuture<Suggestions> customSuggestion(CommandContext<?> context) {
    return Suggestions.empty();
  }
  
  public CompletableFuture<Suggestions> suggestRegistryElements(ResourceKey<? extends Registry<?>> key, SharedSuggestionProvider.ElementSuggestionType elements, SuggestionsBuilder builder, CommandContext<?> context) {
    if (key == Registries.RECIPE)
      return SharedSuggestionProvider.suggestResource(this.server.getRecipeManager().getRecipes().stream().map(e -> e.id().identifier()), builder); 
    if (key == Registries.ADVANCEMENT) {
      Collection<AdvancementHolder> advancements = this.server.getAdvancements().getAllAdvancements();
      return SharedSuggestionProvider.suggestResource(advancements.stream().map(AdvancementHolder::id), builder);
    } 
    return getLookup(key).map(registry -> {
          suggestRegistryElements(registry, elements, builder);
          return builder.buildFuture();
        }).orElseGet(Suggestions::empty);
  }
  
  private Optional<? extends HolderLookup<?>> getLookup(ResourceKey<? extends Registry<?>> key) {
    Optional<? extends Registry<?>> lookup = registryAccess().lookup(key);
    if (lookup.isPresent())
      return (Optional)lookup; 
    return (Optional)this.server.reloadableRegistries().lookup().lookup(key);
  }
  
  public Set<ResourceKey<Level>> levels() {
    return this.server.levelKeys();
  }
  
  public RegistryAccess registryAccess() {
    return this.server.registryAccess();
  }
  
  public FeatureFlagSet enabledFeatures() {
    return this.level.enabledFeatures();
  }
  
  public CommandDispatcher<CommandSourceStack> dispatcher() {
    return getServer().getFunctions().getDispatcher();
  }
  
  public void handleError(CommandExceptionType type, Message message, boolean forked, TraceCallbacks tracer) {
    if (tracer != null)
      tracer.onError(message.getString()); 
    if (!forked)
      sendFailure(ComponentUtils.fromMessage(message)); 
  }
  
  public boolean isSilent() {
    return this.silent;
  }
}
