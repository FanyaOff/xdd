package net.minecraft.client.gui.components.debug;

import com.mojang.blaze3d.systems.GpuSurface;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

public class DebugEntryFps implements DebugScreenEntry {
  public void display(DebugScreenDisplayer displayer, Level serverOrClientLevel, LevelChunk clientChunk, LevelChunk serverChunk) {
    Minecraft minecraft = Minecraft.getInstance();
    int framerateLimit = minecraft.getFramerateLimitTracker().getFramerateLimit();
    Optional<GpuSurface.Configuration> surfaceConfiguration = minecraft.windowSurface().currentConfiguration();
    displayer.addPriorityLine(String.format(Locale.ROOT, "%d fps T: %s%s", 
          minecraft.getFps(), 
          (framerateLimit == 260) ? "inf" : framerateLimit, 
          presentModeName(surfaceConfiguration.<GpuSurface.PresentMode>map(GpuSurface.Configuration::presentMode).orElse(null))));
  }
  
  public boolean isAllowed(boolean reducedDebugInfo) {
    return true;
  }
  
  private static String presentModeName(GpuSurface.PresentMode mode) {
    assert false : "Decompilation failed at line #33 -> offsets [0, 76]";
    assert false : "Decompilation failed at line #34 -> offsets [54]";
    assert false : "Decompilation failed at line #35 -> offsets [59]";
    assert false : "Decompilation failed at line #36 -> offsets [64]";
    assert false : "Decompilation failed at line #37 -> offsets [69]";
    assert false : "Decompilation failed at line #38 -> offsets [74]";
  }
}
