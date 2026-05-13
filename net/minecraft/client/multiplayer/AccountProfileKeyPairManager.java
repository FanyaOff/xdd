package net.minecraft.client.multiplayer;

import com.google.common.base.Strings;
import com.google.gson.JsonElement;
import com.mojang.authlib.minecraft.InsecurePublicKeyException;
import com.mojang.authlib.minecraft.UserApiService;
import com.mojang.authlib.yggdrasil.response.KeyPairResponse;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.PublicKey;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.SharedConstants;
import net.minecraft.util.Crypt;
import net.minecraft.util.CryptException;
import net.minecraft.util.StrictJsonParser;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.ProfileKeyPair;
import net.minecraft.world.entity.player.ProfilePublicKey;
import org.slf4j.Logger;

public class AccountProfileKeyPairManager implements ProfileKeyPairManager {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final Duration MINIMUM_PROFILE_KEY_REFRESH_INTERVAL = Duration.ofHours(1L);
  
  private static final Path PROFILE_KEY_PAIR_DIR = Path.of("profilekeys");
  
  private final UserApiService userApiService;
  
  private final Path profileKeyPairPath;
  
  private CompletableFuture<Optional<ProfileKeyPair>> keyPair = CompletableFuture.completedFuture(Optional.empty());
  
  private Instant nextProfileKeyRefreshTime = Instant.EPOCH;
  
  public AccountProfileKeyPairManager(UserApiService userApiService, UUID profileId, Path gameDirectory) {
    this.userApiService = userApiService;
    this.profileKeyPairPath = gameDirectory.resolve(PROFILE_KEY_PAIR_DIR).resolve(String.valueOf(profileId) + ".json");
  }
  
  public CompletableFuture<Optional<ProfileKeyPair>> prepareKeyPair() {
    this.nextProfileKeyRefreshTime = Instant.now().plus(MINIMUM_PROFILE_KEY_REFRESH_INTERVAL);
    this.keyPair = this.keyPair.thenCompose(this::readOrFetchProfileKeyPair);
    return this.keyPair;
  }
  
  public boolean shouldRefreshKeyPair() {
    if (this.keyPair.isDone() && Instant.now().isAfter(this.nextProfileKeyRefreshTime))
      return this.keyPair.join().map(ProfileKeyPair::dueRefresh).orElse(Boolean.valueOf(true)); 
    return false;
  }
  
  private CompletableFuture<Optional<ProfileKeyPair>> readOrFetchProfileKeyPair(Optional<ProfileKeyPair> cachedKeyPair) {
    return CompletableFuture.supplyAsync(() -> {
          if (cachedKeyPair.isPresent() && !cachedKeyPair.get().dueRefresh()) {
            if (!SharedConstants.IS_RUNNING_IN_IDE)
              writeProfileKeyPair(null); 
            return cachedKeyPair;
          } 
          try {
            ProfileKeyPair fetchedKeyPair = fetchProfileKeyPair(this.userApiService);
            writeProfileKeyPair(fetchedKeyPair);
            return Optional.ofNullable(fetchedKeyPair);
          } catch (IOException|CryptException|com.mojang.authlib.exceptions.MinecraftClientException e) {
            LOGGER.error("Failed to retrieve profile key pair", (Throwable)e);
            writeProfileKeyPair(null);
            return cachedKeyPair;
          } 
        }, Util.nonCriticalIoPool());
  }
  
  private Optional<ProfileKeyPair> readProfileKeyPair() {
    if (Files.notExists(this.profileKeyPairPath))
      return Optional.empty(); 
    try (BufferedReader bufferedReader = Files.newBufferedReader(this.profileKeyPairPath)) {
      return ProfileKeyPair.CODEC.parse((DynamicOps)JsonOps.INSTANCE, StrictJsonParser.parse(bufferedReader)).result();
    } catch (Exception e) {
      LOGGER.error("Failed to read profile key pair file {}", this.profileKeyPairPath, e);
      return Optional.empty();
    } 
  }
  
  private void writeProfileKeyPair(ProfileKeyPair profileKeyPair) {
    try {
      Files.deleteIfExists(this.profileKeyPairPath);
    } catch (IOException e) {
      LOGGER.error("Failed to delete profile key pair file {}", this.profileKeyPairPath, e);
    } 
    if (profileKeyPair == null)
      return; 
    if (!SharedConstants.IS_RUNNING_IN_IDE)
      return; 
    ProfileKeyPair.CODEC.encodeStart((DynamicOps)JsonOps.INSTANCE, profileKeyPair).ifSuccess(jsonStr -> {
          try {
            Files.createDirectories(this.profileKeyPairPath.getParent());
            Files.writeString(this.profileKeyPairPath, jsonStr.toString());
          } catch (Exception e) {
            LOGGER.error("Failed to write profile key pair file {}", this.profileKeyPairPath, e);
          } 
        });
  }
  
  private ProfileKeyPair fetchProfileKeyPair(UserApiService userApiService) throws CryptException, IOException {
    KeyPairResponse keyPair = userApiService.getKeyPair();
    if (keyPair != null) {
      ProfilePublicKey.Data publicKeyData = parsePublicKey(keyPair);
      return new ProfileKeyPair(
          Crypt.stringToPemRsaPrivateKey(keyPair.keyPair().privateKey()), new ProfilePublicKey(publicKeyData), 
          
          Instant.parse(keyPair.refreshedAfter()));
    } 
    return null;
  }
  
  private static ProfilePublicKey.Data parsePublicKey(KeyPairResponse response) throws CryptException {
    KeyPairResponse.KeyPair keyPair = response.keyPair();
    if (keyPair == null || Strings.isNullOrEmpty(keyPair.publicKey()) || response.publicKeySignature() == null || (response.publicKeySignature().array()).length == 0)
      throw new CryptException(new InsecurePublicKeyException.MissingException("Missing public key")); 
    try {
      Instant expiresAt = Instant.parse(response.expiresAt());
      PublicKey key = Crypt.stringToRsaPublicKey(keyPair.publicKey());
      ByteBuffer signature = response.publicKeySignature();
      return new ProfilePublicKey.Data(expiresAt, key, signature.array());
    } catch (DateTimeException|IllegalArgumentException e) {
      throw new CryptException(e);
    } 
  }
}
