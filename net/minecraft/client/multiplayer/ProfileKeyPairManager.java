package net.minecraft.client.multiplayer;

import com.mojang.authlib.minecraft.UserApiService;
import java.nio.file.Path;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.User;
import net.minecraft.world.entity.player.ProfileKeyPair;

public interface ProfileKeyPairManager {
  public static final ProfileKeyPairManager EMPTY_KEY_MANAGER = new ProfileKeyPairManager() {
      public CompletableFuture<Optional<ProfileKeyPair>> prepareKeyPair() {
        return CompletableFuture.completedFuture(Optional.empty());
      }
      
      public boolean shouldRefreshKeyPair() {
        return false;
      }
    };
  
  static ProfileKeyPairManager create(UserApiService userApiService, User user, Path gameDirectory) {
    return new AccountProfileKeyPairManager(userApiService, user.getProfileId(), gameDirectory);
  }
  
  CompletableFuture<Optional<ProfileKeyPair>> prepareKeyPair();
  
  boolean shouldRefreshKeyPair();
}
