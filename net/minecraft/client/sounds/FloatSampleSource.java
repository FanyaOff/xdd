package net.minecraft.client.sounds;

import it.unimi.dsi.fastutil.floats.FloatConsumer;
import java.io.IOException;
import java.nio.ByteBuffer;

public interface FloatSampleSource extends FiniteAudioStream {
  public static final int EXPECTED_MAX_FRAME_SIZE = 8192;
  
  boolean readChunk(FloatConsumer paramFloatConsumer) throws IOException;
  
  default ByteBuffer read(int expectedSize) throws IOException {
    ChunkedSampleByteBuf output = new ChunkedSampleByteBuf(expectedSize + 8192);
    while (readChunk(output) && output.size() < expectedSize);
    return output.get();
  }
  
  default ByteBuffer readAll() throws IOException {
    ChunkedSampleByteBuf output = new ChunkedSampleByteBuf(16384);
    while (readChunk(output));
    return output.get();
  }
}
