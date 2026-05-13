package net.minecraft.client.gui.screens.worldselection;

import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.world.level.gamerules.GameRules;

public class WorldCreationGameRulesScreen extends AbstractGameRulesScreen {
  public WorldCreationGameRulesScreen(GameRules gameRules, Consumer<Optional<GameRules>> exitCallback) {
    super(gameRules, exitCallback);
  }
  
  protected void initContent() {
    this.ruleList = this.layout.<AbstractGameRulesScreen.RuleList>addToContents(new AbstractGameRulesScreen.RuleList(this, this.gameRules));
  }
  
  protected void onDone() {
    closeAndApplyChanges();
  }
  
  public void onClose() {
    closeAndDiscardChanges();
  }
}
