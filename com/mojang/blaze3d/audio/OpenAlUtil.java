package com.mojang.blaze3d.audio;

import com.mojang.logging.LogUtils;
import javax.sound.sampled.AudioFormat;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC10;
import org.slf4j.Logger;

public class OpenAlUtil {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static String alErrorToString(int error) {
    switch (error) {
      case 40961:
      
      case 40962:
      
      case 40963:
      
      case 40964:
      
      case 40965:
      
      default:
        break;
    } 
    return 




      
      "An unrecognized error occurred.";
  }
  
  public static boolean checkALError(String location) {
    int error = AL10.alGetError();
    if (error != 0) {
      LOGGER.error("{}: {}", location, alErrorToString(error));
      return true;
    } 
    return false;
  }
  
  private static String alcErrorToString(int error) {
    switch (error) {
      case 40961:
      
      case 40962:
      
      case 40964:
      
      case 40963:
      
      case 40965:
      
      default:
        break;
    } 
    return 




      
      "An unrecognized error occurred.";
  }
  
  public static boolean checkALCError(long device, String location) {
    int error = ALC10.alcGetError(device);
    if (error != 0) {
      LOGGER.error("{} ({}): {}", location, device, alcErrorToString(error));
      return true;
    } 
    return false;
  }
  
  public static int audioFormatToOpenAl(AudioFormat audioFormat) {
    AudioFormat.Encoding encoding = audioFormat.getEncoding();
    int channels = audioFormat.getChannels();
    int sampleSizeInBits = audioFormat.getSampleSizeInBits();
    if (encoding.equals(AudioFormat.Encoding.PCM_UNSIGNED) || encoding.equals(AudioFormat.Encoding.PCM_SIGNED))
      if (channels == 1) {
        if (sampleSizeInBits == 8)
          return 4352; 
        if (sampleSizeInBits == 16)
          return 4353; 
      } else if (channels == 2) {
        if (sampleSizeInBits == 8)
          return 4354; 
        if (sampleSizeInBits == 16)
          return 4355; 
      }  
    throw new IllegalArgumentException("Invalid audio format: " + String.valueOf(audioFormat));
  }
}
