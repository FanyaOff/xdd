package com.mojang.authlib.yggdrasil.request;

import com.google.gson.annotations.SerializedName;
import com.mojang.authlib.yggdrasil.ToggleValue;
import javax.annotation.Nullable;

public record UserAttributesRequest(
   @Nullable @SerializedName("profanityFilterPreferences") UserAttributesRequest.ProfanityFilterPreferences profanityFilterPreferences,
   @Nullable @SerializedName("friendsPreferences") UserAttributesRequest.FriendsPreferences friendsPreferences
) {
   public record FriendsPreferences(@SerializedName("friends") ToggleValue friends, @SerializedName("acceptInvites") ToggleValue acceptInvites) {
   }

   public record ProfanityFilterPreferences(@SerializedName("profanityFilterOn") boolean enabled) {
   }
}
