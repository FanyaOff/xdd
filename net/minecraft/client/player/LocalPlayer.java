package net.minecraft.client.player;

import com.google.common.collect.Lists;
import com.mojang.logging.LogUtils;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import net.minecraft.client.ClientRecipeBook;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.client.gui.screens.inventory.CommandBlockEditScreen;
import net.minecraft.client.gui.screens.inventory.HangingSignEditScreen;
import net.minecraft.client.gui.screens.inventory.JigsawBlockEditScreen;
import net.minecraft.client.gui.screens.inventory.MinecartCommandBlockEditScreen;
import net.minecraft.client.gui.screens.inventory.SignEditScreen;
import net.minecraft.client.gui.screens.inventory.StructureBlockEditScreen;
import net.minecraft.client.gui.screens.inventory.TestBlockEditScreen;
import net.minecraft.client.gui.screens.inventory.TestInstanceBlockEditScreen;
import net.minecraft.client.gui.screens.options.HasGamemasterPermissionReaction;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.chat.ChatAbilities;
import net.minecraft.client.resources.sounds.AmbientSoundHandler;
import net.minecraft.client.resources.sounds.BiomeAmbientSoundsHandler;
import net.minecraft.client.resources.sounds.BubbleColumnAmbientSoundHandler;
import net.minecraft.client.resources.sounds.ElytraOnPlayerSoundInstance;
import net.minecraft.client.resources.sounds.RidingEntitySoundInstance;
import net.minecraft.client.resources.sounds.RidingMinecartSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.UnderwaterAmbientSoundHandler;
import net.minecraft.client.resources.sounds.UnderwaterAmbientSoundInstances;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerAbilitiesPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.network.protocol.game.ServerboundRecipeBookSeenRecipePacket;
import net.minecraft.network.protocol.game.ServerboundSwingPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.StatsCounter;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.TickThrottler;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.animal.nautilus.AbstractNautilus;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.entity.vehicle.minecart.MinecartCommandBlock;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.item.component.UseEffects;
import net.minecraft.world.item.component.WritableBookContent;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.entity.CommandBlockEntity;
import net.minecraft.world.level.block.entity.HangingSignBlockEntity;
import net.minecraft.world.level.block.entity.JigsawBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import net.minecraft.world.level.block.entity.TestBlockEntity;
import net.minecraft.world.level.block.entity.TestInstanceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.slf4j.Logger;

public class LocalPlayer extends AbstractClientPlayer {
  public static final Logger LOGGER = LogUtils.getLogger();
  
  private static final int POSITION_REMINDER_INTERVAL = 20;
  
  private static final int WATER_VISION_MAX_TIME = 600;
  
  private static final int WATER_VISION_QUICK_TIME = 100;
  
  private static final float WATER_VISION_QUICK_PERCENT = 0.6F;
  
  private static final double SUFFOCATING_COLLISION_CHECK_SCALE = 0.35D;
  
  private static final double MINOR_COLLISION_ANGLE_THRESHOLD_RADIAN = 0.13962633907794952D;
  
  public final ClientPacketListener connection;
  
  private final StatsCounter stats;
  
  private final ClientRecipeBook recipeBook;
  
  private final TickThrottler dropSpamThrottler = new TickThrottler(20, 1280);
  
  private final List<AmbientSoundHandler> ambientSoundHandlers = Lists.newArrayList();
  
  private PermissionSet permissions = PermissionSet.NO_PERMISSIONS;
  
  private ChatAbilities chatAbilities;
  
  private double xLast;
  
  private double yLast;
  
  private double zLast;
  
  private float yRotLast;
  
  private float xRotLast;
  
  private boolean lastOnGround;
  
  private boolean lastHorizontalCollision;
  
  private boolean crouching;
  
  private boolean wasSprinting;
  
  private int positionReminder;
  
  private boolean flashOnSetHealth;
  
  public ClientInput input = new ClientInput();
  
  private Input lastSentInput;
  
  protected final Minecraft minecraft;
  
  protected int sprintTriggerTime;
  
  private static final int EXPERIENCE_DISPLAY_UNREADY_TO_SET = -2147483648;
  
  private static final int EXPERIENCE_DISPLAY_READY_TO_SET = -2147483647;
  
  public int experienceDisplayStartTick = Integer.MIN_VALUE;
  
  public float yBob;
  
  public float xBob;
  
  public float yBobO;
  
  public float xBobO;
  
  private int jumpRidingTicks;
  
  private float jumpRidingScale;
  
  public float portalEffectIntensity;
  
  public float oPortalEffectIntensity;
  
  private boolean startedUsingItem;
  
  private InteractionHand usingItemHand;
  
  private boolean handsBusy;
  
  private boolean autoJumpEnabled = true;
  
  private int autoJumpTime;
  
  private boolean wasFallFlying;
  
  private int waterVisionTime;
  
  private boolean showDeathScreen = true;
  
  private boolean doLimitedCrafting = false;
  
  public LocalPlayer(Minecraft minecraft, ClientLevel level, ClientPacketListener connection, StatsCounter stats, ClientRecipeBook recipeBook, Input lastSentInput, boolean wasSprinting, ChatAbilities chatAbilities) {
    super(level, connection.getLocalGameProfile());
    this.minecraft = minecraft;
    this.connection = connection;
    this.stats = stats;
    this.recipeBook = recipeBook;
    this.lastSentInput = lastSentInput;
    this.wasSprinting = wasSprinting;
    this.ambientSoundHandlers.add(new UnderwaterAmbientSoundHandler(this, minecraft.getSoundManager()));
    this.ambientSoundHandlers.add(new BubbleColumnAmbientSoundHandler(this));
    this.ambientSoundHandlers.add(new BiomeAmbientSoundsHandler(this, minecraft.getSoundManager()));
    this.chatAbilities = chatAbilities;
  }
  
  public void heal(float heal) {}
  
  public boolean startRiding(Entity entity, boolean force, boolean sendEventAndTriggers) {
    if (!super.startRiding(entity, force, sendEventAndTriggers))
      return false; 
    if (entity instanceof AbstractMinecart) {
      AbstractMinecart minecart = (AbstractMinecart)entity;
      this.minecraft.getSoundManager().play(new RidingMinecartSoundInstance(this, minecart, true, SoundEvents.MINECART_INSIDE_UNDERWATER, 0.0F, 0.75F, 1.0F));
      this.minecraft.getSoundManager().play(new RidingMinecartSoundInstance(this, minecart, false, SoundEvents.MINECART_INSIDE, 0.0F, 0.75F, 1.0F));
    } else if (entity instanceof HappyGhast) {
      HappyGhast happyGhast = (HappyGhast)entity;
      this.minecraft.getSoundManager().play(new RidingEntitySoundInstance(this, happyGhast, false, SoundEvents.HAPPY_GHAST_RIDING, happyGhast.getSoundSource(), 0.0F, 1.0F, 5.0F));
    } else if (entity instanceof AbstractNautilus) {
      AbstractNautilus nautilus = (AbstractNautilus)entity;
      this.minecraft.getSoundManager().play(new RidingEntitySoundInstance(this, nautilus, true, SoundEvents.NAUTILUS_RIDING, nautilus.getSoundSource(), 0.0F, 1.0F, 5.0F));
    } 
    return true;
  }
  
  public void removeVehicle() {
    super.removeVehicle();
    this.handsBusy = false;
  }
  
  public float getViewXRot(float a) {
    return getXRot();
  }
  
  public float getViewYRot(float a) {
    if (isPassenger())
      return super.getViewYRot(a); 
    return getYRot();
  }
  
  public void tick() {
    if (!this.connection.hasClientLoaded())
      return; 
    this.dropSpamThrottler.tick();
    super.tick();
    if (!this.lastSentInput.equals(this.input.keyPresses)) {
      this.connection.send(new ServerboundPlayerInputPacket(this.input.keyPresses));
      this.lastSentInput = this.input.keyPresses;
    } 
    if (isPassenger()) {
      this.connection.send(new ServerboundMovePlayerPacket.Rot(getYRot(), getXRot(), onGround(), this.horizontalCollision));
      Entity vehicle = getRootVehicle();
      if (vehicle != this && vehicle.isLocalInstanceAuthoritative()) {
        this.connection.send(ServerboundMoveVehiclePacket.fromEntity(vehicle));
        sendIsSprintingIfNeeded();
      } 
    } else {
      sendPosition();
    } 
    for (AmbientSoundHandler soundHandler : this.ambientSoundHandlers)
      soundHandler.tick(); 
  }
  
  public float getCurrentMood() {
    for (AmbientSoundHandler ambientSoundHandler : this.ambientSoundHandlers) {
      if (ambientSoundHandler instanceof BiomeAmbientSoundsHandler) {
        BiomeAmbientSoundsHandler biomeAmbientSoundsHandler = (BiomeAmbientSoundsHandler)ambientSoundHandler;
        return biomeAmbientSoundsHandler.getMoodiness();
      } 
    } 
    return 0.0F;
  }
  
  private void sendPosition() {
    sendIsSprintingIfNeeded();
    if (isControlledCamera()) {
      double deltaX = getX() - this.xLast;
      double deltaY = getY() - this.yLast;
      double deltaZ = getZ() - this.zLast;
      double deltaYRot = (double)(getYRot() - this.yRotLast);
      double deltaXRot = (double)(getXRot() - this.xRotLast);
      this.positionReminder++;
      boolean move = (Mth.lengthSquared(deltaX, deltaY, deltaZ) > Mth.square(2.0E-4D) || this.positionReminder >= 20);
      boolean rot = (deltaYRot != 0.0D || deltaXRot != 0.0D);
      if (move && rot) {
        this.connection.send(new ServerboundMovePlayerPacket.PosRot(position(), getYRot(), getXRot(), onGround(), this.horizontalCollision));
      } else if (move) {
        this.connection.send(new ServerboundMovePlayerPacket.Pos(position(), onGround(), this.horizontalCollision));
      } else if (rot) {
        this.connection.send(new ServerboundMovePlayerPacket.Rot(getYRot(), getXRot(), onGround(), this.horizontalCollision));
      } else if (this.lastOnGround != onGround() || this.lastHorizontalCollision != this.horizontalCollision) {
        this.connection.send(new ServerboundMovePlayerPacket.StatusOnly(onGround(), this.horizontalCollision));
      } 
      if (move) {
        this.xLast = getX();
        this.yLast = getY();
        this.zLast = getZ();
        this.positionReminder = 0;
      } 
      if (rot) {
        this.yRotLast = getYRot();
        this.xRotLast = getXRot();
      } 
      this.lastOnGround = onGround();
      this.lastHorizontalCollision = this.horizontalCollision;
      this.autoJumpEnabled = this.minecraft.options.autoJump().get();
    } 
  }
  
  private void sendIsSprintingIfNeeded() {
    boolean isSprinting = isSprinting();
    if (isSprinting != this.wasSprinting) {
      ServerboundPlayerCommandPacket.Action action = isSprinting ? ServerboundPlayerCommandPacket.Action.START_SPRINTING : ServerboundPlayerCommandPacket.Action.STOP_SPRINTING;
      this.connection.send(new ServerboundPlayerCommandPacket(this, action));
      this.wasSprinting = isSprinting;
    } 
  }
  
  public boolean drop(boolean all) {
    ServerboundPlayerActionPacket.Action action = all ? ServerboundPlayerActionPacket.Action.DROP_ALL_ITEMS : ServerboundPlayerActionPacket.Action.DROP_ITEM;
    ItemStack prediction = getInventory().removeFromSelected(all);
    this.connection.send(new ServerboundPlayerActionPacket(action, BlockPos.ZERO, Direction.DOWN));
    return !prediction.isEmpty();
  }
  
  public void swing(InteractionHand hand) {
    super.swing(hand);
    this.connection.send(new ServerboundSwingPacket(hand));
  }
  
  public void respawn() {
    this.connection.send(new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.PERFORM_RESPAWN));
    KeyMapping.resetToggleKeys();
  }
  
  public void closeContainer() {
    this.connection.send(new ServerboundContainerClosePacket(this.containerMenu.containerId));
    clientSideCloseContainer();
  }
  
  public void clientSideCloseContainer() {
    super.closeContainer();
    this.minecraft.gui.setScreen(null);
  }
  
  public void hurtTo(float newHealth) {
    if (this.flashOnSetHealth) {
      float dmg = getHealth() - newHealth;
      if (dmg <= 0.0F) {
        setHealth(newHealth);
        if (dmg < 0.0F)
          this.invulnerableTime = 10; 
      } else {
        this.lastHurt = dmg;
        this.invulnerableTime = 20;
        setHealth(newHealth);
        this.hurtDuration = 10;
        this.hurtTime = this.hurtDuration;
      } 
    } else {
      setHealth(newHealth);
      this.flashOnSetHealth = true;
    } 
  }
  
  public void onUpdateAbilities() {
    this.connection.send(new ServerboundPlayerAbilitiesPacket(getAbilities()));
  }
  
  public void setReducedDebugInfo(boolean reducedDebugInfo) {
    super.setReducedDebugInfo(reducedDebugInfo);
    this.minecraft.debugEntries.rebuildCurrentList();
  }
  
  public boolean isLocalPlayer() {
    return true;
  }
  
  public boolean isSuppressingSlidingDownLadder() {
    return (!(getAbilities()).flying && super.isSuppressingSlidingDownLadder());
  }
  
  public boolean canSpawnSprintParticle() {
    return (!(getAbilities()).flying && super.canSpawnSprintParticle());
  }
  
  protected void sendRidingJump() {
    this.connection.send(new ServerboundPlayerCommandPacket(this, ServerboundPlayerCommandPacket.Action.START_RIDING_JUMP, Mth.floor(getJumpRidingScale() * 100.0F)));
  }
  
  public void sendOpenInventory() {
    this.connection.send(new ServerboundPlayerCommandPacket(this, ServerboundPlayerCommandPacket.Action.OPEN_INVENTORY));
  }
  
  public StatsCounter getStats() {
    return this.stats;
  }
  
  public ClientRecipeBook getRecipeBook() {
    return this.recipeBook;
  }
  
  public void removeRecipeHighlight(RecipeDisplayId recipe) {
    if (this.recipeBook.willHighlight(recipe)) {
      this.recipeBook.removeHighlight(recipe);
      this.connection.send(new ServerboundRecipeBookSeenRecipePacket(recipe));
    } 
  }
  
  public PermissionSet permissions() {
    return this.permissions;
  }
  
  public void setPermissions(PermissionSet newPermissions) {
    boolean previousGamemasterPermission = this.permissions.hasPermission(Permissions.COMMANDS_GAMEMASTER);
    boolean newGamemasterPermission = newPermissions.hasPermission(Permissions.COMMANDS_GAMEMASTER);
    this.permissions = newPermissions;
    if (previousGamemasterPermission != newGamemasterPermission) {
      Screen screen = this.minecraft.gui.screen();
      if (screen instanceof HasGamemasterPermissionReaction) {
        HasGamemasterPermissionReaction hasGamemasterPermissionReaction = (HasGamemasterPermissionReaction)screen;
        hasGamemasterPermissionReaction.onGamemasterPermissionChanged(newGamemasterPermission);
      } 
    } 
  }
  
  public ChatAbilities chatAbilities() {
    return this.chatAbilities;
  }
  
  public void refreshChatAbilities() {
    this.chatAbilities = this.minecraft.computeChatAbilities();
    this.minecraft.gui.hud.getChat().setVisibleMessageFilter(this.chatAbilities.visibleMessagesFilter());
  }
  
  public void sendSystemMessage(Component message) {
    this.minecraft.gui.chatListener().handleSystemMessage(message, true);
  }
  
  public void sendOverlayMessage(Component message) {
    this.minecraft.gui.chatListener().handleOverlay(message);
  }
  
  private void moveTowardsClosestSpace(double x, double z) {
    BlockPos pos = BlockPos.containing(x, getY(), z);
    if (!suffocatesAt(pos))
      return; 
    double xd = x - (double)pos.getX();
    double zd = z - (double)pos.getZ();
    Direction dir = null;
    double closest = Double.MAX_VALUE;
    Direction[] directions = { Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH };
    for (Direction direction : directions) {
      double axisDistance = direction.getAxis().choose(xd, 0.0D, zd);
      double distanceToEdge = (direction.getAxisDirection() == Direction.AxisDirection.POSITIVE) ? (1.0D - axisDistance) : axisDistance;
      if (distanceToEdge < closest && !suffocatesAt(pos.relative(direction))) {
        closest = distanceToEdge;
        dir = direction;
      } 
    } 
    if (dir != null) {
      Vec3 oldMovement = getDeltaMovement();
      if (dir.getAxis() == Direction.Axis.X) {
        setDeltaMovement(0.1D * (double)dir.getStepX(), oldMovement.y, oldMovement.z);
      } else {
        setDeltaMovement(oldMovement.x, oldMovement.y, 0.1D * (double)dir.getStepZ());
      } 
    } 
  }
  
  private boolean suffocatesAt(BlockPos pos) {
    AABB boundingBox = getBoundingBox();
    AABB testArea = new AABB((double)pos.getX(), boundingBox.minY, (double)pos.getZ(), (double)pos.getX() + 1.0D, boundingBox.maxY, (double)pos.getZ() + 1.0D).deflate(1.0E-7D);
    return level().collidesWithSuffocatingBlock(this, testArea);
  }
  
  public void setExperienceValues(float experienceProgress, int totalExp, int experienceLevel) {
    if (experienceProgress != this.experienceProgress)
      setExperienceDisplayStartTickToTickCount(); 
    this.experienceProgress = experienceProgress;
    this.totalExperience = totalExp;
    this.experienceLevel = experienceLevel;
  }
  
  private void setExperienceDisplayStartTickToTickCount() {
    if (this.experienceDisplayStartTick == Integer.MIN_VALUE) {
      this.experienceDisplayStartTick = -2147483647;
    } else {
      this.experienceDisplayStartTick = this.tickCount;
    } 
  }
  
  public void handleEntityEvent(byte id) {
    switch (id) {
      case 24:
        setPermissions(PermissionSet.NO_PERMISSIONS);
        break;
      case 25:
        setPermissions(LevelBasedPermissionSet.MODERATOR);
        break;
      case 26:
        setPermissions(LevelBasedPermissionSet.GAMEMASTER);
        break;
      case 27:
        setPermissions(LevelBasedPermissionSet.ADMIN);
        break;
      case 28:
        setPermissions(LevelBasedPermissionSet.OWNER);
        break;
      default:
        super.handleEntityEvent(id);
        break;
    } 
  }
  
  public void setShowDeathScreen(boolean show) {
    this.showDeathScreen = show;
  }
  
  public boolean shouldShowDeathScreen() {
    return this.showDeathScreen;
  }
  
  public void setDoLimitedCrafting(boolean value) {
    this.doLimitedCrafting = value;
  }
  
  public boolean getDoLimitedCrafting() {
    return this.doLimitedCrafting;
  }
  
  public void playSound(SoundEvent sound, float volume, float pitch) {
    level().playLocalSound(getX(), getY(), getZ(), sound, getSoundSource(), volume, pitch, false);
  }
  
  public void startUsingItem(InteractionHand hand) {
    ItemStack itemStack = getItemInHand(hand);
    if (itemStack.isEmpty() || isUsingItem())
      return; 
    super.startUsingItem(hand);
    this.startedUsingItem = true;
    this.usingItemHand = hand;
  }
  
  public boolean isUsingItem() {
    return this.startedUsingItem;
  }
  
  private boolean isSlowDueToUsingItem() {
    return (isUsingItem() && !this.useItem.<UseEffects>getOrDefault(DataComponents.USE_EFFECTS, UseEffects.DEFAULT).canSprint());
  }
  
  private float itemUseSpeedMultiplier() {
    return this.useItem.<UseEffects>getOrDefault(DataComponents.USE_EFFECTS, UseEffects.DEFAULT).speedMultiplier();
  }
  
  public void stopUsingItem() {
    super.stopUsingItem();
    this.startedUsingItem = false;
  }
  
  public InteractionHand getUsedItemHand() {
    return Objects.<InteractionHand>requireNonNullElse(this.usingItemHand, InteractionHand.MAIN_HAND);
  }
  
  public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
    super.onSyncedDataUpdated(accessor);
    if (DATA_LIVING_ENTITY_FLAGS.equals(accessor)) {
      boolean serverUsingItem = ((this.entityData.get(DATA_LIVING_ENTITY_FLAGS) & 0x1) > 0);
      InteractionHand serverUsingHand = ((this.entityData.get(DATA_LIVING_ENTITY_FLAGS) & 0x2) > 0) ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
      if (serverUsingItem && !this.startedUsingItem) {
        startUsingItem(serverUsingHand);
      } else if (!serverUsingItem && this.startedUsingItem) {
        stopUsingItem();
      } 
    } 
    if (DATA_SHARED_FLAGS_ID.equals(accessor) && 
      isFallFlying() && !this.wasFallFlying)
      this.minecraft.getSoundManager().play(new ElytraOnPlayerSoundInstance(this)); 
  }
  
  public PlayerRideableJumping jumpableVehicle() {
    Entity entity = getControlledVehicle();
    if (entity instanceof PlayerRideableJumping) {
      PlayerRideableJumping playerRideableJumping = (PlayerRideableJumping)entity;
      if (playerRideableJumping.canJump())
        return playerRideableJumping; 
    } 
    return null;
  }
  
  public float getJumpRidingScale() {
    return this.jumpRidingScale;
  }
  
  public boolean isTextFilteringEnabled() {
    return this.minecraft.isTextFilteringEnabled();
  }
  
  public void openTextEdit(SignBlockEntity sign, boolean isFrontText) {
    if (sign instanceof HangingSignBlockEntity) {
      HangingSignBlockEntity hangingSign = (HangingSignBlockEntity)sign;
      this.minecraft.gui.setScreen(new HangingSignEditScreen(hangingSign, isFrontText, this.minecraft.isTextFilteringEnabled()));
    } else {
      this.minecraft.gui.setScreen(new SignEditScreen(sign, isFrontText, this.minecraft.isTextFilteringEnabled()));
    } 
  }
  
  public void openMinecartCommandBlock(MinecartCommandBlock commandBlock) {
    this.minecraft.gui.setScreen(new MinecartCommandBlockEditScreen(commandBlock));
  }
  
  public void openCommandBlock(CommandBlockEntity commandBlock) {
    this.minecraft.gui.setScreen(new CommandBlockEditScreen(commandBlock));
  }
  
  public void openStructureBlock(StructureBlockEntity structureBlock) {
    this.minecraft.gui.setScreen(new StructureBlockEditScreen(structureBlock));
  }
  
  public void openTestBlock(TestBlockEntity testBlock) {
    this.minecraft.gui.setScreen(new TestBlockEditScreen(testBlock));
  }
  
  public void openTestInstanceBlock(TestInstanceBlockEntity testInstanceBlock) {
    this.minecraft.gui.setScreen(new TestInstanceBlockEditScreen(testInstanceBlock));
  }
  
  public void openJigsawBlock(JigsawBlockEntity jigsawBlock) {
    this.minecraft.gui.setScreen(new JigsawBlockEditScreen(jigsawBlock));
  }
  
  public void openDialog(Holder<Dialog> dialog) {
    this.connection.showDialog(dialog, this.minecraft.gui.screen());
  }
  
  public void openItemGui(ItemStack itemStack, InteractionHand hand) {
    WritableBookContent content = itemStack.<WritableBookContent>get(DataComponents.WRITABLE_BOOK_CONTENT);
    if (content != null)
      this.minecraft.gui.setScreen(new BookEditScreen(this, itemStack, hand, content)); 
  }
  
  public void crit(Entity entity) {
    this.minecraft.particleEngine.createTrackingEmitter(entity, ParticleTypes.CRIT);
  }
  
  public void magicCrit(Entity entity) {
    this.minecraft.particleEngine.createTrackingEmitter(entity, ParticleTypes.ENCHANTED_HIT);
  }
  
  public boolean isShiftKeyDown() {
    return this.input.keyPresses.shift();
  }
  
  public boolean isCrouching() {
    return this.crouching;
  }
  
  public boolean isMovingSlowly() {
    return (isCrouching() || isVisuallyCrawling());
  }
  
  public void applyInput() {
    if (isControlledCamera()) {
      Vec2 modifiedInput = modifyInput(this.input.getMoveVector());
      this.xxa = modifiedInput.x;
      this.zza = modifiedInput.y;
      this.jumping = this.input.keyPresses.jump();
      this.yBobO = this.yBob;
      this.xBobO = this.xBob;
      this.xBob += (getXRot() - this.xBob) * 0.5F;
      this.yBob += (getYRot() - this.yBob) * 0.5F;
    } else {
      super.applyInput();
    } 
  }
  
  private Vec2 modifyInput(Vec2 input) {
    if (input.lengthSquared() == 0.0F)
      return input; 
    Vec2 newInput = input.scale(0.98F);
    if (isUsingItem() && !isPassenger())
      newInput = newInput.scale(itemUseSpeedMultiplier()); 
    if (isMovingSlowly()) {
      float sneakingMovementFactor = (float)getAttributeValue(Attributes.SNEAKING_SPEED);
      newInput = newInput.scale(sneakingMovementFactor);
    } 
    return modifyInputSpeedForSquareMovement(newInput);
  }
  
  private static Vec2 modifyInputSpeedForSquareMovement(Vec2 input) {
    float length = input.length();
    if (length <= 0.0F)
      return input; 
    Vec2 direction = input.scale(1.0F / length);
    float distanceToUnitSquare = distanceToUnitSquare(direction);
    float modifiedLength = Math.min(length * distanceToUnitSquare, 1.0F);
    return direction.scale(modifiedLength);
  }
  
  private static float distanceToUnitSquare(Vec2 direction) {
    float directionX = Math.abs(direction.x);
    float directionY = Math.abs(direction.y);
    float tan = (directionY > directionX) ? (directionX / directionY) : (directionY / directionX);
    return Mth.sqrt(1.0F + Mth.square(tan));
  }
  
  protected boolean isControlledCamera() {
    return (this.minecraft.getCameraEntity() == this);
  }
  
  public void resetPos() {
    setPose(Pose.STANDING);
    if (level() != null) {
      double testY = getY();
      while (testY > (double)level().getMinY() && testY <= (double)level().getMaxY()) {
        setPos(getX(), testY, getZ());
        if (level().noCollision(this))
          break; 
        testY++;
      } 
      setDeltaMovement(Vec3.ZERO);
      setXRot(0.0F);
    } 
    setHealth(getMaxHealth());
    this.deathTime = 0;
  }
  
  public void aiStep() {
    if (this.sprintTriggerTime > 0)
      this.sprintTriggerTime--; 
    if (!(this.minecraft.gui.screen() instanceof net.minecraft.client.gui.screens.LevelLoadingScreen)) {
      handlePortalTransitionEffect((getActivePortalLocalTransition() == Portal.Transition.CONFUSION));
      processPortalCooldown();
    } 
    boolean wasJumping = this.input.keyPresses.jump();
    boolean wasShiftKeyDown = this.input.keyPresses.shift();
    boolean hasForwardImpulse = this.input.hasForwardImpulse();
    Abilities abilities = getAbilities();
    this



      
      .crouching = (!abilities.flying && !isSwimming() && !isPassenger() && canPlayerFitWithinBlocksAndEntitiesWhen(Pose.CROUCHING) && (isShiftKeyDown() || (!isSleeping() && !canPlayerFitWithinBlocksAndEntitiesWhen(Pose.STANDING))));
    this.input.tick();
    this.minecraft.getTutorial().onInput(this.input);
    boolean wasAutoJump = false;
    if (this.autoJumpTime > 0) {
      this.autoJumpTime--;
      wasAutoJump = true;
      this.input.makeJump();
    } 
    if (!this.noPhysics) {
      moveTowardsClosestSpace(getX() - (double)getBbWidth() * 0.35D, getZ() + (double)getBbWidth() * 0.35D);
      moveTowardsClosestSpace(getX() - (double)getBbWidth() * 0.35D, getZ() - (double)getBbWidth() * 0.35D);
      moveTowardsClosestSpace(getX() + (double)getBbWidth() * 0.35D, getZ() - (double)getBbWidth() * 0.35D);
      moveTowardsClosestSpace(getX() + (double)getBbWidth() * 0.35D, getZ() + (double)getBbWidth() * 0.35D);
    } 
    if (wasShiftKeyDown || (isSlowDueToUsingItem() && !isPassenger()) || this.input.keyPresses.backward())
      this.sprintTriggerTime = 0; 
    if (canStartSprinting()) {
      if (!hasForwardImpulse)
        if (this.sprintTriggerTime > 0) {
          setSprinting(true);
        } else {
          this.sprintTriggerTime = this.minecraft.options.sprintWindow().get();
        }  
      if (this.input.keyPresses.sprint())
        setSprinting(true); 
    } 
    if (isSprinting())
      if (isSwimming()) {
        if (shouldStopSwimSprinting())
          setSprinting(false); 
      } else if (shouldStopRunSprinting()) {
        setSprinting(false);
      }  
    boolean justToggledCreativeFlight = false;
    if (abilities.mayfly)
      if (this.minecraft.gameMode.isSpectator()) {
        if (!abilities.flying) {
          abilities.flying = true;
          justToggledCreativeFlight = true;
          onUpdateAbilities();
        } 
      } else if (!wasJumping && this.input.keyPresses.jump() && !wasAutoJump) {
        if (this.jumpTriggerTime == 0) {
          this.jumpTriggerTime = 7;
        } else if (!isSwimming() && (getVehicle() == null || jumpableVehicle() != null)) {
          abilities.flying = !abilities.flying;
          if (abilities.flying && onGround())
            jumpFromGround(); 
          justToggledCreativeFlight = true;
          onUpdateAbilities();
          this.jumpTriggerTime = 0;
        } 
      }  
    if (this.input.keyPresses.jump() && !justToggledCreativeFlight && !wasJumping && !onClimbable() && 
      tryToStartFallFlying())
      this.connection.send(new ServerboundPlayerCommandPacket(this, ServerboundPlayerCommandPacket.Action.START_FALL_FLYING)); 
    this.wasFallFlying = isFallFlying();
    if (isInWater() && this.input.keyPresses.shift() && isAffectedByFluids())
      goDownInWater(); 
    if (isEyeInFluid(FluidTags.WATER)) {
      int speed = isSpectator() ? 10 : 1;
      this.waterVisionTime = Mth.clamp(this.waterVisionTime + speed, 0, 600);
    } else if (this.waterVisionTime > 0) {
      isEyeInFluid(FluidTags.WATER);
      this.waterVisionTime = Mth.clamp(this.waterVisionTime - 10, 0, 600);
    } 
    if (abilities.flying && isControlledCamera()) {
      int inputYa = 0;
      if (this.input.keyPresses.shift())
        inputYa--; 
      if (this.input.keyPresses.jump())
        inputYa++; 
      if (inputYa != 0)
        setDeltaMovement(getDeltaMovement().add(0.0D, (double)((float)inputYa * abilities.getFlyingSpeed() * 3.0F), 0.0D)); 
    } 
    PlayerRideableJumping jumpableVehicle = jumpableVehicle();
    if (jumpableVehicle != null && jumpableVehicle.getJumpCooldown() == 0) {
      if (this.jumpRidingTicks < 0) {
        this.jumpRidingTicks++;
        if (this.jumpRidingTicks == 0)
          this.jumpRidingScale = 0.0F; 
      } 
      if (wasJumping && !this.input.keyPresses.jump()) {
        this.jumpRidingTicks = -10;
        jumpableVehicle.onPlayerJump(Mth.floor(getJumpRidingScale() * 100.0F));
        sendRidingJump();
      } else if (!wasJumping && this.input.keyPresses.jump()) {
        this.jumpRidingTicks = 0;
        this.jumpRidingScale = 0.0F;
      } else if (wasJumping) {
        this.jumpRidingTicks++;
        if (this.jumpRidingTicks < 10) {
          this.jumpRidingScale = (float)this.jumpRidingTicks * 0.1F;
        } else {
          this.jumpRidingScale = 0.8F + 2.0F / (float)(this.jumpRidingTicks - 9) * 0.1F;
        } 
      } 
    } else {
      this.jumpRidingScale = 0.0F;
    } 
    super.aiStep();
    if (onGround() && abilities.flying && !this.minecraft.gameMode.isSpectator()) {
      abilities.flying = false;
      onUpdateAbilities();
    } 
  }
  
  private boolean shouldStopRunSprinting() {
    return (!isSprintingPossible((getAbilities()).flying) || 
      !this.input.hasForwardImpulse() || (this.horizontalCollision && !this.minorHorizontalCollision));
  }
  
  private boolean shouldStopSwimSprinting() {
    return (!isSprintingPossible(true) || 
      !isInWater() || (
      !this.input.hasForwardImpulse() && !onGround() && !this.input.keyPresses.shift()));
  }
  
  public Portal.Transition getActivePortalLocalTransition() {
    return (this.portalProcess == null) ? Portal.Transition.NONE : this.portalProcess.getPortalLocalTransition();
  }
  
  protected void tickDeath() {
    this.deathTime++;
    if (this.deathTime == 20)
      remove(Entity.RemovalReason.KILLED); 
  }
  
  private void handlePortalTransitionEffect(boolean active) {
    this.oPortalEffectIntensity = this.portalEffectIntensity;
    float step = 0.0F;
    if (active && this.portalProcess != null && this.portalProcess.isInsidePortalThisTick()) {
      if (this.minecraft.gui.screen() != null && !this.minecraft.gui.screen().isAllowedInPortal()) {
        if (this.minecraft.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen)
          closeContainer(); 
        this.minecraft.gui.setScreen(null);
      } 
      if (this.portalEffectIntensity == 0.0F)
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forLocalAmbience(SoundEvents.PORTAL_TRIGGER, this.random.nextFloat() * 0.4F + 0.8F, 0.25F)); 
      step = 0.0125F;
      this.portalProcess.setAsInsidePortalThisTick(false);
    } else if (this.portalEffectIntensity > 0.0F) {
      step = -0.05F;
    } 
    this.portalEffectIntensity = Mth.clamp(this.portalEffectIntensity + step, 0.0F, 1.0F);
  }
  
  public void rideTick() {
    super.rideTick();
    this.handsBusy = false;
    Entity entity = getControlledVehicle();
    if (entity instanceof AbstractBoat) {
      AbstractBoat boat = (AbstractBoat)entity;
      boat.setInput(this.input.keyPresses.left(), this.input.keyPresses.right(), this.input.keyPresses.forward(), this.input.keyPresses.backward());
      this.handsBusy |= (this.input.keyPresses.left() || this.input.keyPresses.right() || this.input.keyPresses.forward() || this.input.keyPresses.backward()) ? true : false;
    } 
  }
  
  public boolean isHandsBusy() {
    return this.handsBusy;
  }
  
  public void move(MoverType moverType, Vec3 delta) {
    double prevX = getX();
    double prevZ = getZ();
    super.move(moverType, delta);
    float deltaX = (float)(getX() - prevX);
    float deltaZ = (float)(getZ() - prevZ);
    updateAutoJump(deltaX, deltaZ);
    addWalkedDistance(Mth.length(deltaX, deltaZ) * 0.6F);
  }
  
  public boolean isAutoJumpEnabled() {
    return this.autoJumpEnabled;
  }
  
  public boolean shouldRotateWithMinecart() {
    return this.minecraft.options.rotateWithMinecart().get();
  }
  
  protected void updateAutoJump(float xa, float za) {
    if (!canAutoJump())
      return; 
    Vec3 moveBegin = position();
    Vec3 moveEnd = moveBegin.add((double)xa, 0.0D, (double)za);
    Vec3 moveDiff = new Vec3((double)xa, 0.0D, (double)za);
    float currentSpeed = getSpeed();
    float moveDistSq = (float)moveDiff.lengthSqr();
    if (moveDistSq <= 0.001F) {
      Vec2 move = this.input.getMoveVector();
      float inputXa = currentSpeed * move.x;
      float inputZa = currentSpeed * move.y;
      float sin = Mth.sin((double)(getYRot() * 0.017453292F));
      float cos = Mth.cos((double)(getYRot() * 0.017453292F));
      moveDiff = new Vec3((double)(inputXa * cos - inputZa * sin), moveDiff.y, (double)(inputZa * cos + inputXa * sin));
      moveDistSq = (float)moveDiff.lengthSqr();
      if (moveDistSq <= 0.001F)
        return; 
    } 
    float moveDistInverted = Mth.invSqrt(moveDistSq);
    Vec3 moveDir = moveDiff.scale((double)moveDistInverted);
    Vec3 facingDir3 = getForward();
    float facingVsMovingDotProduct2 = (float)(facingDir3.x * moveDir.x + facingDir3.z * moveDir.z);
    if (facingVsMovingDotProduct2 < -0.15F)
      return; 
    CollisionContext context = CollisionContext.of(this);
    BlockPos ceilingPos = BlockPos.containing(getX(), (getBoundingBox()).maxY, getZ());
    BlockState aboveBlock1 = level().getBlockState(ceilingPos);
    if (!aboveBlock1.getCollisionShape(level(), ceilingPos, context).isEmpty())
      return; 
    ceilingPos = ceilingPos.above();
    BlockState aboveBlock2 = level().getBlockState(ceilingPos);
    if (!aboveBlock2.getCollisionShape(level(), ceilingPos, context).isEmpty())
      return; 
    float lookAheadSteps = 7.0F;
    float jumpHeight = 1.2F;
    if (hasEffect(MobEffects.JUMP_BOOST))
      jumpHeight += (float)(getEffect(MobEffects.JUMP_BOOST).getAmplifier() + 1) * 0.75F; 
    float lookAheadDist = Math.max(currentSpeed * 7.0F, 1.0F / moveDistInverted);
    Vec3 segBegin = moveBegin;
    Vec3 segEnd = moveEnd.add(moveDir.scale((double)lookAheadDist));
    float playerWidth = getBbWidth();
    float playerHeight = getBbHeight();
    AABB testBox = new AABB(segBegin, segEnd.add(0.0D, (double)playerHeight, 0.0D)).inflate((double)playerWidth, 0.0D, (double)playerWidth);
    segBegin = segBegin.add(0.0D, 0.5099999904632568D, 0.0D);
    segEnd = segEnd.add(0.0D, 0.5099999904632568D, 0.0D);
    Vec3 rightDir = moveDir.cross(new Vec3(0.0D, 1.0D, 0.0D));
    Vec3 rightOffset = rightDir.scale((double)(playerWidth * 0.5F));
    Vec3 leftSegBegin = segBegin.subtract(rightOffset);
    Vec3 leftSegEnd = segEnd.subtract(rightOffset);
    Vec3 rightSegBegin = segBegin.add(rightOffset);
    Vec3 rightSegEnd = segEnd.add(rightOffset);
    Iterable<VoxelShape> collisions = level().getCollisions(this, testBox);
    Iterator<AABB> shape = StreamSupport.stream(collisions.spliterator(), false).flatMap(s -> s.toAabbs().stream()).iterator();
    float obstacleHeight = Float.MIN_VALUE;
    while (shape.hasNext()) {
      AABB box = shape.next();
      if (!box.intersects(leftSegBegin, leftSegEnd) && !box.intersects(rightSegBegin, rightSegEnd))
        continue; 
      obstacleHeight = (float)box.maxY;
      Vec3 obstacleShapeCenter = box.getCenter();
      BlockPos obstacleBlockPos = BlockPos.containing(obstacleShapeCenter);
      for (int steps = 1; (float)steps < jumpHeight; steps++) {
        BlockPos abovePos1 = obstacleBlockPos.above(steps);
        BlockState aboveBlock = level().getBlockState(abovePos1);
        VoxelShape blockShape;
        if (!(blockShape = aboveBlock.getCollisionShape(level(), abovePos1, context)).isEmpty()) {
          obstacleHeight = (float)blockShape.max(Direction.Axis.Y) + (float)abovePos1.getY();
          if ((double)obstacleHeight - getY() > (double)jumpHeight)
            return; 
        } 
        if (steps > 1) {
          ceilingPos = ceilingPos.above();
          BlockState aboveBlock3 = level().getBlockState(ceilingPos);
          if (!aboveBlock3.getCollisionShape(level(), ceilingPos, context).isEmpty())
            return; 
        } 
      } 
      break;
    } 
    if (obstacleHeight == Float.MIN_VALUE)
      return; 
    float ydelta = (float)((double)obstacleHeight - getY());
    if (ydelta <= 0.5F || ydelta > jumpHeight)
      return; 
    this.autoJumpTime = 1;
  }
  
  protected boolean isHorizontalCollisionMinor(Vec3 movement) {
    float yRotInRadians = getYRot() * 0.017453292F;
    double yRotSin = (double)Mth.sin((double)yRotInRadians);
    double yRotCos = (double)Mth.cos((double)yRotInRadians);
    double globalXA = (double)this.xxa * yRotCos - (double)this.zza * yRotSin;
    double globalZA = (double)this.zza * yRotCos + (double)this.xxa * yRotSin;
    double aLengthSquared = Mth.square(globalXA) + Mth.square(globalZA);
    double movementLengthSquared = Mth.square(movement.x) + Mth.square(movement.z);
    if (aLengthSquared < 9.999999747378752E-6D || movementLengthSquared < 9.999999747378752E-6D)
      return false; 
    double dotProduct = globalXA * movement.x + globalZA * movement.z;
    double angleBetweenDesiredAndActualMovement = Math.acos(dotProduct / Math.sqrt(aLengthSquared * movementLengthSquared));
    return (angleBetweenDesiredAndActualMovement < 0.13962633907794952D);
  }
  
  private boolean canAutoJump() {
    return (isAutoJumpEnabled() && this.autoJumpTime <= 0 && 
      
      onGround() && 
      !isStayingOnGroundSurface() && 
      !isPassenger() && 
      isMoving() && 
      (double)getBlockJumpFactor() >= 1.0D);
  }
  
  private boolean isMoving() {
    return (this.input.getMoveVector().lengthSquared() > 0.0F);
  }
  
  private boolean isSprintingPossible(boolean allowedInShallowWater) {
    return (!isMobilityRestricted() && (
      isPassenger() ? vehicleCanSprint(getVehicle()) : hasEnoughFoodToDoExhaustiveManoeuvres()) && (allowedInShallowWater || 
      !isInShallowWater()));
  }
  
  private boolean canStartSprinting() {
    return (!isSprinting() && 
      this.input.hasForwardImpulse() && 
      isSprintingPossible((getAbilities()).flying) && 
      !isSlowDueToUsingItem() && (
      !isFallFlying() || isUnderWater()) && (
      !isMovingSlowly() || isUnderWater()));
  }
  
  private boolean vehicleCanSprint(Entity vehicle) {
    return (vehicle.canSprint() && vehicle.isLocalInstanceAuthoritative());
  }
  
  public float getWaterVision() {
    if (!isEyeInFluid(FluidTags.WATER))
      return 0.0F; 
    float max = 600.0F;
    float mid = 100.0F;
    if ((float)this.waterVisionTime >= 600.0F)
      return 1.0F; 
    float a = Mth.clamp((float)this.waterVisionTime / 100.0F, 0.0F, 1.0F);
    float b = ((float)this.waterVisionTime < 100.0F) ? 0.0F : Mth.clamp(((float)this.waterVisionTime - 100.0F) / 500.0F, 0.0F, 1.0F);
    return a * 0.6F + b * 0.39999998F;
  }
  
  public void onGameModeChanged(GameType gameType) {
    if (gameType == GameType.SPECTATOR)
      setDeltaMovement(getDeltaMovement().with(Direction.Axis.Y, 0.0D)); 
  }
  
  public boolean isUnderWater() {
    return this.wasUnderwater;
  }
  
  protected boolean updateIsUnderwater() {
    boolean oldIsUnderwater = this.wasUnderwater;
    boolean newIsUnderwater = super.updateIsUnderwater();
    if (isSpectator())
      return this.wasUnderwater; 
    if (!oldIsUnderwater && newIsUnderwater) {
      level().playLocalSound(getX(), getY(), getZ(), SoundEvents.AMBIENT_UNDERWATER_ENTER, SoundSource.AMBIENT, 1.0F, 1.0F, false);
      this.minecraft.getSoundManager().play(new UnderwaterAmbientSoundInstances.UnderwaterAmbientSoundInstance(this));
    } 
    if (oldIsUnderwater && !newIsUnderwater)
      level().playLocalSound(getX(), getY(), getZ(), SoundEvents.AMBIENT_UNDERWATER_EXIT, SoundSource.AMBIENT, 1.0F, 1.0F, false); 
    return this.wasUnderwater;
  }
  
  public Vec3 getRopeHoldPosition(float partialTickTime) {
    if (this.minecraft.options.getCameraType().isFirstPerson()) {
      float yRot = Mth.lerp(partialTickTime * 0.5F, getYRot(), this.yRotO) * 0.017453292F;
      float xRot = Mth.lerp(partialTickTime * 0.5F, getXRot(), this.xRotO) * 0.017453292F;
      double handDir = (getMainArm() == HumanoidArm.RIGHT) ? -1.0D : 1.0D;
      Vec3 offset = new Vec3(0.39D * handDir, -0.6D, 0.3D);
      return offset.xRot(-xRot).yRot(-yRot).add(getEyePosition(partialTickTime));
    } 
    return super.getRopeHoldPosition(partialTickTime);
  }
  
  public void updateTutorialInventoryAction(ItemStack itemCarried, ItemStack itemInSlot, ClickAction clickAction) {
    this.minecraft.getTutorial().onInventoryAction(itemCarried, itemInSlot, clickAction);
  }
  
  public float getVisualRotationYInDegrees() {
    return getYRot();
  }
  
  public void handleCreativeModeItemDrop(ItemStack stack) {
    this.minecraft.gameMode.handleCreativeModeItemDrop(stack);
  }
  
  public boolean canDropItems() {
    return this.dropSpamThrottler.isUnderThreshold();
  }
  
  public TickThrottler getDropSpamThrottler() {
    return this.dropSpamThrottler;
  }
  
  public Input getLastSentInput() {
    return this.lastSentInput;
  }
  
  public HitResult raycastHitResult(float a, Entity cameraEntity) {
    ItemStack itemStack = getActiveItem();
    AttackRange itemAttackRange = itemStack.<AttackRange>get(DataComponents.ATTACK_RANGE);
    double blockInteractionRange = blockInteractionRange();
    HitResult hitResult = null;
    if (itemAttackRange != null) {
      hitResult = itemAttackRange.getClosesetHit(cameraEntity, a, EntitySelector.CAN_BE_PICKED);
      if (hitResult instanceof BlockHitResult)
        hitResult = filterHitResult(hitResult, cameraEntity.getEyePosition(a), blockInteractionRange); 
    } 
    if (hitResult == null || hitResult.getType() == HitResult.Type.MISS) {
      double entityInteractionRange = entityInteractionRange();
      hitResult = pick(cameraEntity, blockInteractionRange, entityInteractionRange, a);
    } 
    return hitResult;
  }
  
  private static HitResult pick(Entity cameraEntity, double blockInteractionRange, double entityInteractionRange, float partialTicks) {
    double maxDistance = Math.max(blockInteractionRange, entityInteractionRange);
    double maxDistanceSq = Mth.square(maxDistance);
    Vec3 from = cameraEntity.getEyePosition(partialTicks);
    HitResult blockHitResult = cameraEntity.pick(maxDistance, partialTicks, false);
    double blockDistanceSq = blockHitResult.getLocation().distanceToSqr(from);
    if (blockHitResult.getType() != HitResult.Type.MISS) {
      maxDistanceSq = blockDistanceSq;
      maxDistance = Math.sqrt(maxDistanceSq);
    } 
    Vec3 direction = cameraEntity.getViewVector(partialTicks);
    Vec3 to = from.add(direction.x * maxDistance, direction.y * maxDistance, direction.z * maxDistance);
    float overlap = 1.0F;
    AABB box = cameraEntity.getBoundingBox().expandTowards(direction.scale(maxDistance)).inflate(1.0D, 1.0D, 1.0D);
    EntityHitResult entityHitResult = ProjectileUtil.getEntityHitResult(cameraEntity, from, to, box, EntitySelector.CAN_BE_PICKED, maxDistanceSq);
    if (entityHitResult != null && entityHitResult.getLocation().distanceToSqr(from) < blockDistanceSq)
      return filterHitResult(entityHitResult, from, entityInteractionRange); 
    return filterHitResult(blockHitResult, from, blockInteractionRange);
  }
  
  private static HitResult filterHitResult(HitResult hitResult, Vec3 from, double maxRange) {
    Vec3 hitLocation = hitResult.getLocation();
    if (!hitLocation.closerThan(from, maxRange)) {
      Vec3 location = hitResult.getLocation();
      Direction direction = Direction.getApproximateNearest(location.x - from.x, location.y - from.y, location.z - from.z);
      return BlockHitResult.miss(location, direction, BlockPos.containing(location));
    } 
    return hitResult;
  }
}
