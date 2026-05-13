package net.minecraft.world.scores;

import com.mojang.authlib.GameProfile;
import java.util.function.UnaryOperator;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;

public interface ScoreHolder {
  public static final String WILDCARD_NAME = "*";
  
  public static final ScoreHolder WILDCARD = new ScoreHolder() {
      public String getScoreboardName() {
        return "*";
      }
    };
  
  default Component getDisplayName() {
    return null;
  }
  
  default Component getFeedbackDisplayName() {
    Component displayName = getDisplayName();
    if (displayName != null)
      return displayName.copy().withStyle((UnaryOperator<Style>)(style -> style.withHoverEvent(new HoverEvent.ShowText(Component.literal(getScoreboardName()))))); 
    return Component.literal(getScoreboardName());
  }
  
  static ScoreHolder forNameOnly(final String name) {
    if (name.equals("*"))
      return WILDCARD; 
    final Component feedbackName = Component.literal(name);
    return new ScoreHolder() {
        public String getScoreboardName() {
          return name;
        }
        
        public Component getFeedbackDisplayName() {
          return feedbackName;
        }
      };
  }
  
  static ScoreHolder fromGameProfile(GameProfile profile) {
    final String name = profile.name();
    return new ScoreHolder() {
        public String getScoreboardName() {
          return name;
        }
      };
  }
  
  String getScoreboardName();
}
