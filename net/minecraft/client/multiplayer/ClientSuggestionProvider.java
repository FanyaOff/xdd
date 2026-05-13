package net.minecraft.client.multiplayer;

import com.google.common.collect.Lists;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.protocol.game.ClientboundCustomChatCompletionsPacket;
import net.minecraft.network.protocol.game.ServerboundCommandSuggestionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class ClientSuggestionProvider implements SharedSuggestionProvider {
  private final ClientPacketListener connection;
  
  private final Minecraft minecraft;
  
  private int pendingSuggestionsId = -1;
  
  private CompletableFuture<Suggestions> pendingSuggestionsFuture;
  
  private final Set<String> customCompletionSuggestions = new HashSet<>();
  
  private final PermissionSet permissions;
  
  public ClientSuggestionProvider(ClientPacketListener connection, Minecraft minecraft, PermissionSet permissions) {
    this.connection = connection;
    this.minecraft = minecraft;
    this.permissions = permissions;
  }
  
  public Collection<String> getOnlinePlayerNames() {
    List<String> result = Lists.newArrayList();
    for (PlayerInfo info : this.connection.getOnlinePlayers())
      result.add(info.getProfile().name()); 
    return result;
  }
  
  public Collection<String> getCustomTabSuggestions() {
    if (this.customCompletionSuggestions.isEmpty())
      return getOnlinePlayerNames(); 
    Set<String> result = new HashSet<>(getOnlinePlayerNames());
    result.addAll(this.customCompletionSuggestions);
    return result;
  }
  
  public Collection<String> getSelectedEntities() {
    if (this.minecraft.hitResult != null && this.minecraft.hitResult.getType() == HitResult.Type.ENTITY)
      return Collections.singleton(((EntityHitResult)this.minecraft.hitResult).getEntity().getStringUUID()); 
    return Collections.emptyList();
  }
  
  public Collection<String> getAllTeams() {
    return this.connection.scoreboard().getTeamNames();
  }
  
  public Stream<Identifier> getAvailableSounds() {
    return this.minecraft.getSoundManager().getAvailableSounds().stream();
  }
  
  public PermissionSet permissions() {
    return this.permissions;
  }
  
  public CompletableFuture<Suggestions> suggestRegistryElements(ResourceKey<? extends Registry<?>> key, SharedSuggestionProvider.ElementSuggestionType elements, SuggestionsBuilder builder, CommandContext<?> context) {
    return registryAccess().lookup(key).map(registry -> {
          suggestRegistryElements(registry, elements, builder);
          return builder.buildFuture();
        }).orElseGet(() -> customSuggestion(context));
  }
  
  public CompletableFuture<Suggestions> customSuggestion(CommandContext<?> context) {
    if (this.pendingSuggestionsFuture != null)
      this.pendingSuggestionsFuture.cancel(false); 
    this.pendingSuggestionsFuture = new CompletableFuture<>();
    int id = ++this.pendingSuggestionsId;
    this.connection.send(new ServerboundCommandSuggestionPacket(id, context.getInput()));
    return this.pendingSuggestionsFuture;
  }
  
  private static String prettyPrint(double value) {
    return String.format(Locale.ROOT, "%.2f", value);
  }
  
  private static String prettyPrint(int value) {
    return Integer.toString(value);
  }
  
  public Collection<SharedSuggestionProvider.TextCoordinates> getRelevantCoordinates() {
    HitResult hitResult = this.minecraft.hitResult;
    if (hitResult == null || hitResult.getType() != HitResult.Type.BLOCK)
      return SharedSuggestionProvider.super.getRelevantCoordinates(); 
    BlockPos pos = ((BlockHitResult)hitResult).getBlockPos();
    return Collections.singleton(new SharedSuggestionProvider.TextCoordinates(prettyPrint(pos.getX()), prettyPrint(pos.getY()), prettyPrint(pos.getZ())));
  }
  
  public Collection<SharedSuggestionProvider.TextCoordinates> getAbsoluteCoordinates() {
    HitResult hitResult = this.minecraft.hitResult;
    if (hitResult == null || hitResult.getType() != HitResult.Type.BLOCK)
      return SharedSuggestionProvider.super.getAbsoluteCoordinates(); 
    Vec3 pos = hitResult.getLocation();
    return Collections.singleton(new SharedSuggestionProvider.TextCoordinates(prettyPrint(pos.x), prettyPrint(pos.y), prettyPrint(pos.z)));
  }
  
  public Set<ResourceKey<Level>> levels() {
    return this.connection.levels();
  }
  
  public RegistryAccess registryAccess() {
    return this.connection.registryAccess();
  }
  
  public FeatureFlagSet enabledFeatures() {
    return this.connection.enabledFeatures();
  }
  
  public void completeCustomSuggestions(int id, Suggestions result) {
    if (id == this.pendingSuggestionsId) {
      this.pendingSuggestionsFuture.complete(result);
      this.pendingSuggestionsFuture = null;
      this.pendingSuggestionsId = -1;
    } 
  }
  
  public void modifyCustomCompletions(ClientboundCustomChatCompletionsPacket.Action action, List<String> entries) {
    switch (action) {
      case ADD:
        this.customCompletionSuggestions.addAll(entries);
        break;
      case REMOVE:
        Objects.requireNonNull(this.customCompletionSuggestions);
        entries.forEach(this.customCompletionSuggestions::remove);
        break;
      case SET:
        this.customCompletionSuggestions.clear();
        this.customCompletionSuggestions.addAll(entries);
        break;
    } 
  }
}
