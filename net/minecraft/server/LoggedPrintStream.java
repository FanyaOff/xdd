package net.minecraft.server;

import com.mojang.logging.LogUtils;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;

public class LoggedPrintStream extends PrintStream {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  protected final String name;
  
  public LoggedPrintStream(String name, OutputStream out) {
    super(out, false, StandardCharsets.UTF_8);
    this.name = name;
  }
  
  public void println(String string) {
    logLine(string);
  }
  
  public void println(Object object) {
    logLine(String.valueOf(object));
  }
  
  protected void logLine(String out) {
    LOGGER.info("[{}]: {}", this.name, out);
  }
}
