package net.minecraft.util.filefix;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.util.FileUtil;
import org.slf4j.Logger;

public class FileFixUtil {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  public static final String NAMESPACE_PATTERN = "([a-z0-9_.-]+)";
  
  public static void moveFile(Path baseDirectory, String from, String to) throws IOException {
    Path fromAbsolute = baseDirectory.resolve(from);
    if (!Files.exists(fromAbsolute))
      return; 
    Path toAbsolute = baseDirectory.resolve(to);
    if (Files.exists(toAbsolute)) {
      LOGGER.warn("Target already exists, skipping move from {} to {}", from, to);
      return;
    } 
    FileUtil.createDirectoriesSafe(toAbsolute.getParent());
    Files.move(fromAbsolute, toAbsolute, StandardCopyOption.COPY_ATTRIBUTES);
  }
  
  public static void deleteFileOrEmptyDirectory(Path baseDirectory, String file) throws IOException {
    Path toDelete = baseDirectory.resolve(file);
    if (!Files.exists(toDelete))
      return; 
    if (Files.isDirectory(toDelete))
      try {
        List<Path> list;
        try (Stream<Path> paths = Files.list(toDelete)) {
          list = paths.toList();
          if (list.size() == 1 && list.getFirst().getFileName().toString().equals(".DS_Store")) {
            LOGGER.debug("Attempting to delete DS_Store at '{}'", toDelete);
            if (!Files.deleteIfExists(list.getFirst()))
              LOGGER.warn("Failed to delete file '{}' at '{}'", list.getFirst(), toDelete); 
          } 
        } 
        try (Stream<Path> paths = Files.list(toDelete)) {
          list = paths.toList();
        } 
        if (!list.isEmpty()) {
          LOGGER.warn("Failed to delete directory '{}', as it's not empty. Content: {}", toDelete, list);
          return;
        } 
      } catch (IOException e) {
        LOGGER.warn("Failed to delete directory '{}' because {}", toDelete, e.toString());
        return;
      }  
    Files.deleteIfExists(toDelete);
  }
}
