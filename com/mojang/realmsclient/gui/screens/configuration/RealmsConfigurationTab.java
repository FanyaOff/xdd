package com.mojang.realmsclient.gui.screens.configuration;

import com.mojang.realmsclient.dto.RealmsServer;

public interface RealmsConfigurationTab {
  void updateData(RealmsServer paramRealmsServer);
  
  default void onSelected(RealmsServer serverData) {}
  
  default void onDeselected(RealmsServer serverData) {}
}
