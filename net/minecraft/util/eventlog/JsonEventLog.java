package net.minecraft.util.eventlog;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import java.io.Closeable;
import java.io.IOException;
import java.io.Writer;
import java.nio.channels.Channels;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

public class JsonEventLog<T> implements Closeable {
  private static final Gson GSON = new Gson();
  
  private final Codec<T> codec;
  
  private final FileChannel channel;
  
  private final AtomicInteger referenceCount = new AtomicInteger(1);
  
  public JsonEventLog(Codec<T> codec, FileChannel channel) {
    this.codec = codec;
    this.channel = channel;
  }
  
  public static <T> JsonEventLog<T> open(Codec<T> codec, Path path) throws IOException {
    FileChannel channel = FileChannel.open(path, StandardOpenOption.WRITE, StandardOpenOption.READ, StandardOpenOption.CREATE);
    return new JsonEventLog<>(codec, channel);
  }
  
  public void write(T event) throws IOException {
    JsonElement json = (JsonElement)this.codec.encodeStart((DynamicOps)JsonOps.INSTANCE, event).getOrThrow(IOException::new);
    this.channel.position(this.channel.size());
    Writer writer = Channels.newWriter(this.channel, StandardCharsets.UTF_8);
    GSON.toJson(json, GSON.newJsonWriter(writer));
    writer.write(10);
    writer.flush();
  }
  
  public JsonEventLogReader<T> openReader() throws IOException {
    if (this.referenceCount.get() <= 0)
      throw new IOException("Event log has already been closed"); 
    this.referenceCount.incrementAndGet();
    final JsonEventLogReader<T> reader = JsonEventLogReader.create(this.codec, Channels.newReader(this.channel, StandardCharsets.UTF_8));
    return new JsonEventLogReader<>() {
        private volatile long position;
        
        public T next() throws IOException {
          try {
            JsonEventLog.this.channel.position(this.position);
            return (T)reader.next();
          } finally {
            this.position = JsonEventLog.this.channel.position();
          } 
        }
        
        public void close() throws IOException {
          JsonEventLog.this.releaseReference();
        }
      };
  }
  
  public void close() throws IOException {
    releaseReference();
  }
  
  private void releaseReference() throws IOException {
    if (this.referenceCount.decrementAndGet() <= 0)
      this.channel.close(); 
  }
}
