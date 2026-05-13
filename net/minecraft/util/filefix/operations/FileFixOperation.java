package net.minecraft.util.filefix.operations;

import java.io.IOException;
import java.nio.file.Path;
import net.minecraft.util.worldupdate.UpgradeProgress;

public interface FileFixOperation {
  void fix(Path paramPath, UpgradeProgress paramUpgradeProgress) throws IOException;
}
