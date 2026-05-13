package com.mojang.blaze3d;

import com.mojang.jtracy.TracyClient;
import com.mojang.logging.LogListeners;
import org.slf4j.event.Level;

public class TracyBootstrap {
  private static boolean setup;
  
  public static void setup() {
    if (setup)
      return; 
    TracyClient.load();
    if (!TracyClient.isAvailable())
      return; 
    LogListeners.addListener("Tracy", (message, level) -> TracyClient.message(message, messageColor(level)));
    setup = true;
  }
  
  private static int messageColor(Level level) {
    switch (level) {
      default:
      
      case DEBUG:
      
      case WARN:
      
      case ERROR:
        break;
    } 
    return 


      
      16755370;
  }
}
