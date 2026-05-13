package net.minecraft.client.entity;

import com.mojang.logging.LogUtils;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;

public class ClientMannequin extends Mannequin implements ClientAvatarEntity {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  public static final PlayerSkin DEFAULT_SKIN = DefaultPlayerSkin.get(Mannequin.DEFAULT_PROFILE.partialProfile());
  
  private final ClientAvatarState avatarState = new ClientAvatarState();
  
  private CompletableFuture<Optional<PlayerSkin>> skinLookup;
  
  private PlayerSkin skin = DEFAULT_SKIN;
  
  private final PlayerSkinRenderCache skinRenderCache;
  
  public static void registerOverrides(PlayerSkinRenderCache cache) {
    Mannequin.constructor = ((type, level) -> (level instanceof net.minecraft.client.multiplayer.ClientLevel) ? 
      new ClientMannequin(level, cache) : 
      new Mannequin(type, level));
  }
  
  public ClientMannequin(Level level, PlayerSkinRenderCache skinRenderCache) {
    super(level);
    this.skinRenderCache = skinRenderCache;
  }
  
  public void tick() {
    super.tick();
    this.avatarState.tick(position(), getDeltaMovement());
    if (this.skinLookup != null && this.skinLookup.isDone())
      try {
        this.skinLookup.get().ifPresent(this::setSkin);
        this.skinLookup = null;
      } catch (Exception e) {
        LOGGER.error("Error when trying to look up skin", (Throwable)e);
      }  
  }
  
  public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
    super.onSyncedDataUpdated(accessor);
    if (accessor.equals(DATA_PROFILE))
      updateSkin(); 
  }
  
  private void updateSkin() {
    if (this.skinLookup != null) {
      CompletableFuture<Optional<PlayerSkin>> future = this.skinLookup;
      this.skinLookup = null;
      future.cancel(false);
    } 
    this.skinLookup = this.skinRenderCache.lookup(getProfile()).thenApply(info -> info.map(PlayerSkinRenderCache.RenderInfo::playerSkin));
  }
  
  public ClientAvatarState avatarState() {
    return this.avatarState;
  }
  
  public PlayerSkin getSkin() {
    return this.skin;
  }
  
  private void setSkin(PlayerSkin skin) {
    this.skin = skin;
  }
  
  public Component belowNameDisplay() {
    return getDescription();
  }
  
  public Parrot.Variant getParrotVariantOnShoulder(boolean left) {
    return null;
  }
  
  public boolean showExtraEars() {
    return false;
  }
}
