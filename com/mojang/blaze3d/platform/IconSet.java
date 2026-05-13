package com.mojang.blaze3d.platform;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.IoSupplier;
import org.apache.commons.lang3.ArrayUtils;

public enum IconSet {
  RELEASE(new String[] { "icons" }),
  SNAPSHOT(new String[] { "icons", "snapshot" });
  
  private final String[] path;
  
  IconSet(String... path) {
    this.path = path;
  }
  
  public List<IoSupplier<InputStream>> getStandardIcons(PackResources resources) throws IOException {
    return List.of(
        getFile(resources, "icon_16x16.png"), 
        getFile(resources, "icon_32x32.png"), 
        getFile(resources, "icon_48x48.png"), 
        getFile(resources, "icon_128x128.png"), 
        getFile(resources, "icon_256x256.png"));
  }
  
  public IoSupplier<InputStream> getMacIcon(PackResources resources) throws IOException {
    return getFile(resources, "minecraft.icns");
  }
  
  private IoSupplier<InputStream> getFile(PackResources resources, String fileName) throws IOException {
    String[] fullPath = ArrayUtils.<String>add(this.path, fileName);
    IoSupplier<InputStream> resource = resources.getRootResource(fullPath);
    if (resource == null)
      throw new FileNotFoundException(String.join("/", fullPath)); 
    return resource;
  }
}
