package net.minecraft.client.gui.screens.options;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.client.gui.components.LoadingDotsWidget;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.AbstractGameRulesScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.network.protocol.game.ServerboundSetGameRulePacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleMap;
import net.minecraft.world.level.gamerules.GameRules;

public class InWorldGameRulesScreen extends AbstractGameRulesScreen implements HasGamemasterPermissionReaction {
  private static final Component PENDING_TEXT = Component.translatable("editGamerule.inGame.downloadingGamerules");
  
  private final GameRuleMap initialValues = GameRuleMap.of();
  
  private final List<GameRule<?>> serverProvidedRules = new ArrayList<>();
  
  private final ClientPacketListener connection;
  
  private final Screen lastScreen;
  
  private LoadingDotsWidget loadingDotsWidget;
  
  private boolean receivedServerValues = false;
  
  public InWorldGameRulesScreen(ClientPacketListener connection, Consumer<Optional<GameRules>> exitCallback, Screen lastScreen) {
    super(new GameRules(connection.enabledFeatures()), exitCallback);
    this.connection = connection;
    this.lastScreen = lastScreen;
  }
  
  protected void initContent() {
    this.loadingDotsWidget = new LoadingDotsWidget(this.font, PENDING_TEXT);
    this.layout.addToContents(this.loadingDotsWidget);
    this.connection.send(new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.REQUEST_GAMERULE_VALUES));
  }
  
  protected void onDone() {
    List<ServerboundSetGameRulePacket.Entry> changedEntries = new ArrayList<>();
    this.initialValues.keySet().forEach(rule -> collectChangedGameRule(rule, changedEntries));
    if (!changedEntries.isEmpty())
      this.connection.send(new ServerboundSetGameRulePacket(changedEntries)); 
    closeAndApplyChanges();
  }
  
  private <T> void collectChangedGameRule(GameRule<T> rule, List<ServerboundSetGameRulePacket.Entry> entries) {
    if (hasGameRuleChanged(rule)) {
      T currentValue = this.gameRules.get(rule);
      BuiltInRegistries.GAME_RULE.getResourceKey(rule).ifPresent(key -> entries.add(new ServerboundSetGameRulePacket.Entry(key, 
              
              rule.serialize(currentValue))));
    } 
  }
  
  public void onClose() {
    if (hasPendingChanges()) {
      this.minecraft.gui.setScreen(new ConfirmScreen(confirmed -> {
              if (confirmed) {
                closeAndDiscardChanges();
              } else {
                this.minecraft.gui.setScreen(this);
              } 
            }, Component.translatable("editGamerule.inGame.discardChanges.title"), 
            Component.translatable("editGamerule.inGame.discardChanges.message")));
    } else {
      closeAndDiscardChanges();
    } 
  }
  
  private boolean hasPendingChanges() {
    return this.initialValues.keySet().stream().anyMatch(this::hasGameRuleChanged);
  }
  
  private <T> boolean hasGameRuleChanged(GameRule<T> rule) {
    return !this.gameRules.<boolean>get(rule).equals(this.initialValues.get(rule));
  }
  
  public void onGameRuleValuesUpdated(Map<ResourceKey<GameRule<?>>, String> values) {
    if (this.receivedServerValues)
      return; 
    this.receivedServerValues = true;
    values.forEach((key, valueStr) -> {
          GameRule<?> rule = BuiltInRegistries.GAME_RULE.getValue(key);
          if (rule != null) {
            this.serverProvidedRules.add(rule);
            initializeGameRuleValue(rule, valueStr);
          } 
        });
    if (this.loadingDotsWidget != null)
      removeWidget(this.loadingDotsWidget); 
    GameRules serverGameRules = new GameRules(this.serverProvidedRules);
    this.ruleList = this.layout.<AbstractGameRulesScreen.RuleList>addToContents(new AbstractGameRulesScreen.RuleList(this, serverGameRules));
    addRenderableWidget(this.ruleList);
    repositionElements();
  }
  
  private <T> void initializeGameRuleValue(GameRule<T> rule, String valueStr) {
    rule.deserialize(valueStr).result().ifPresent(value -> {
          this.initialValues.set(rule, value);
          this.gameRules.set(rule, value, null);
        });
  }
  
  public void onGamemasterPermissionChanged(boolean hasGamemasterPermission) {
    if (!hasGamemasterPermission) {
      this.minecraft.gui.setScreen(this.lastScreen);
      Screen screen = this.minecraft.gui.screen();
      if (screen instanceof HasGamemasterPermissionReaction) {
        HasGamemasterPermissionReaction hasGamemasterPermissionReaction = (HasGamemasterPermissionReaction)screen;
        hasGamemasterPermissionReaction.onGamemasterPermissionChanged(hasGamemasterPermission);
      } 
    } 
  }
}
