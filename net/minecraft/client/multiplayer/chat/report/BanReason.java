package net.minecraft.client.multiplayer.chat.report;

import net.minecraft.network.chat.Component;

public enum BanReason {
  GENERIC_VIOLATION("generic_violation"),
  FALSE_REPORTING("false_reporting"),
  HATE_SPEECH("hate_speech"),
  HATE_TERRORISM_NOTORIOUS_FIGURE("hate_terrorism_notorious_figure"),
  HARASSMENT_OR_BULLYING("harassment_or_bullying"),
  DEFAMATION_IMPERSONATION_FALSE_INFORMATION("defamation_impersonation_false_information"),
  DRUGS("drugs"),
  FRAUD("fraud"),
  SPAM_OR_ADVERTISING("spam_or_advertising"),
  NUDITY_OR_PORNOGRAPHY("nudity_or_pornography"),
  SEXUALLY_INAPPROPRIATE("sexually_inappropriate"),
  EXTREME_VIOLENCE_OR_GORE("extreme_violence_or_gore"),
  IMMINENT_HARM_TO_PERSON_OR_PROPERTY("imminent_harm_to_person_or_property");
  
  private final Component title;
  
  BanReason(String name) {
    this.title = Component.translatable("gui.banned.reason." + name);
  }
  
  public Component title() {
    return this.title;
  }
  
  public static BanReason byId(int id) {
    switch (id) {
      case 17:
      case 19:
      case 23:
      case 31:
      
      case 2:
      
      case 5:
      
      case 16:
      case 25:
      
      case 21:
      
      case 27:
      
      case 28:
      
      case 29:
      
      case 30:
      
      case 32:
      
      case 33:
      case 35:
      case 36:
      
      case 34:
      
      case 53:
      
      default:
        break;
    } 
    return 














      
      null;
  }
}
