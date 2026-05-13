package net.minecraft.world.level.block.entity;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.logging.LogUtils;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.ResolutionContext;
import net.minecraft.network.chat.Style;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.network.FilteredText;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

public class SignBlockEntity extends BlockEntity {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final int MAX_TEXT_LINE_WIDTH = 90;
  
  private static final int TEXT_LINE_HEIGHT = 10;
  
  private static final boolean DEFAULT_IS_WAXED = false;
  
  private UUID playerWhoMayEdit;
  
  private SignText frontText;
  
  private SignText backText;
  
  private boolean isWaxed = false;
  
  public SignBlockEntity(BlockPos worldPosition, BlockState blockState) {
    this(BlockEntityTypes.SIGN, worldPosition, blockState);
  }
  
  public SignBlockEntity(BlockEntityType<? extends SignBlockEntity> type, BlockPos worldPosition, BlockState blockState) {
    super(type, worldPosition, blockState);
    this.frontText = createDefaultSignText();
    this.backText = createDefaultSignText();
  }
  
  protected SignText createDefaultSignText() {
    return new SignText();
  }
  
  public boolean isFacingFrontText(Player player) {
    Block block = getBlockState().getBlock();
    if (block instanceof SignBlock) {
      SignBlock sign = (SignBlock)block;
      Vec3 signPositionOffset = sign.getSignHitboxCenterPosition(getBlockState());
      double xd = player.getX() - ((double)getBlockPos().getX() + signPositionOffset.x);
      double zd = player.getZ() - ((double)getBlockPos().getZ() + signPositionOffset.z);
      float signYRot = sign.getYRotationDegrees(getBlockState());
      float playerYRot = (float)(Mth.atan2(zd, xd) * 57.2957763671875D) - 90.0F;
      return (Mth.degreesDifferenceAbs(signYRot, playerYRot) <= 90.0F);
    } 
    return false;
  }
  
  public SignText getText(boolean isFrontText) {
    return isFrontText ? this.frontText : this.backText;
  }
  
  public SignText getFrontText() {
    return this.frontText;
  }
  
  public SignText getBackText() {
    return this.backText;
  }
  
  public int getTextLineHeight() {
    return 10;
  }
  
  public int getMaxTextLineWidth() {
    return 90;
  }
  
  protected void saveAdditional(ValueOutput output) {
    super.saveAdditional(output);
    output.store("front_text", SignText.DIRECT_CODEC, this.frontText);
    output.store("back_text", SignText.DIRECT_CODEC, this.backText);
    output.putBoolean("is_waxed", this.isWaxed);
  }
  
  protected void loadAdditional(ValueInput input) {
    super.loadAdditional(input);
    this.frontText = input.<SignText>read("front_text", SignText.DIRECT_CODEC).map(this::loadLines).orElseGet(SignText::new);
    this.backText = input.<SignText>read("back_text", SignText.DIRECT_CODEC).map(this::loadLines).orElseGet(SignText::new);
    this.isWaxed = input.getBooleanOr("is_waxed", false);
  }
  
  private SignText loadLines(SignText data) {
    for (int i = 0; i < 4; i++) {
      Component unfilteredMessage = loadLine(data.getMessage(i, false));
      Component filteredMessage = loadLine(data.getMessage(i, true));
      data = data.setMessage(i, unfilteredMessage, filteredMessage);
    } 
    return data;
  }
  
  private Component loadLine(Component component) {
    Level level = this.level;
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      try {
        return ComponentUtils.resolve(ResolutionContext.create(createCommandSourceStack(null, serverLevel, this.worldPosition)), component);
      } catch (CommandSyntaxException e) {}
    } 
    return component;
  }
  
  public void updateSignText(Player player, boolean frontText, List<FilteredText> lines) {
    if (isWaxed() || !player.getUUID().equals(getPlayerWhoMayEdit()) || this.level == null) {
      LOGGER.warn("Player {} just tried to change non-editable sign", player.getPlainTextName());
      return;
    } 
    updateText(text -> setMessages(player, lines, text), frontText);
    setAllowedPlayerEditor(null);
    this.level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
  }
  
  public boolean updateText(UnaryOperator<SignText> function, boolean isFrontText) {
    SignText text = getText(isFrontText);
    return setText(function.apply(text), isFrontText);
  }
  
  private SignText setMessages(Player player, List<FilteredText> lines, SignText text) {
    for (int i = 0; i < lines.size(); i++) {
      FilteredText line = lines.get(i);
      Style currentTextStyle = text.getMessage(i, player.isTextFilteringEnabled()).getStyle();
      if (player.isTextFilteringEnabled()) {
        text = text.setMessage(i, Component.literal(line.filteredOrEmpty()).setStyle(currentTextStyle));
      } else {
        text = text.setMessage(i, Component.literal(line.raw()).setStyle(currentTextStyle), Component.literal(line.filteredOrEmpty()).setStyle(currentTextStyle));
      } 
    } 
    return text;
  }
  
  public boolean setText(SignText text, boolean isFrontText) {
    return isFrontText ? setFrontText(text) : setBackText(text);
  }
  
  private boolean setBackText(SignText text) {
    if (text != this.backText) {
      this.backText = text;
      markUpdated();
      return true;
    } 
    return false;
  }
  
  private boolean setFrontText(SignText text) {
    if (text != this.frontText) {
      this.frontText = text;
      markUpdated();
      return true;
    } 
    return false;
  }
  
  public boolean canExecuteClickCommands(boolean isFrontText, Player player) {
    return (isWaxed() && getText(isFrontText).hasAnyClickCommands(player));
  }
  
  public boolean executeClickCommandsIfPresent(ServerLevel level, Player player, BlockPos pos, boolean isFrontText) {
    assert false : "Decompilation failed at line #191 -> offsets [0]";
    assert false : "Decompilation failed at line #192 -> offsets [3, 190]";
    assert false : "Decompilation failed at line #193 -> offsets [40]";
    assert false : "Decompilation failed at line #194 -> offsets [49]";
    assert false : "Decompilation failed at line #195 -> offsets [56]";
    assert false : "Decompilation failed at line #196 -> offsets [104]";
    assert false : "Decompilation failed at line #197 -> offsets [111]";
    assert false : "Decompilation failed at line #198 -> offsets [132]";
    assert false : "Decompilation failed at line #199 -> offsets [135]";
    assert false : "Decompilation failed at line #200 -> offsets [138]";
    assert false : "Decompilation failed at line #201 -> offsets [145]";
    assert false : "Decompilation failed at line #202 -> offsets [154]";
    assert false : "Decompilation failed at line #203 -> offsets [157]";
    assert false : "Decompilation failed at line #204 -> offsets [160]";
    assert false : "Decompilation failed at line #205 -> offsets [167]";
    assert false : "Decompilation failed at line #206 -> offsets [184]";
    assert false : "Decompilation failed at line #207 -> offsets [187]";
    assert false : "Decompilation failed at line #212 -> offsets [196]";
  }
  
  private static CommandSourceStack createCommandSourceStack(Player player, ServerLevel level, BlockPos pos) {
    String textName = (player == null) ? "Sign" : player.getPlainTextName();
    Component displayName = (player == null) ? Component.literal("Sign") : player.getDisplayName();
    return new CommandSourceStack(CommandSource.NULL, Vec3.atCenterOf(pos), Vec2.ZERO, level, LevelBasedPermissionSet.GAMEMASTER, textName, displayName, level.getServer(), player);
  }
  
  public ClientboundBlockEntityDataPacket getUpdatePacket() {
    return ClientboundBlockEntityDataPacket.create(this);
  }
  
  public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
    return saveCustomOnly(registries);
  }
  
  public void setAllowedPlayerEditor(UUID playerUUID) {
    this.playerWhoMayEdit = playerUUID;
  }
  
  public UUID getPlayerWhoMayEdit() {
    return this.playerWhoMayEdit;
  }
  
  private void markUpdated() {
    setChanged();
    this.level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
  }
  
  public boolean isWaxed() {
    return this.isWaxed;
  }
  
  public boolean setWaxed(boolean isWaxed) {
    if (this.isWaxed != isWaxed) {
      this.isWaxed = isWaxed;
      markUpdated();
      return true;
    } 
    return false;
  }
  
  public boolean playerIsTooFarAwayToEdit(UUID player) {
    Player editingPlayer = this.level.getPlayerByUUID(player);
    return (editingPlayer == null || !editingPlayer.isWithinBlockInteractionRange(getBlockPos(), 4.0D));
  }
  
  public static void tick(Level level, BlockPos blockPos, BlockState blockState, SignBlockEntity signBlockEntity) {
    UUID playerWhoMayEdit = signBlockEntity.getPlayerWhoMayEdit();
    if (playerWhoMayEdit != null)
      signBlockEntity.clearInvalidPlayerWhoMayEdit(signBlockEntity, level, playerWhoMayEdit); 
  }
  
  private void clearInvalidPlayerWhoMayEdit(SignBlockEntity signBlockEntity, Level level, UUID playerWhoMayEdit) {
    if (signBlockEntity.playerIsTooFarAwayToEdit(playerWhoMayEdit))
      signBlockEntity.setAllowedPlayerEditor(null); 
  }
  
  public SoundEvent getSignInteractionFailedSoundEvent() {
    return SoundEvents.WAXED_SIGN_INTERACT_FAIL;
  }
}
