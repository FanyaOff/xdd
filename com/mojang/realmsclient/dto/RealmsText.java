package com.mojang.realmsclient.dto;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.realmsclient.util.JsonUtils;
import java.util.Objects;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;

public class RealmsText {
  private static final String TRANSLATION_KEY = "translationKey";
  
  private static final String ARGS = "args";
  
  private final String translationKey;
  
  private final String[] args;
  
  private RealmsText(String translationKey, String[] args) {
    this.translationKey = translationKey;
    this.args = args;
  }
  
  public Component createComponent(Component fallback) {
    return Objects.<Component>requireNonNullElse(createComponent(), fallback);
  }
  
  public Component createComponent() {
    if (!Language.getInstance().has(this.translationKey))
      return null; 
    if (this.args == null)
      return Component.translatable(this.translationKey); 
    return Component.translatable(this.translationKey, this.args);
  }
  
  public static RealmsText parse(JsonObject jsonObject) {
    String[] args;
    String translationKey = JsonUtils.getRequiredString("translationKey", jsonObject);
    JsonElement argsJsonElement = jsonObject.get("args");
    if (argsJsonElement == null || argsJsonElement.isJsonNull()) {
      args = null;
    } else {
      JsonArray argsJsonArray = argsJsonElement.getAsJsonArray();
      args = new String[argsJsonArray.size()];
      for (int i = 0; i < argsJsonArray.size(); i++)
        args[i] = argsJsonArray.get(i).getAsString(); 
    } 
    return new RealmsText(translationKey, args);
  }
  
  public String toString() {
    return this.translationKey;
  }
}
