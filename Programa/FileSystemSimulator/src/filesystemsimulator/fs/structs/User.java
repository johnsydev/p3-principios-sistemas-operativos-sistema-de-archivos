package filesystemsimulator.fs.structs;

import java.nio.ByteBuffer;

import filesystemsimulator.utils.ByteUtils;

public class User {

    public static final int SIZE = 128;

    public static final byte ACTIVE = 1;
    public static final byte INACTIVE = 0;

    // Posiciones dentro de los 128 bytes 
    private static final int POS_UID = 0;
    private static final int POS_GID = 2;
    private static final int POS_ACTIVE = 4;
    private static final int POS_USERNAME = 5;
    private static final int POS_FULL_NAME = 21;
    private static final int POS_PASSWORD = 69;
    private static final int POS_HOME_INODE = 101;
    // 105 a 127: relleno en ceros

    public static final int LEN_USERNAME = 16;
    public static final int LEN_FULL_NAME = 48;
    public static final int LEN_PASSWORD = 32;

    private short uid;
    private short gid;
    private byte active;
    private String username;
    private String fullName;
    private String password;
    private int homeInode;

    public User(short uid, short gid, byte active, String username,
                String fullName, String password, int homeInode) {
        this.uid = uid;
        this.gid = gid;
        this.active = active;
        this.username = username;
        this.fullName = fullName;
        this.password = password;
        this.homeInode = homeInode;
    }

    public byte[] toBytes() {
        ByteBuffer buf = ByteBuffer.allocate(SIZE);
        buf.putShort(POS_UID, uid);
        buf.putShort(POS_GID, gid);
        buf.put(POS_ACTIVE, active);
        buf.put(POS_USERNAME, ByteUtils.textToBytes(username, LEN_USERNAME));
        buf.put(POS_FULL_NAME, ByteUtils.textToBytes(fullName, LEN_FULL_NAME));
        buf.put(POS_PASSWORD, ByteUtils.textToBytes(password, LEN_PASSWORD));
        buf.putInt(POS_HOME_INODE, homeInode);
        return buf.array();
    }

    /** offset = dónde empieza este usuario dentro de los bytes recibidos. */
    public static User fromBytes(byte[] bytes, int offset) {
        ByteBuffer buf = ByteBuffer.wrap(bytes);
        short uid = buf.getShort(offset + POS_UID);
        short gid = buf.getShort(offset + POS_GID);
        byte active = buf.get(offset + POS_ACTIVE);
        String username = ByteUtils.bytesToText(bytes, offset + POS_USERNAME, LEN_USERNAME);
        String fullName = ByteUtils.bytesToText(bytes, offset + POS_FULL_NAME, LEN_FULL_NAME);
        String password = ByteUtils.bytesToText(bytes, offset + POS_PASSWORD, LEN_PASSWORD);
        int homeInode = buf.getInt(offset + POS_HOME_INODE);
        return new User(uid, gid, active, username, fullName, password, homeInode);
    }

    /** Sirve para saltar espacios vacíos sin construir el objeto. */
    public static boolean isActiveAt(byte[] bytes, int offset) {
        return bytes[offset + POS_ACTIVE] == ACTIVE;
    }

    public boolean isActive() {
        return active == ACTIVE;
    }

    public short getUid() { return uid; }
    public short getGid() { return gid; }
    public byte getActive() { return active; }
    public String getUsername() { return username; }
    public String getFullName() { return fullName; }
    public String getPassword() { return password; }
    public int getHomeInode() { return homeInode; }

    public void setGid(short gid) { this.gid = gid; }
    public void setActive(byte active) { this.active = active; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public void setPassword(String password) { this.password = password; }
    public void setHomeInode(int homeInode) { this.homeInode = homeInode; }
}