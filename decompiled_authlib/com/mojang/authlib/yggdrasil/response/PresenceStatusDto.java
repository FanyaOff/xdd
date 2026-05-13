package com.mojang.authlib.yggdrasil.response;

import java.time.Instant;
import java.util.UUID;
import javax.annotation.Nullable;

public record PresenceStatusDto(UUID profileId, UUID pmid, PresenceStatus status, @Nullable PresenceStatusDto.JoinInfo joinInfo, Instant lastUpdated) {
   public record JoinInfo(String value, boolean invited) {
   }
}
