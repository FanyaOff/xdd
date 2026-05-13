package net.minecraft.server;

import com.google.common.collect.Lists;
import java.io.IOException;
import java.util.List;
import org.apache.commons.lang3.StringUtils;

public class ChainedJsonException extends IOException {
  private final List<Entry> entries = Lists.newArrayList();
  
  private final String message;
  
  public ChainedJsonException(String message) {
    this.entries.add(new Entry());
    this.message = message;
  }
  
  public ChainedJsonException(String message, Throwable cause) {
    super(cause);
    this.entries.add(new Entry());
    this.message = message;
  }
  
  public void prependJsonKey(String key) {
    this.entries.get(0).addJsonKey(key);
  }
  
  public void setFilenameAndFlush(String filename) {
    ((Entry)this.entries.get(0)).filename = filename;
    this.entries.add(0, new Entry());
  }
  
  public String getMessage() {
    return "Invalid " + String.valueOf(this.entries.get(this.entries.size() - 1)) + ": " + this.message;
  }
  
  public static ChainedJsonException forException(Exception e) {
    if (e instanceof ChainedJsonException) {
      ChainedJsonException chainedJsonException = (ChainedJsonException)e;
      return chainedJsonException;
    } 
    String message = e.getMessage();
    if (e instanceof java.io.FileNotFoundException)
      message = "File not found"; 
    return new ChainedJsonException(message, e);
  }
  
  public static class Entry {
    private String filename;
    
    private final List<String> jsonKeys = Lists.newArrayList();
    
    private void addJsonKey(String name) {
      this.jsonKeys.add(0, name);
    }
    
    public String getFilename() {
      return this.filename;
    }
    
    public String getJsonKeys() {
      return StringUtils.join(this.jsonKeys, "->");
    }
    
    public String toString() {
      if (this.filename != null) {
        if (this.jsonKeys.isEmpty())
          return this.filename; 
        return this.filename + " " + this.filename;
      } 
      if (this.jsonKeys.isEmpty())
        return "(Unknown file)"; 
      return "(Unknown file) " + getJsonKeys();
    }
  }
}
