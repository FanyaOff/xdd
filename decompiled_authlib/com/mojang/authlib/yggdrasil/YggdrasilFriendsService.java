package com.mojang.authlib.yggdrasil;

import com.mojang.authlib.Environment;
import com.mojang.authlib.HttpAuthenticationService;
import com.mojang.authlib.exceptions.MinecraftClientException;
import com.mojang.authlib.exceptions.MinecraftClientHttpException;
import com.mojang.authlib.minecraft.client.MinecraftClient;
import com.mojang.authlib.yggdrasil.request.FriendActionRequest;
import com.mojang.authlib.yggdrasil.request.JoinInfoUpdate;
import com.mojang.authlib.yggdrasil.request.PresenceRequest;
import com.mojang.authlib.yggdrasil.request.UpdateType;
import com.mojang.authlib.yggdrasil.request.UserAttributesRequest;
import com.mojang.authlib.yggdrasil.response.FriendData;
import com.mojang.authlib.yggdrasil.response.FriendsListResponse;
import com.mojang.authlib.yggdrasil.response.PresenceResponse;
import com.mojang.authlib.yggdrasil.response.PresenceStatus;
import com.mojang.authlib.yggdrasil.response.UserAttributesResponse;
import java.net.Proxy;
import java.net.URL;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class YggdrasilFriendsService implements FriendsService {
   private static final Logger LOGGER = LoggerFactory.getLogger(YggdrasilFriendsService.class);
   private static final int HTTP_TOO_MANY_REQUESTS = 429;
   private static final long REQUEST_COOLDOWN_SECONDS = 10L;
   private final URL routeFriends;
   private final URL routePrivileges;
   private final URL routePresence;
   private final MinecraftClient minecraftClient;
   @Nullable
   private String friendsEtag;
   private FriendData friendsCache = FriendData.empty();
   @Nullable
   private String presenceEtag;
   private PresenceResponse presenceCache = PresenceResponse.empty();
   private final AtomicBoolean requestPending = new AtomicBoolean();
   @Nullable
   private Instant requestCooldown;

   public YggdrasilFriendsService(String accessToken, Proxy proxy, Environment env) {
      this.minecraftClient = new MinecraftClient(accessToken, proxy);
      this.routeFriends = HttpAuthenticationService.constantURL(env.servicesHost() + "/friends");
      this.routePrivileges = HttpAuthenticationService.constantURL(env.servicesHost() + "/player/attributes");
      this.routePresence = HttpAuthenticationService.constantURL(env.servicesHost() + "/presence");
   }

   @Override
   public FriendsService.ResultCode getFriendData(Consumer<FriendData> friendData) {
      boolean isRequesting = this.requestPending.getAndSet(true);
      if (!isRequesting) {
         FriendsService.ResultCode resultCode;
         if (this.canMakeRequest()) {
            this.requestCooldown = Instant.now().plusSeconds(10L);
            resultCode = this.requestFriendData(friendData);
         } else {
            friendData.accept(this.friendsCache);
            resultCode = FriendsService.ResultCode.SUCCESS;
         }

         this.requestPending.set(false);
         return resultCode;
      } else {
         while (isRequesting) {
            Thread.yield();
            isRequesting = this.requestPending.get();
         }

         friendData.accept(this.friendsCache);
         return FriendsService.ResultCode.SUCCESS;
      }
   }

   private FriendsService.ResultCode requestFriendData(Consumer<FriendData> friendData) {
      try {
         MinecraftClient.ETaggedResponse<FriendsListResponse> response = this.minecraftClient
            .getWithEtag(this.routeFriends, FriendsListResponse.class, this.friendsEtag);
         FriendsListResponse body = response.body();
         if (body == null) {
            friendData.accept(this.friendsCache);
            return FriendsService.ResultCode.SUCCESS;
         } else {
            this.friendsCache = new FriendData(
               body.friends() != null ? List.copyOf(body.friends()) : List.of(),
               body.incomingRequests() != null ? List.copyOf(body.incomingRequests()) : List.of(),
               body.outgoingRequests() != null ? List.copyOf(body.outgoingRequests()) : List.of()
            );
            this.friendsEtag = response.etag();
            friendData.accept(this.friendsCache);
            return FriendsService.ResultCode.SUCCESS;
         }
      } catch (MinecraftClientHttpException e) {
         FriendsService.ResultCode resultCode = this.handleHttpError(e);
         friendData.accept(this.friendsCache);
         return resultCode;
      } catch (MinecraftClientException e) {
         friendData.accept(this.friendsCache);
         return FriendsService.ResultCode.ERROR;
      }
   }

   private boolean canMakeRequest() {
      return this.requestCooldown == null || Instant.now().isAfter(this.requestCooldown);
   }

   @Override
   public FriendsService.ResultCode removeFriend(UUID playerID) {
      return this.putFriendAction(FriendActionRequest.byId(playerID, UpdateType.REMOVE));
   }

   @Override
   public FriendsService.ResultCode acceptIncomingFriendRequest(UUID id) {
      return this.putFriendAction(FriendActionRequest.byId(id, UpdateType.ADD));
   }

   @Override
   public FriendsService.ResultCode declineIncomingFriendRequest(UUID id) {
      return this.putFriendAction(FriendActionRequest.byId(id, UpdateType.REMOVE));
   }

   @Override
   public FriendsService.ResultCode sendFriendRequest(String name) {
      return this.putFriendAction(FriendActionRequest.byName(name, UpdateType.ADD));
   }

   @Override
   public FriendsService.ResultCode sendFriendRequest(UUID playerID) {
      return this.putFriendAction(FriendActionRequest.byId(playerID, UpdateType.ADD));
   }

   @Override
   public FriendsService.ResultCode revokeOutgoingFriendRequest(UUID id) {
      return this.putFriendAction(FriendActionRequest.byId(id, UpdateType.REMOVE));
   }

   @Override
   public FriendsService.ResultCode updateFriendSettings(boolean enableFriendlist, boolean enableFriendInvites) {
      try {
         UserAttributesRequest.FriendsPreferences friendsPreferences = new UserAttributesRequest.FriendsPreferences(
            enableFriendlist ? ToggleValue.ENABLED : ToggleValue.DISABLED, enableFriendInvites ? ToggleValue.ENABLED : ToggleValue.DISABLED
         );
         UserAttributesRequest request = new UserAttributesRequest(null, friendsPreferences);
         this.minecraftClient.post(this.routePrivileges, request, UserAttributesResponse.class);
      } catch (MinecraftClientHttpException e) {
         return this.handleHttpError(e);
      } catch (MinecraftClientException e) {
         return FriendsService.ResultCode.ERROR;
      }

      return FriendsService.ResultCode.SUCCESS;
   }

   private FriendsService.ResultCode putFriendAction(FriendActionRequest request) {
      try {
         FriendsListResponse response = this.minecraftClient.put(this.routeFriends, request, FriendsListResponse.class);
         if (response != null) {
            this.requestCooldown = Instant.now().plusSeconds(10L);
            this.friendsEtag = null;
            this.friendsCache = new FriendData(
               response.friends() != null ? List.copyOf(response.friends()) : List.of(),
               response.incomingRequests() != null ? List.copyOf(response.incomingRequests()) : List.of(),
               response.outgoingRequests() != null ? List.copyOf(response.outgoingRequests()) : List.of()
            );
         }
      } catch (MinecraftClientHttpException e) {
         return this.handleHttpError(e);
      } catch (MinecraftClientException e) {
         return FriendsService.ResultCode.ERROR;
      }

      return FriendsService.ResultCode.SUCCESS;
   }

   @Override
   public PresenceResponse presence(String status, @Nullable JoinInfoUpdate joinInfoUpdate) {
      try {
         MinecraftClient.ETaggedResponse<PresenceResponse> response = this.minecraftClient
            .postWithEtag(this.routePresence, new PresenceRequest(PresenceStatus.valueOf(status), joinInfoUpdate), PresenceResponse.class, this.presenceEtag);
         PresenceResponse body = response.body();
         if (body == null) {
            this.presenceEtag = response.etag();
            return this.presenceCache;
         } else {
            PresenceResponse responseToCache = body.presence() == null ? PresenceResponse.empty() : new PresenceResponse(List.copyOf(body.presence()));
            this.presenceEtag = response.etag();
            this.presenceCache = responseToCache;
            return responseToCache;
         }
      } catch (MinecraftClientHttpException e) {
         this.handleHttpError(e);
         return this.presenceCache;
      } catch (MinecraftClientException e) {
         return this.presenceCache;
      }
   }

   private FriendsService.ResultCode handleHttpError(MinecraftClientHttpException e) {
      int status = e.getStatus();
      if (status == 429) {
         LOGGER.warn("Friends service rate-limited (429) — back off before retrying");
         return FriendsService.ResultCode.TOO_MANY_REQUESTS;
      } else if (status >= 500) {
         LOGGER.warn("Friends service unavailable ({}) — retry later", status);
         return FriendsService.ResultCode.SERVICE_NOT_AVAILABLE;
      } else if (status == 403) {
         LOGGER.warn("Friends service forbidden (403) — user may lack an active profile");
         return FriendsService.ResultCode.FORBIDDEN;
      } else if (status == 400) {
         LOGGER.warn("Friends service forbidden (400) — Name or profile does not exist");
         return FriendsService.ResultCode.UNKNOWN_PROFILE;
      } else {
         LOGGER.debug("Friends service returned HTTP {} — {}", status, e.getMessage());
         return FriendsService.ResultCode.ERROR;
      }
   }
}
