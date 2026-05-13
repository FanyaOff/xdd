package com.mojang.authlib.yggdrasil.response;

import com.google.gson.annotations.SerializedName;
import com.mojang.authlib.yggdrasil.FriendsService;
import java.util.List;

public record FriendRequestsResponse(@SerializedName("requests") List<FriendsService.PlayerData> requests) {
}
