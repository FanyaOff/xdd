package net.minecraft.client.gui.components.debug;

import java.util.Collection;
import net.minecraft.resources.Identifier;

public interface DebugScreenDisplayer {
  void addPriorityLine(String paramString);
  
  void addLine(String paramString);
  
  void addToGroup(Identifier paramIdentifier, Collection<String> paramCollection);
  
  void addToGroup(Identifier paramIdentifier, String paramString);
}
