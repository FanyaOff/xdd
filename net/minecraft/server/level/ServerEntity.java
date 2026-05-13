package net.minecraft.server.level;

import com.google.common.collect.Lists;
import com.mojang.datafixers.util.Pair;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundMoveMinecartPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityLinkPacket;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket;
import net.minecraft.network.protocol.game.VecDeltaCodec;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.vehicle.minecart.NewMinecartBehavior;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

public class ServerEntity {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final int TOLERANCE_LEVEL_ROTATION = 1;
  
  private static final double TOLERANCE_LEVEL_POSITION = 7.62939453125E-6D;
  
  public static final int FORCED_POS_UPDATE_PERIOD = 60;
  
  private static final int FORCED_TELEPORT_PERIOD = 400;
  
  private final ServerLevel level;
  
  private final Entity entity;
  
  private final int updateInterval;
  
  private final boolean trackDelta;
  
  private final Synchronizer synchronizer;
  
  private final VecDeltaCodec positionCodec = new VecDeltaCodec();
  
  private byte lastSentYRot;
  
  private byte lastSentXRot;
  
  private byte lastSentYHeadRot;
  
  private Vec3 lastSentMovement;
  
  private int tickCount;
  
  private int teleportDelay;
  
  private List<Entity> lastPassengers = Collections.emptyList();
  
  private boolean wasRiding;
  
  private boolean wasOnGround;
  
  private List<SynchedEntityData.DataValue<?>> trackedDataValues;
  
  public ServerEntity(ServerLevel level, Entity entity, int updateInterval, boolean trackDelta, Synchronizer synchronizer) {
    this.level = level;
    this.synchronizer = synchronizer;
    this.entity = entity;
    this.updateInterval = updateInterval;
    this.trackDelta = trackDelta;
    this.positionCodec.setBase(entity.trackingPosition());
    this.lastSentMovement = entity.getDeltaMovement();
    this.lastSentYRot = Mth.packDegrees(entity.getYRot());
    this.lastSentXRot = Mth.packDegrees(entity.getXRot());
    this.lastSentYHeadRot = Mth.packDegrees(entity.getYHeadRot());
    this.wasOnGround = entity.onGround();
    this.trackedDataValues = entity.getEntityData().getNonDefaultValues();
  }
  
  public void sendChanges() {
    assert false : "Decompilation failed at line #109 -> offsets [0]";
    assert false : "Decompilation failed at line #111 -> offsets [7]";
    assert false : "Decompilation failed at line #112 -> offsets [15]";
    assert false : "Decompilation failed at line #113 -> offsets [28]";
    assert false : "Decompilation failed at line #117 -> offsets [55]";
    assert false : "Decompilation failed at line #120 -> offsets [60]";
    assert false : "Decompilation failed at line #121 -> offsets [87]";
    assert false : "Decompilation failed at line #123 -> offsets [92]";
    assert false : "Decompilation failed at line #124 -> offsets [102]";
    assert false : "Decompilation failed at line #125 -> offsets [114]";
    assert false : "Decompilation failed at line #126 -> offsets [125]";
    assert false : "Decompilation failed at line #127 -> offsets [130]";
    assert false : "Decompilation failed at line #128 -> offsets [166]";
    assert false : "Decompilation failed at line #130 -> offsets [175]";
    assert false : "Decompilation failed at line #131 -> offsets [186]";
    assert false : "Decompilation failed at line #132 -> offsets [191]";
    assert false : "Decompilation failed at line #134 -> offsets [201]";
    assert false : "Decompilation failed at line #138 -> offsets [204]";
    assert false : "Decompilation failed at line #143 -> offsets [208]";
    assert false : "Decompilation failed at line #144 -> offsets [243]";
    assert false : "Decompilation failed at line #145 -> offsets [254]";
    assert false : "Decompilation failed at line #146 -> offsets [265]";
    assert false : "Decompilation failed at line #148 -> offsets [298]";
    assert false : "Decompilation failed at line #150 -> offsets [308]";
    assert false : "Decompilation failed at line #151 -> offsets [313]";
    assert false : "Decompilation failed at line #152 -> offsets [345]";
    assert false : "Decompilation failed at line #153 -> offsets [350]";
    assert false : "Decompilation failed at line #156 -> offsets [355]";
    assert false : "Decompilation failed at line #158 -> offsets [369]";
    assert false : "Decompilation failed at line #160 -> offsets [373]";
    assert false : "Decompilation failed at line #161 -> offsets [381]";
    assert false : "Decompilation failed at line #163 -> offsets [424]";
    assert false : "Decompilation failed at line #165 -> offsets [437]";
    assert false : "Decompilation failed at line #166 -> offsets [447]";
    assert false : "Decompilation failed at line #169 -> offsets [456]";
    assert false : "Decompilation failed at line #171 -> offsets [482]";
    assert false : "Decompilation failed at line #173 -> offsets [485]";
    assert false : "Decompilation failed at line #174 -> offsets [507]";
    assert false : "Decompilation failed at line #175 -> offsets [510]";
    assert false : "Decompilation failed at line #177 -> offsets [513]";
    assert false : "Decompilation failed at line #178 -> offsets [524]";
    assert false : "Decompilation failed at line #179 -> offsets [535]";
    assert false : "Decompilation failed at line #180 -> offsets [546]";
    assert false : "Decompilation failed at line #181 -> offsets [607]";
    assert false : "Decompilation failed at line #182 -> offsets [653]";
    assert false : "Decompilation failed at line #183 -> offsets [664]";
    assert false : "Decompilation failed at line #184 -> offsets [669]";
    assert false : "Decompilation failed at line #185 -> offsets [678]";
    assert false : "Decompilation failed at line #186 -> offsets [681]";
    assert false : "Decompilation failed at line #188 -> offsets [687]";
    assert false : "Decompilation failed at line #189 -> offsets [707]";
    assert false : "Decompilation failed at line #190 -> offsets [744]";
    assert false : "Decompilation failed at line #191 -> offsets [747]";
    assert false : "Decompilation failed at line #192 -> offsets [753]";
    assert false : "Decompilation failed at line #193 -> offsets [758]";
    assert false : "Decompilation failed at line #194 -> offsets [793]";
    assert false : "Decompilation failed at line #195 -> offsets [799]";
    assert false : "Decompilation failed at line #196 -> offsets [804]";
    assert false : "Decompilation failed at line #197 -> offsets [829]";
    assert false : "Decompilation failed at line #201 -> offsets [832]";
    assert false : "Decompilation failed at line #202 -> offsets [878]";
    assert false : "Decompilation failed at line #203 -> offsets [887]";
    assert false : "Decompilation failed at line #205 -> offsets [898]";
    assert false : "Decompilation failed at line #206 -> offsets [924]";
    assert false : "Decompilation failed at line #207 -> offsets [930]";
    assert false : "Decompilation failed at line #208 -> offsets [951, 994]";
    assert false : "Decompilation failed at line #209 -> offsets [967]";
    assert false : "Decompilation failed at line #210 -> offsets [983]";
    assert false : "Decompilation failed at line #212 -> offsets [1008]";
    assert false : "Decompilation failed at line #217 -> offsets [1035]";
    assert false : "Decompilation failed at line #218 -> offsets [1040]";
    assert false : "Decompilation failed at line #221 -> offsets [1051]";
    assert false : "Decompilation failed at line #223 -> offsets [1055]";
    assert false : "Decompilation failed at line #224 -> offsets [1060]";
    assert false : "Decompilation failed at line #226 -> offsets [1069]";
    assert false : "Decompilation failed at line #227 -> offsets [1074]";
    assert false : "Decompilation failed at line #228 -> offsets [1079]";
    assert false : "Decompilation failed at line #231 -> offsets [1084]";
    assert false : "Decompilation failed at line #234 -> offsets [1089]";
    assert false : "Decompilation failed at line #235 -> offsets [1101]";
    assert false : "Decompilation failed at line #236 -> offsets [1115]";
    assert false : "Decompilation failed at line #237 -> offsets [1137]";
    assert false : "Decompilation failed at line #239 -> offsets [1143]";
    assert false : "Decompilation failed at line #242 -> offsets [1151]";
    assert false : "Decompilation failed at line #243 -> offsets [1161]";
    assert false : "Decompilation failed at line #244 -> offsets [1171]";
    assert false : "Decompilation failed at line #245 -> offsets [1179]";
    assert false : "Decompilation failed at line #247 -> offsets [1199]";
  }
  
  private void handleMinecartPosRot(NewMinecartBehavior newMinecartBehavior, byte yRotn, byte xRotn, boolean shouldSendRotation) {
    sendDirtyEntityData();
    if (newMinecartBehavior.lerpSteps.isEmpty()) {
      Vec3 movement = this.entity.getDeltaMovement();
      double diff = movement.distanceToSqr(this.lastSentMovement);
      Vec3 currentPosition = this.entity.trackingPosition();
      boolean positionChanged = (this.positionCodec.delta(currentPosition).lengthSqr() >= 7.62939453125E-6D);
      boolean shouldSendPosition = (positionChanged || this.tickCount % 60 == 0);
      if (shouldSendPosition || shouldSendRotation || diff > 1.0E-7D)
        this.synchronizer.sendToTrackingPlayers(new ClientboundMoveMinecartPacket(this.entity.getId(), List.of(new NewMinecartBehavior.MinecartStep(this.entity.position(), this.entity.getDeltaMovement(), this.entity.getYRot(), this.entity.getXRot(), 1.0F)))); 
    } else {
      this.synchronizer.sendToTrackingPlayers(new ClientboundMoveMinecartPacket(this.entity.getId(), List.copyOf(newMinecartBehavior.lerpSteps)));
      newMinecartBehavior.lerpSteps.clear();
    } 
    this.lastSentYRot = yRotn;
    this.lastSentXRot = xRotn;
    this.positionCodec.setBase(this.entity.position());
  }
  
  public void removePairing(ServerPlayer player) {
    this.entity.stopSeenByPlayer(player);
    player.connection.send(new ClientboundRemoveEntitiesPacket(new int[] { this.entity.getId() }));
  }
  
  public void addPairing(ServerPlayer player) {
    List<Packet<? super ClientGamePacketListener>> packets = new ArrayList<>();
    Objects.requireNonNull(packets);
    sendPairingData(player, packets::add);
    player.connection.send(new ClientboundBundlePacket(packets));
    this.entity.startSeenByPlayer(player);
  }
  
  public void sendPairingData(ServerPlayer player, Consumer<Packet<ClientGamePacketListener>> broadcast) {
    this.entity.updateDataBeforeSync();
    if (this.entity.isRemoved())
      LOGGER.warn("Fetching packet for removed entity {}", this.entity); 
    Packet<ClientGamePacketListener> packet = this.entity.getAddEntityPacket(this);
    broadcast.accept(packet);
    if (this.trackedDataValues != null)
      broadcast.accept(new ClientboundSetEntityDataPacket(this.entity.getId(), this.trackedDataValues)); 
    Entity entity = this.entity;
    if (entity instanceof LivingEntity) {
      LivingEntity livingEntity = (LivingEntity)entity;
      Collection<AttributeInstance> attributes = livingEntity.getAttributes().getSyncableAttributes();
      if (!attributes.isEmpty())
        broadcast.accept(new ClientboundUpdateAttributesPacket(this.entity.getId(), attributes)); 
    } 
    entity = this.entity;
    if (entity instanceof LivingEntity) {
      LivingEntity livingEntity = (LivingEntity)entity;
      List<Pair<EquipmentSlot, ItemStack>> slots = Lists.newArrayList();
      for (EquipmentSlot slot : EquipmentSlot.VALUES) {
        ItemStack itemStack = livingEntity.getItemBySlot(slot);
        if (!itemStack.isEmpty())
          slots.add(Pair.of(slot, itemStack.copy())); 
      } 
      if (!slots.isEmpty())
        broadcast.accept(new ClientboundSetEquipmentPacket(this.entity.getId(), slots)); 
    } 
    if (!this.entity.getPassengers().isEmpty())
      broadcast.accept(new ClientboundSetPassengersPacket(this.entity)); 
    if (this.entity.isPassenger())
      broadcast.accept(new ClientboundSetPassengersPacket(this.entity.getVehicle())); 
    entity = this.entity;
    if (entity instanceof Leashable) {
      Leashable leashable = (Leashable)entity;
      if (leashable.isLeashed())
        broadcast.accept(new ClientboundSetEntityLinkPacket(this.entity, leashable.getLeashHolder())); 
    } 
  }
  
  public Vec3 getPositionBase() {
    return this.positionCodec.getBase();
  }
  
  public Vec3 getLastSentMovement() {
    return this.lastSentMovement;
  }
  
  public float getLastSentXRot() {
    return Mth.unpackDegrees(this.lastSentXRot);
  }
  
  public float getLastSentYRot() {
    return Mth.unpackDegrees(this.lastSentYRot);
  }
  
  public float getLastSentYHeadRot() {
    return Mth.unpackDegrees(this.lastSentYHeadRot);
  }
  
  private void sendDirtyEntityData() {
    SynchedEntityData entityData = this.entity.getEntityData();
    List<SynchedEntityData.DataValue<?>> packedValues = entityData.packDirty();
    if (packedValues != null) {
      this.trackedDataValues = entityData.getNonDefaultValues();
      this.synchronizer.sendToTrackingPlayersAndSelf(new ClientboundSetEntityDataPacket(this.entity.getId(), packedValues));
    } 
    Entity entity = this.entity;
    if (entity instanceof LivingEntity) {
      LivingEntity livingEntity = (LivingEntity)entity;
      Set<AttributeInstance> attributes = livingEntity.getAttributes().getAttributesToSync();
      if (!attributes.isEmpty())
        this.synchronizer.sendToTrackingPlayersAndSelf(new ClientboundUpdateAttributesPacket(this.entity.getId(), attributes)); 
      attributes.clear();
    } 
  }
  
  public static interface Synchronizer {
    void sendToTrackingPlayers(Packet<? super ClientGamePacketListener> param1Packet);
    
    void sendToTrackingPlayersAndSelf(Packet<? super ClientGamePacketListener> param1Packet);
    
    void sendToTrackingPlayersFiltered(Packet<? super ClientGamePacketListener> param1Packet, Predicate<ServerPlayer> param1Predicate);
  }
}
