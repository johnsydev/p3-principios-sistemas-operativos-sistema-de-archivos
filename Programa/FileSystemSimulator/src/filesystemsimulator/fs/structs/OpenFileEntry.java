package filesystemsimulator.fs.structs;

import java.nio.ByteBuffer;

public class OpenFileEntry {

    public static final int SIZE = 32;

    public static final byte ACTIVE = 1;
    public static final byte INACTIVE = 0;

    // modo: son los códigos ASCII de 'R' y 'W' (0x52 y 0x57)
    public static final byte MODE_READ = 0x52;
    public static final byte MODE_WRITE = 0x57;

    // posiciones dentro de los 32 bytes 
    private static final int POS_ACTIVE = 0;
    private static final int POS_MODE = 1;
    private static final int POS_INODE = 2;     // 2 a 5
    private static final int POS_UID = 6;       // 6 a 7
    private static final int POS_PID = 8;       // 8 a 15
    private static final int POS_OPENED = 16;   // 16 a 23
    // 24 a 31: relleno en ceros

    private byte active;
    private byte mode;
    private int inode;
    private short uid;
    private long pid;
    private long openedAt;
    private int slot = -1;

    // entrada vacía
    public OpenFileEntry() {
        this.active = INACTIVE;
    }

    public OpenFileEntry(byte mode, int inode, short uid, long pid) {
        this.active = ACTIVE;
        this.mode = mode;
        this.inode = inode;
        this.uid = uid;
        this.pid = pid;
        this.openedAt = System.currentTimeMillis();
    }

    public byte[] toBytes() {
        ByteBuffer buf = ByteBuffer.allocate(SIZE);
        buf.put(POS_ACTIVE, active);
        buf.put(POS_MODE, mode);
        buf.putInt(POS_INODE, inode);
        buf.putShort(POS_UID, uid);
        buf.putLong(POS_PID, pid);
        buf.putLong(POS_OPENED, openedAt);
        return buf.array();
    }

    /** offset = dónde empieza esta entrada dentro de los bytes recibidos. */
    public static OpenFileEntry fromBytes(byte[] bytes, int offset) {
        ByteBuffer buf = ByteBuffer.wrap(bytes);
        OpenFileEntry entry = new OpenFileEntry();
        entry.active = buf.get(offset + POS_ACTIVE);
        entry.mode = buf.get(offset + POS_MODE);
        entry.inode = buf.getInt(offset + POS_INODE);
        entry.uid = buf.getShort(offset + POS_UID);
        entry.pid = buf.getLong(offset + POS_PID);
        entry.openedAt = buf.getLong(offset + POS_OPENED);
        return entry;
    }

    /** Sirve para saltar espacios vacíos sin construir el objeto. */
    public static boolean isActiveAt(byte[] bytes, int offset) {
        return bytes[offset + POS_ACTIVE] == ACTIVE;
    }

    public boolean isActive() { return active == ACTIVE; }
    public boolean isReadMode() { return mode == MODE_READ; }
    public boolean isWriteMode() { return mode == MODE_WRITE; }

    public byte getActive() { return active; }
    public byte getMode() { return mode; }
    public int getInode() { return inode; }
    public short getUid() { return uid; }
    public long getPid() { return pid; }
    public long getOpenedAt() { return openedAt; }

    public void setActive(byte active) { this.active = active; }
    public void setMode(byte mode) { this.mode = mode; }
    public int getSlot() { return slot; }
    public void setSlot(int slot) { this.slot = slot; }
}