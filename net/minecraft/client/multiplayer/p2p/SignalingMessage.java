package net.minecraft.client.multiplayer.p2p;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.onvoid.webrtc.RTCIceCandidate;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.util.StringRepresentable;
import org.jspecify.annotations.Nullable;

public record SignalingMessage(SignalingMessage.Type type, String sessionId, @Nullable String sdp, SignalingMessage.WebRtc.@Nullable Candidate iceCandidate) {
   public static final Codec<SignalingMessage> CODEC = RecordCodecBuilder.create(
      i -> i.group(
            SignalingMessage.Type.CODEC.fieldOf("type").forGetter(SignalingMessage::type),
            Codec.STRING.fieldOf("sessionId").forGetter(SignalingMessage::sessionId),
            Codec.STRING.optionalFieldOf("sdp").forGetter(m -> Optional.ofNullable(m.sdp())),
            SignalingMessage.WebRtc.Candidate.CODEC.optionalFieldOf("iceCandidate").forGetter(m -> Optional.ofNullable(m.iceCandidate()))
         )
         .apply(
            i,
            (type, sessionId, sdp, iceCandidate) -> new SignalingMessage(
               type, sessionId, (String)sdp.orElse(null), (SignalingMessage.WebRtc.Candidate)iceCandidate.orElse(null)
            )
         )
   );

   public static SignalingMessage joinRequest(final String sessionId) {
      return from(new SignalingMessage.FriendJoin.Request(sessionId));
   }

   public static SignalingMessage joinAccepted(final String sessionId) {
      return from(new SignalingMessage.FriendJoin.Accepted(sessionId));
   }

   public static SignalingMessage joinRejected(final String sessionId) {
      return from(new SignalingMessage.FriendJoin.Rejected(sessionId));
   }

   public static SignalingMessage inviteDeclined() {
      return from(SignalingMessage.FriendJoin.InviteDeclined.INSTANCE);
   }

   public static SignalingMessage offer(final String sessionId, final String sdp) {
      return from(new SignalingMessage.WebRtc.Offer(sessionId, sdp));
   }

   public static SignalingMessage answer(final String sessionId, final String sdp) {
      return from(new SignalingMessage.WebRtc.Answer(sessionId, sdp));
   }

   public static SignalingMessage iceCandidate(final String sessionId, final RTCIceCandidate candidate) {
      return from(new SignalingMessage.WebRtc.IceCandidate(sessionId, SignalingMessage.WebRtc.Candidate.from(candidate)));
   }

   private static SignalingMessage from(final SignalingMessage.Payload payload) {
      return switch (payload) {
         case SignalingMessage.FriendJoin.Request m -> new SignalingMessage(SignalingMessage.Type.JOIN_REQUEST, m.sessionId(), null, null);
         case SignalingMessage.FriendJoin.Accepted m -> new SignalingMessage(SignalingMessage.Type.JOIN_ACCEPTED, m.sessionId(), null, null);
         case SignalingMessage.FriendJoin.Rejected m -> new SignalingMessage(SignalingMessage.Type.JOIN_REJECTED, m.sessionId(), null, null);
         case SignalingMessage.FriendJoin.InviteDeclined ignored -> new SignalingMessage(
            SignalingMessage.Type.INVITE_DECLINED, UUID.randomUUID().toString(), null, null
         );
         case SignalingMessage.WebRtc.Offer m -> new SignalingMessage(SignalingMessage.Type.OFFER, m.sessionId(), m.sdp(), null);
         case SignalingMessage.WebRtc.Answer m -> new SignalingMessage(SignalingMessage.Type.ANSWER, m.sessionId(), m.sdp(), null);
         case SignalingMessage.WebRtc.IceCandidate m -> new SignalingMessage(SignalingMessage.Type.ICE_CANDIDATE, m.sessionId(), null, m.candidate());
         default -> throw new MatchException(null, null);
      };
   }

   public SignalingMessage.@Nullable Payload decode() {
      return switch (this.type) {
         case JOIN_REQUEST -> new SignalingMessage.FriendJoin.Request(this.sessionId);
         case JOIN_ACCEPTED -> new SignalingMessage.FriendJoin.Accepted(this.sessionId);
         case JOIN_REJECTED -> new SignalingMessage.FriendJoin.Rejected(this.sessionId);
         case INVITE_DECLINED -> SignalingMessage.FriendJoin.InviteDeclined.INSTANCE;
         case OFFER -> this.sdp != null ? new SignalingMessage.WebRtc.Offer(this.sessionId, this.sdp) : null;
         case ANSWER -> this.sdp != null ? new SignalingMessage.WebRtc.Answer(this.sessionId, this.sdp) : null;
         case ICE_CANDIDATE -> this.iceCandidate != null
            ? new SignalingMessage.WebRtc.IceCandidate(this.sessionId, this.iceCandidate)
            : (this.sdp != null ? new SignalingMessage.WebRtc.IceCandidate(this.sessionId, new SignalingMessage.WebRtc.Candidate(this.sdp, "0", 0)) : null);
      };
   }

   public sealed interface FriendJoin
      extends SignalingMessage.Payload
      permits SignalingMessage.FriendJoin.Request,
      SignalingMessage.FriendJoin.Accepted,
      SignalingMessage.FriendJoin.Rejected,
      SignalingMessage.FriendJoin.InviteDeclined {
      record Accepted(String sessionId) implements SignalingMessage.FriendJoin {
      }

      record InviteDeclined() implements SignalingMessage.FriendJoin {
         private static final SignalingMessage.FriendJoin.InviteDeclined INSTANCE = new SignalingMessage.FriendJoin.InviteDeclined();
      }

      record Rejected(String sessionId) implements SignalingMessage.FriendJoin {
      }

      record Request(String sessionId) implements SignalingMessage.FriendJoin {
      }
   }

   public sealed interface Payload permits SignalingMessage.FriendJoin, SignalingMessage.WebRtc {
   }

   private enum Type implements StringRepresentable {
      JOIN_REQUEST,
      JOIN_ACCEPTED,
      JOIN_REJECTED,
      INVITE_DECLINED,
      OFFER,
      ANSWER,
      ICE_CANDIDATE;

      private static final Codec<SignalingMessage.Type> CODEC = StringRepresentable.fromEnum(SignalingMessage.Type::values);

      @Override
      public String getSerializedName() {
         return this.name();
      }
   }

   public sealed interface WebRtc
      extends SignalingMessage.Payload
      permits SignalingMessage.WebRtc.Offer,
      SignalingMessage.WebRtc.Answer,
      SignalingMessage.WebRtc.IceCandidate {
      String sessionId();

      record Answer(String sessionId, String sdp) implements SignalingMessage.WebRtc {
      }

      record Candidate(String candidate, @Nullable String sdpMid, int sdpMLineIndex) {
         private static final Codec<SignalingMessage.WebRtc.Candidate> CODEC = RecordCodecBuilder.create(
            i -> i.group(
                  Codec.STRING.fieldOf("candidate").forGetter(SignalingMessage.WebRtc.Candidate::candidate),
                  Codec.STRING.optionalFieldOf("sdpMid").forGetter(c -> Optional.ofNullable(c.sdpMid())),
                  Codec.INT.fieldOf("sdpMLineIndex").forGetter(SignalingMessage.WebRtc.Candidate::sdpMLineIndex)
               )
               .apply(i, (candidate, sdpMid, sdpMLineIndex) -> new SignalingMessage.WebRtc.Candidate(candidate, (String)sdpMid.orElse(null), sdpMLineIndex))
         );

         private static SignalingMessage.WebRtc.Candidate from(final RTCIceCandidate candidate) {
            return new SignalingMessage.WebRtc.Candidate(candidate.sdp, candidate.sdpMid, candidate.sdpMLineIndex);
         }

         public RTCIceCandidate toRtcIceCandidate() {
            return new RTCIceCandidate(this.sdpMid != null ? this.sdpMid : "0", this.sdpMLineIndex, this.candidate);
         }
      }

      record IceCandidate(String sessionId, SignalingMessage.WebRtc.Candidate candidate) implements SignalingMessage.WebRtc {
      }

      record Offer(String sessionId, String sdp) implements SignalingMessage.WebRtc {
      }
   }
}
