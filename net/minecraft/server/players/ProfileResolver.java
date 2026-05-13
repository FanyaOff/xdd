package net.minecraft.server.players;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftSessionService;
import com.mojang.authlib.yggdrasil.ProfileResult;
import com.mojang.datafixers.util.Either;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.util.StringUtil;

public interface ProfileResolver {
  Optional<GameProfile> fetchByName(String paramString);
  
  Optional<GameProfile> fetchById(UUID paramUUID);
  
  default Optional<GameProfile> fetchByNameOrId(Either<String, UUID> nameOrId) {
    return (Optional<GameProfile>)nameOrId.map(this::fetchByName, this::fetchById);
  }
  
  public static class Cached implements ProfileResolver {
    private final LoadingCache<UUID, Optional<GameProfile>> profileCacheById = CacheBuilder.newBuilder()
      .expireAfterAccess(Duration.ofMinutes(10L))
      .maximumSize(256L)
      .build(new CacheLoader<>(this) {
          public Optional<GameProfile> load(UUID profileId) {
            ProfileResult result = sessionService.fetchProfile(profileId, true);
            return Optional.<ProfileResult>ofNullable(result).map(ProfileResult::profile);
          }
        });
    
    private final LoadingCache<String, Optional<GameProfile>> profileCacheByName = CacheBuilder.newBuilder()
      .expireAfterAccess(Duration.ofMinutes(10L))
      .maximumSize(256L)
      .build(new CacheLoader<>() {
          public Optional<GameProfile> load(String name) {
            return 
              nameToIdCache.get(name)
              .flatMap(nameAndId -> Cached.this.profileCacheById.getUnchecked(nameAndId.id()));
          }
        });
    
    public Cached(final MinecraftSessionService sessionService, final UserNameToIdResolver nameToIdCache) {}
    
    public Optional<GameProfile> fetchByName(String name) {
      if (StringUtil.isValidPlayerName(name))
        return (Optional<GameProfile>)this.profileCacheByName.getUnchecked(name); 
      return Optional.empty();
    }
    
    public Optional<GameProfile> fetchById(UUID id) {
      return (Optional<GameProfile>)this.profileCacheById.getUnchecked(id);
    }
  }
}
