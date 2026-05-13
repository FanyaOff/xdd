package net.minecraft.client.sounds;

import com.jcraft.jogg.Packet;
import com.jcraft.jogg.Page;
import com.jcraft.jogg.StreamState;
import com.jcraft.jogg.SyncState;
import com.jcraft.jorbis.Block;
import com.jcraft.jorbis.Comment;
import com.jcraft.jorbis.DspState;
import com.jcraft.jorbis.Info;
import it.unimi.dsi.fastutil.floats.FloatConsumer;
import java.io.IOException;
import java.io.InputStream;
import javax.sound.sampled.AudioFormat;

public class JOrbisAudioStream implements FloatSampleSource {
  private static final int BUFSIZE = 8192;
  
  private static final int PAGEOUT_RECAPTURE = -1;
  
  private static final int PAGEOUT_NEED_MORE_DATA = 0;
  
  private static final int PAGEOUT_OK = 1;
  
  private static final int PACKETOUT_ERROR = -1;
  
  private static final int PACKETOUT_NEED_MORE_DATA = 0;
  
  private static final int PACKETOUT_OK = 1;
  
  private final SyncState syncState = new SyncState();
  
  private final Page page = new Page();
  
  private final StreamState streamState = new StreamState();
  
  private final Packet packet = new Packet();
  
  private final Info info = new Info();
  
  private final DspState dspState = new DspState();
  
  private final Block block = new Block(this.dspState);
  
  private final AudioFormat audioFormat;
  
  private final InputStream input;
  
  private long samplesWritten;
  
  private long totalSamplesInStream = Long.MAX_VALUE;
  
  public JOrbisAudioStream(InputStream input) throws IOException {
    this.input = input;
    Comment comment = new Comment();
    Page firstPage = readPage();
    if (firstPage == null)
      throw new IOException("Invalid Ogg file - can't find first page"); 
    Packet firstPacket = readIdentificationPacket(firstPage);
    if (isError(this.info.synthesis_headerin(comment, firstPacket)))
      throw new IOException("Invalid Ogg identification packet"); 
    int headerPacketCount = 0;
    while (headerPacketCount < 2) {
      Packet packet = readPacket();
      if (packet == null)
        throw new IOException("Unexpected end of Ogg stream"); 
      if (isError(this.info.synthesis_headerin(comment, packet)))
        throw new IOException("Invalid Ogg header packet " + headerPacketCount); 
      headerPacketCount++;
    } 
    this.dspState.synthesis_init(this.info);
    this.block.init(this.dspState);
    this.audioFormat = new AudioFormat((float)this.info.rate, 16, this.info.channels, true, false);
  }
  
  private static boolean isError(int value) {
    return (value < 0);
  }
  
  public AudioFormat getFormat() {
    return this.audioFormat;
  }
  
  private boolean readToBuffer() throws IOException {
    int offset = this.syncState.buffer(8192);
    byte[] buffer = this.syncState.data;
    int bytes = this.input.read(buffer, offset, 8192);
    if (bytes == -1)
      return false; 
    this.syncState.wrote(bytes);
    return true;
  }
  
  private Page readPage() throws IOException {
    int pageOutResult;
    while (true) {
      pageOutResult = this.syncState.pageout(this.page);
      switch (pageOutResult) {
        case 1:
          if (this.page.eos() != 0)
            this.totalSamplesInStream = this.page.granulepos(); 
          return this.page;
        case 0:
          if (!readToBuffer())
            return null; 
          continue;
        case -1:
          throw new IOException("Corrupt or missing data in bitstream");
      } 
      break;
    } 
    throw new IllegalStateException("Unknown page decode result: " + pageOutResult);
  }
  
  private Packet readIdentificationPacket(Page firstPage) throws IOException {
    this.streamState.init(firstPage.serialno());
    if (isError(this.streamState.pagein(firstPage)))
      throw new IOException("Failed to parse page"); 
    int result = this.streamState.packetout(this.packet);
    if (result != 1)
      throw new IOException("Failed to read identification packet: " + result); 
    return this.packet;
  }
  
  private Packet readPacket() throws IOException {
    int packetOutResult;
    while (true) {
      Page page;
      packetOutResult = this.streamState.packetout(this.packet);
      switch (packetOutResult) {
        case 1:
          return this.packet;
        case 0:
          page = readPage();
          if (page == null)
            return null; 
          if (isError(this.streamState.pagein(page)))
            throw new IOException("Failed to parse page"); 
          continue;
        case -1:
          throw new IOException("Failed to parse packet");
      } 
      break;
    } 
    throw new IllegalStateException("Unknown packet decode result: " + packetOutResult);
  }
  
  private long getSamplesToWrite(int samples) {
    long samplesToWrite;
    long samplesAfterWrite = this.samplesWritten + (long)samples;
    if (samplesAfterWrite > this.totalSamplesInStream) {
      samplesToWrite = this.totalSamplesInStream - this.samplesWritten;
      this.samplesWritten = this.totalSamplesInStream;
    } else {
      this.samplesWritten = samplesAfterWrite;
      samplesToWrite = (long)samples;
    } 
    return samplesToWrite;
  }
  
  public boolean readChunk(FloatConsumer consumer) throws IOException {
    float[][][] pcmSampleOutput = new float[1][][];
    int[] pcmOffsetOutput = new int[this.info.channels];
    Packet packet = readPacket();
    if (packet == null)
      return false; 
    if (isError(this.block.synthesis(packet)))
      throw new IOException("Can't decode audio packet"); 
    this.dspState.synthesis_blockin(this.block);
    int samples;
    while ((samples = this.dspState.synthesis_pcmout(pcmSampleOutput, pcmOffsetOutput)) > 0) {
      float[][] channelSamples = pcmSampleOutput[0];
      long samplesToWrite = getSamplesToWrite(samples);
      switch (this.info.channels) {
        case 1:
          copyMono(channelSamples[0], pcmOffsetOutput[0], samplesToWrite, consumer);
          break;
        case 2:
          copyStereo(channelSamples[0], pcmOffsetOutput[0], channelSamples[1], pcmOffsetOutput[1], samplesToWrite, consumer);
          break;
        default:
          copyAnyChannels(channelSamples, this.info.channels, pcmOffsetOutput, samplesToWrite, consumer);
          break;
      } 
      this.dspState.synthesis_read(samples);
    } 
    return true;
  }
  
  private static void copyAnyChannels(float[][] samples, int channelCount, int[] offsets, long count, FloatConsumer output) {
    for (int j = 0; (long)j < count; j++) {
      for (int channel = 0; channel < channelCount; channel++) {
        int offset = offsets[channel];
        float val = samples[channel][offset + j];
        output.accept(val);
      } 
    } 
  }
  
  private static void copyMono(float[] samples, int offset, long count, FloatConsumer output) {
    for (int i = offset; (long)i < (long)offset + count; i++)
      output.accept(samples[i]); 
  }
  
  private static void copyStereo(float[] samples1, int offset1, float[] samples2, int offset2, long count, FloatConsumer output) {
    for (int i = 0; (long)i < count; i++) {
      output.accept(samples1[offset1 + i]);
      output.accept(samples2[offset2 + i]);
    } 
  }
  
  public void close() throws IOException {
    this.input.close();
  }
}
