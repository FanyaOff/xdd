package net.minecraft.network.protocol.handshake;

public enum ClientIntent {
  STATUS, LOGIN, TRANSFER;
  
  private static final int STATUS_ID = 1;
  
  private static final int LOGIN_ID = 2;
  
  private static final int TRANSFER_ID = 3;
  
  public static ClientIntent byId(int id) {
    assert false : "Decompilation failed at line #16 -> offsets [0, 60]";
    assert false : "Decompilation failed at line #17 -> offsets [28]";
    assert false : "Decompilation failed at line #18 -> offsets [34]";
    assert false : "Decompilation failed at line #19 -> offsets [40]";
    assert false : "Decompilation failed at line #20 -> offsets [46]";
  }
  
  public int id() {
    switch (ordinal()) {
      default:
        throw new MatchException(null, null);
      case 0:
      
      case 1:
      
      case 2:
        break;
    } 
    return 

      
      3;
  }
}
