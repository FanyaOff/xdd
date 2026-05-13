package com.mojang.authlib.yggdrasil;

import com.mojang.authlib.yggdrasil.request.JoinInfoUpdate;
import com.mojang.authlib.yggdrasil.response.FriendData;
import com.mojang.authlib.yggdrasil.response.PresenceResponse;
import java.util.UUID;
import java.util.function.Consumer;
import javax.annotation.Nullable;

public interface FriendsService {
   FriendsService.ResultCode getFriendData(Consumer<FriendData> var1);

   FriendsService.ResultCode removeFriend(UUID var1);

   FriendsService.ResultCode acceptIncomingFriendRequest(UUID var1);

   FriendsService.ResultCode declineIncomingFriendRequest(UUID var1);

   FriendsService.ResultCode sendFriendRequest(String var1);

   FriendsService.ResultCode sendFriendRequest(UUID var1);

   FriendsService.ResultCode revokeOutgoingFriendRequest(UUID var1);

   FriendsService.ResultCode updateFriendSettings(boolean var1, boolean var2);

   PresenceResponse presence(String var1, @Nullable JoinInfoUpdate var2);

   record PlayerData(UUID id, String name) {
   }

   enum ResultCode {
      SUCCESS,
      ERROR,
      SERVICE_NOT_AVAILABLE,
      TOO_MANY_REQUESTS,
      FORBIDDEN,
      UPGRADE_NEEDED,
      CONNECTION_ISSUE,
      TEMPORARY_UNAVAILABLE,
      UNKNOWN_PROFILE,
      GENERIC_ERROR;
   }
}
