package com.mojang.realmsclient.dto;

import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;

public enum ServiceQuality {
  GREAT(1, "icon/ping_5"),
  GOOD(2, "icon/ping_4"),
  OKAY(3, "icon/ping_3"),
  POOR(4, "icon/ping_2"),
  UNKNOWN(5, "icon/ping_unknown");
  
  private final int value;
  
  private final Identifier icon;
  
  ServiceQuality(int value, String iconPath) {
    this.value = value;
    this.icon = Identifier.withDefaultNamespace(iconPath);
  }
  
  public static ServiceQuality byValue(int value) {
    for (ServiceQuality quality : values()) {
      if (quality.getValue() == value)
        return quality; 
    } 
    return null;
  }
  
  public int getValue() {
    return this.value;
  }
  
  public Identifier getIcon() {
    return this.icon;
  }
  
  public static class RealmsServiceQualityJsonAdapter extends TypeAdapter<ServiceQuality> {
    private static final Logger LOGGER = LogUtils.getLogger();
    
    public void write(JsonWriter jsonWriter, ServiceQuality quality) throws IOException {
      jsonWriter.value((long)quality.value);
    }
    
    public ServiceQuality read(JsonReader jsonReader) throws IOException {
      int value = jsonReader.nextInt();
      ServiceQuality quality = ServiceQuality.byValue(value);
      if (quality == null) {
        LOGGER.warn("Unsupported ServiceQuality {}", Integer.valueOf(value));
        return ServiceQuality.UNKNOWN;
      } 
      return quality;
    }
  }
}
