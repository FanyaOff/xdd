package net.minecraft.util.filefix.virtualfilesystem;

abstract class Node {
  protected DirectoryNode parent;
  
  protected CopyOnWriteFSPath path;
  
  protected Node(CopyOnWriteFSPath cowPath) {
    setPath(cowPath);
  }
  
  public String name() {
    CopyOnWriteFSPath fileName = this.path.getFileName();
    return (fileName == null) ? null : fileName.toString();
  }
  
  protected void setParent(DirectoryNode parent) {
    this.parent = parent;
  }
  
  protected void setPath(CopyOnWriteFSPath path) {
    this.path = path.normalize().toAbsolutePath();
  }
  
  public CopyOnWriteFSPath path() {
    return this.path;
  }
}
