package filesystemsimulator.fs.structs;

import java.nio.ByteBuffer;

import filesystemsimulator.utils.ByteUtils;

public class Group {

    public static final int SIZE = 32;

    public static final byte ACTIVE = 1;
    public static final byte INACTIVE = 0;

    // Posiciones dentro de los 32 bytes (A3.7)
    private static final int POS_GID = 0;
    private static final int POS_ACTIVE = 2;
    private static final int POS_NAME = 3;
    // 19 a 31: relleno en ceros

    public static final int LEN_NAME = 16;

    private short gid;
    private byte active;
    private String name;

    public Group(short gid, byte active, String name) {
        this.gid = gid;
        this.active = active;
        this.name = name;
    }

    public byte[] toBytes() {
        ByteBuffer buf = ByteBuffer.allocate(SIZE);
        buf.putShort(POS_GID, gid);
        buf.put(POS_ACTIVE, active);
        buf.put(POS_NAME, ByteUtils.textToBytes(name, LEN_NAME));
        return buf.array();
    }

    /** offset = dónde empieza este grupo dentro de los bytes recibidos. */
    public static Group fromBytes(byte[] bytes, int offset) {
        ByteBuffer buf = ByteBuffer.wrap(bytes);
        short gid = buf.getShort(offset + POS_GID);
        byte active = buf.get(offset + POS_ACTIVE);
        String name = ByteUtils.bytesToText(bytes, offset + POS_NAME, LEN_NAME);
        return new Group(gid, active, name);
    }

    /** Sirve para saltar espacios vacíos sin construir el objeto. */
    public static boolean isActiveAt(byte[] bytes, int offset) {
        return bytes[offset + POS_ACTIVE] == ACTIVE;
    }

    public boolean isActive() {
        return active == ACTIVE;
    }

    public short getGid() { return gid; }
    public byte getActive() { return active; }
    public String getName() { return name; }

    public void setActive(byte active) { this.active = active; }
    public void setName(String name) { this.name = name; }
}