package net.minecraft.client.player;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.entity.ClientAvatarState;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

public abstract class AbstractClientPlayer extends Player implements ClientAvatarEntity {
  private final ClientAvatarState clientAvatarState = new ClientAvatarState();
  
  public AbstractClientPlayer(ClientLevel level, GameProfile gameProfile) {
    super(level, gameProfile);
  }
  
  private final boolean showExtraEars = "deadmau5".equals(getGameProfile().name());
  
  private PlayerInfo playerInfo;
  
  public GameType gameMode() {
    PlayerInfo info = getPlayerInfo();
    return (info != null) ? info.getGameMode() : null;
  }
  
  protected PlayerInfo getPlayerInfo() {
    if (this.playerInfo == null)
      this.playerInfo = Minecraft.getInstance().getConnection().getPlayerInfo(getUUID()); 
    return this.playerInfo;
  }
  
  public void tick() {
    this.clientAvatarState.tick(position(), getDeltaMovement());
    super.tick();
  }
  
  protected void addWalkedDistance(float distance) {
    this.clientAvatarState.addWalkDistance(distance);
  }
  
  public ClientAvatarState avatarState() {
    return this.clientAvatarState;
  }
  
  public PlayerSkin getSkin() {
    PlayerInfo info = getPlayerInfo();
    return (info == null) ? DefaultPlayerSkin.get(getUUID()) : info.getSkin();
  }
  
  public Parrot.Variant getParrotVariantOnShoulder(boolean left) {
    return (left ? getShoulderParrotLeft() : getShoulderParrotRight()).orElse(null);
  }
  
  public void rideTick() {
    super.rideTick();
    avatarState().resetBob();
  }
  
  public void aiStep() {
    updateBob();
    super.aiStep();
  }
  
  protected void updateBob() {
    float tBob;
    if (!onGround() || isDeadOrDying() || isSwimming()) {
      tBob = 0.0F;
    } else {
      tBob = Math.min(0.1F, (float)getDeltaMovement().horizontalDistance());
    } 
    avatarState().updateBob(tBob);
  }
  
  public float getFieldOfViewModifier(boolean firstPerson, float effectScale) {
    float modifier = 1.0F;
    if ((getAbilities()).flying)
      modifier *= 1.1F; 
    float walkingSpeed = getAbilities().getWalkingSpeed();
    if (walkingSpeed != 0.0F) {
      float speedFactor = (float)getAttributeValue(Attributes.MOVEMENT_SPEED) / walkingSpeed;
      modifier *= (speedFactor + 1.0F) / 2.0F;
    } 
    if (isUsingItem())
      if (getUseItem().is(Items.BOW)) {
        float scale = Math.min((float)getTicksUsingItem() / 20.0F, 1.0F);
        modifier *= 1.0F - Mth.square(scale) * 0.15F;
      } else if (firstPerson && isScoping()) {
        return 0.1F;
      }  
    return Mth.lerp(effectScale, 1.0F, modifier);
  }
  
  public boolean showExtraEars() {
    return this.showExtraEars;
  }
}
