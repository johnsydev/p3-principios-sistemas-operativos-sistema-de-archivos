package filesystemsimulator.fs.structs;

import filesystemsimulator.utils.ByteUtils;
import java.nio.ByteBuffer;

public class DirEntry {

    public static final int SIZE = 32;

    // posiciones dentro de los 32 bytes
    private static final int POS_INODE = 0;   // 0 a 3
    private static final int POS_TYPE = 4;    // 4
    private static final int POS_NAME = 5;    // 5 a 31

    public static final int LEN_NAME = 27;

    private int inode;      // 0 = el inodo 0 no se usa
    private byte type;      // INODE.FREE, Inode.FILE o Inode.DIR
    private String name;

    // entrada vacía
    public DirEntry() {
        this.inode = 0;
        this.type = Inode.FREE;
        this.name = "";
    }

    public DirEntry(int inode, byte type, String name) {
        this.inode = inode;
        this.type = type;
        this.name = name;
    }

    public byte[] toBytes() {
        ByteBuffer buf = ByteBuffer.allocate(SIZE);
        buf.putInt(POS_INODE, inode);
        buf.put(POS_TYPE, type);
        buf.put(POS_NAME, ByteUtils.textToBytes(name, LEN_NAME));
        return buf.array();
    }

    // offset ES dónde empieza esta entrada dentro de los bytes recibidos
    public static DirEntry fromBytes(byte[] bytes, int offset) {
        ByteBuffer buf = ByteBuffer.wrap(bytes);
        int inode = buf.getInt(offset + POS_INODE);
        byte type = buf.get(offset + POS_TYPE);
        String name = ByteUtils.bytesToText(bytes, offset + POS_NAME, LEN_NAME);
        return new DirEntry(inode, type, name);
    }

    public boolean isEmpty() {
        return inode == 0;
    }

    public int getInode() { return inode; }
    public byte getType() { return type; }
    public String getName() { return name; }

    public boolean isDir() { return type == Inode.DIR; }

    public void setInode(int inode) { this.inode = inode; }
    public void setType(byte type) { this.type = type; }
    public void setName(String name) { this.name = name; }
}