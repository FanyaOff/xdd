package net.minecraft.util.filefix.virtualfilesystem;

import java.io.IOException;
import java.net.URI;
import java.nio.channels.FileChannel;
import java.nio.channels.SeekableByteChannel;
import java.nio.file.AccessMode;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.DirectoryStream;
import java.nio.file.FileStore;
import java.nio.file.FileSystem;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributeView;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileAttribute;
import java.nio.file.attribute.FileTime;
import java.nio.file.spi.FileSystemProvider;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.minecraft.util.DummyFileAttributes;
import net.minecraft.util.filefix.virtualfilesystem.exception.CowFSDirectoryNotEmptyException;
import net.minecraft.util.filefix.virtualfilesystem.exception.CowFSFileAlreadyExistsException;
import net.minecraft.util.filefix.virtualfilesystem.exception.CowFSFileSystemException;
import net.minecraft.util.filefix.virtualfilesystem.exception.CowFSNoSuchFileException;

public class CopyOnWriteFSProvider extends FileSystemProvider {
  public static final String SCHEME = "x-mc-copy-on-write";
  
  private static final BasicFileAttributeView DUMMY_DIRECTORY_VIEW = new BasicFileAttributeView() {
      public String name() {
        return "basic";
      }
      
      public BasicFileAttributes readAttributes() {
        return DummyFileAttributes.DIRECTORY;
      }
      
      public void setTimes(FileTime lastModifiedTime, FileTime lastAccessTime, FileTime createTime) throws IOException {}
    };
  
  private final CopyOnWriteFileSystem fs;
  
  public CopyOnWriteFSProvider(CopyOnWriteFileSystem fileSystem) {
    this.fs = fileSystem;
  }
  
  public String getScheme() {
    return "x-mc-copy-on-write";
  }
  
  public FileSystem newFileSystem(URI uri, Map<String, ?> env) throws IOException {
    throw new UnsupportedOperationException();
  }
  
  public FileSystem getFileSystem(URI uri) {
    throw new UnsupportedOperationException();
  }
  
  public Path getPath(URI uri) {
    throw new UnsupportedOperationException();
  }
  
  public SeekableByteChannel newByteChannel(Path path, Set<? extends OpenOption> options, FileAttribute<?>... attrs) throws IOException {
    return newChannel(path, options, attrs, Files::newByteChannel);
  }
  
  public FileChannel newFileChannel(Path path, Set<? extends OpenOption> options, FileAttribute<?>... attrs) throws IOException {
    return newChannel(path, options, attrs, FileChannel::open);
  }
  
  private synchronized <C> C newChannel(Path path, Set<? extends OpenOption> options, FileAttribute<?>[] attrs, ChannelFactory<C> channelFactory) throws IOException {
    assert false : "Decompilation failed at line #95 -> offsets [0]";
    assert false : "Decompilation failed at line #96 -> offsets [6]";
    assert false : "Decompilation failed at line #97 -> offsets [18]";
    assert false : "Decompilation failed at line #99 -> offsets [28, 252]";
    assert false : "Decompilation failed at line #100 -> offsets [90]";
    assert false : "Decompilation failed at line #101 -> offsets [97]";
    assert false : "Decompilation failed at line #104 -> offsets [104]";
    assert false : "Decompilation failed at line #106 -> offsets [109]";
    assert false : "Decompilation failed at line #108 -> offsets [126]";
    assert false : "Decompilation failed at line #110 -> offsets [144]";
    assert false : "Decompilation failed at line #111 -> offsets [168]";
    assert false : "Decompilation failed at line #112 -> offsets [191]";
    assert false : "Decompilation failed at line #113 -> offsets [200]";
    assert false : "Decompilation failed at line #114 -> offsets [213]";
    assert false : "Decompilation failed at line #115 -> offsets [227]";
    assert false : "Decompilation failed at line #116 -> offsets [234]";
    assert false : "Decompilation failed at line #118 -> offsets [239]";
  }
  
  private static boolean wantsWrite(Set<? extends OpenOption> options) {
    return (options.contains(StandardOpenOption.WRITE) || (
      !options.contains(StandardOpenOption.READ) && options.contains(StandardOpenOption.APPEND)));
  }
  
  public synchronized DirectoryStream<Path> newDirectoryStream(Path dir, DirectoryStream.Filter<? super Path> filter) throws IOException {
    CopyOnWriteFSPath cowPath = CopyOnWriteFSPath.asCow(dir);
    DirectoryNode directoryNode = this.fs.fileTree().directoryByPath(cowPath);
    final List<Path> result = new ArrayList<>();
    for (Node childNode : directoryNode.children()) {
      Path path = childNode.path();
      if (filter.accept(path))
        result.add(path); 
    } 
    return new DirectoryStream<>(this) {
        public void close() {}
        
        public Iterator<Path> iterator() {
          return result.iterator();
        }
      };
  }
  
  public synchronized void createDirectory(Path dir, FileAttribute<?>... attrs) throws IOException {
    CopyOnWriteFSPath cowPath = CopyOnWriteFSPath.asCow(dir);
    CopyOnWriteFSPath parent = cowPath.getParent();
    if (parent == null)
      throw new CowFSFileAlreadyExistsException(cowPath.toString()); 
    DirectoryNode parentFolder = this.fs.fileTree().directoryByPath(parent);
    String folderName = Objects.<CopyOnWriteFSPath>requireNonNull(cowPath.getFileName()).toString();
    if (parentFolder.getChild(folderName) != null)
      throw new CowFSFileAlreadyExistsException(cowPath.toString()); 
    parentFolder.addChild(new DirectoryNode(cowPath));
  }
  
  public synchronized void delete(Path path) throws IOException {
    CopyOnWriteFSPath cowPath = CopyOnWriteFSPath.asCow(path);
    Node node = this.fs.fileTree().byPath(cowPath);
    if (node.parent == null)
      throw new CowFSFileSystemException("Can't remove root"); 
    String name = Objects.<String>requireNonNull(node.name());
    if (node instanceof DirectoryNode) {
      DirectoryNode directoryNode = (DirectoryNode)node;
      if (!directoryNode.children().isEmpty())
        throw new CowFSDirectoryNotEmptyException(cowPath.toString()); 
    } else if (node instanceof FileNode) {
      FileNode fileNode = (FileNode)node;
      fileNode.deleteCopy();
    } 
    node.parent.removeChild(name);
  }
  
  public void copy(Path source, Path target, CopyOption... options) throws IOException {
    throw new UnsupportedOperationException();
  }
  
  public synchronized void move(Path source, Path target, CopyOption... options) throws IOException {
    CopyOnWriteFSPath sourceCow = CopyOnWriteFSPath.asCow(source);
    CopyOnWriteFSPath targetCow = CopyOnWriteFSPath.asCow(target);
    if (sourceCow.isRoot())
      throw new CowFSFileSystemException(String.valueOf(sourceCow) + ": can't move root directory"); 
    boolean replaceExisting = false;
    for (CopyOption option : options) {
      if (option.equals(StandardCopyOption.ATOMIC_MOVE))
        throw new AtomicMoveNotSupportedException(sourceCow.toString(), targetCow.toString(), "CowFs does not support atomic move"); 
      if (option.equals(StandardCopyOption.REPLACE_EXISTING))
        replaceExisting = true; 
    } 
    Node sourceNode = this.fs.fileTree().byPathOrNull(sourceCow);
    if (sourceNode == null)
      throw new CowFSNoSuchFileException(sourceCow.toString()); 
    CopyOnWriteFSPath parent = targetCow.toAbsolutePath().getParent();
    if (parent == null)
      throw new CowFSFileAlreadyExistsException(targetCow.toString()); 
    Node targetParentNode = this.fs.fileTree().byPathOrNull(parent);
    if (targetParentNode instanceof DirectoryNode) {
      DirectoryNode folderTarget = (DirectoryNode)targetParentNode;
      String newName = Objects.<CopyOnWriteFSPath>requireNonNull(targetCow.getFileName()).toString();
      Node oldChild = folderTarget.getChild(newName);
      if (oldChild != null) {
        if (oldChild.equals(sourceNode))
          return; 
        if (replaceExisting) {
          folderTarget.removeChild(newName);
        } else {
          throw new CowFSFileAlreadyExistsException(targetCow.toString());
        } 
      } 
      Objects.<DirectoryNode>requireNonNull(sourceNode.parent).removeChild(Objects.<String>requireNonNull(sourceNode.name()));
      sourceNode.setPath(targetCow);
      folderTarget.addChild(sourceNode);
      return;
    } 
    throw new CowFSNoSuchFileException(targetCow.toString());
  }
  
  public boolean isSameFile(Path path, Path path2) {
    throw new UnsupportedOperationException();
  }
  
  public boolean isHidden(Path path) {
    throw new UnsupportedOperationException();
  }
  
  public FileStore getFileStore(Path path) {
    throw new UnsupportedOperationException();
  }
  
  public synchronized void checkAccess(Path path, AccessMode... modes) throws IOException {
    assert false : "Decompilation failed at line #255 -> offsets [0]";
    assert false : "Decompilation failed at line #256 -> offsets [5]";
    assert false : "Decompilation failed at line #257 -> offsets [18]";
    assert false : "Decompilation failed at line #259 -> offsets [74]";
    assert false : "Decompilation failed at line #260 -> offsets [84]";
    assert false : "Decompilation failed at line #261 -> offsets [96]";
    assert false : "Decompilation failed at line #262 -> offsets [98]";
    assert false : "Decompilation failed at line #263 -> offsets [114]";
  }
  
  public synchronized <V extends java.nio.file.attribute.FileAttributeView> V getFileAttributeView(Path path, Class<V> type, LinkOption... options) {
    assert false : "Decompilation failed at line #268 -> offsets [0]";
    assert false : "Decompilation failed at line #269 -> offsets [6]";
    assert false : "Decompilation failed at line #270 -> offsets [20, 132]";
    assert false : "Decompilation failed at line #272 -> offsets [74]";
    assert false : "Decompilation failed at line #273 -> offsets [81]";
    assert false : "Decompilation failed at line #275 -> offsets [87]";
    assert false : "Decompilation failed at line #277 -> offsets [91]";
    assert false : "Decompilation failed at line #279 -> offsets [111]";
    assert false : "Decompilation failed at line #280 -> offsets [118]";
    assert false : "Decompilation failed at line #297 -> offsets [131]";
  }
  
  public synchronized <A extends BasicFileAttributes> A readAttributes(Path path, Class<A> type, LinkOption... options) throws IOException {
    assert false : "Decompilation failed at line #305 -> offsets [0]";
    assert false : "Decompilation failed at line #306 -> offsets [6]";
    assert false : "Decompilation failed at line #307 -> offsets [20, 101]";
    assert false : "Decompilation failed at line #308 -> offsets [78]";
    assert false : "Decompilation failed at line #309 -> offsets [84]";
  }
  
  public Map<String, Object> readAttributes(Path path, String attributes, LinkOption... options) {
    throw new UnsupportedOperationException();
  }
  
  public void setAttribute(Path path, String attribute, Object value, LinkOption... options) {
    throw new UnsupportedOperationException();
  }
  
  public synchronized CopyOnWriteFSPath getRealPath(CopyOnWriteFSPath path) throws CowFSNoSuchFileException {
    return (this.fs.fileTree().byPath(path.toAbsolutePath())).path;
  }
  
  @FunctionalInterface
  private static interface ChannelFactory<C> {
    C newChannel(Path param1Path, Set<? extends OpenOption> param1Set, FileAttribute<?>... param1VarArgs) throws IOException;
  }
}
