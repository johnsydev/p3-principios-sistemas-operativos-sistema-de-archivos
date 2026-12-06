package filesystemsimulator.fs.structs;

import java.nio.ByteBuffer;

public class Inode {
    public static final int SIZE = 64;

    // tipos
    public static final byte FREE = 0;
    public static final byte FILE = 1;
    public static final byte DIR = 2;

    // posiciones
    private static final int POS_TYPE = 0;
    private static final int POS_PERMISSIONS = 1;
    private static final int POS_LINKS = 2;
    private static final int POS_UID = 4;
    private static final int POS_GID = 6;
    private static final int POS_SIZE = 8;
    private static final int POS_CREATED = 12;
    private static final int POS_MODIFIED = 20;
    private static final int POS_ACCESSED = 28;
    private static final int POS_START = 36;
    private static final int POS_COUNT = 40;
    private static final int POS_LAST = 44;

    private byte type; // FREE, FILE o DIR
    private byte permissions;
    private short linkCount;
    private short uid;
    private short gid;
    private int size;
    private long createdTime; 
    private long modifiedTime;
    private long accessedTime;
    private int startBlock;
    private int blockCount;
    private int lastBlock;

    // inodo vacio
    public Inode() {
        this.type = FREE;
    }

    public Inode(byte type, byte permissions, short uid, short gid) {
        this.type = type;
        this.permissions = permissions;
        this.linkCount = 1;
        this.uid = uid;
        this.gid = gid;
        long now = System.currentTimeMillis();
        this.createdTime = now;
        this.modifiedTime = now;
        this.accessedTime = now;
    }

    public byte[] toBytes() {
        ByteBuffer buf = ByteBuffer.allocate(SIZE);
        buf.put(POS_TYPE, type);
        buf.put(POS_PERMISSIONS, permissions);
        buf.putShort(POS_LINKS, linkCount);
        buf.putShort(POS_UID, uid);
        buf.putShort(POS_GID, gid);
        buf.putInt(POS_SIZE, size);
        buf.putLong(POS_CREATED, createdTime);
        buf.putLong(POS_MODIFIED, modifiedTime);
        buf.putLong(POS_ACCESSED, accessedTime);
        buf.putInt(POS_START, startBlock);
        buf.putInt(POS_COUNT, blockCount);
        buf.putInt(POS_LAST, lastBlock);
        return buf.array(); // del 48 al 63 queda en ceros (relleno)
    }

    public static Inode fromBytes(byte[] data, int offset) {
        ByteBuffer buf = ByteBuffer.wrap(data);
        Inode inode = new Inode();
        inode.type = buf.get(offset + POS_TYPE);
        inode.permissions = buf.get(offset + POS_PERMISSIONS);
        inode.linkCount = buf.getShort(offset + POS_LINKS);
        inode.uid = buf.getShort(offset + POS_UID);
        inode.gid = buf.getShort(offset + POS_GID);
        inode.size = buf.getInt(offset + POS_SIZE);
        inode.createdTime = buf.getLong(offset + POS_CREATED);
        inode.modifiedTime = buf.getLong(offset + POS_MODIFIED);
        inode.accessedTime = buf.getLong(offset + POS_ACCESSED);
        inode.startBlock = buf.getInt(offset + POS_START);
        inode.blockCount = buf.getInt(offset + POS_COUNT);
        inode.lastBlock = buf.getInt(offset + POS_LAST);
        return inode;
    }

    public boolean isFree() { return type == FREE; }
    public boolean isDir()  { return type == DIR; }
    public boolean isFile() { return type == FILE; }

    // GETTERS:

    public byte getType() {
        return type;
    }

    public byte getPermissions() {
        return permissions;
    }

    public short getLinkCount() {
        return linkCount;
    }

    public short getUid() {
        return uid;
    }

    public short getGid() {
        return gid;
    }

    public int getSize() {
        return size;
    }

    public long getCreatedTime() {
        return createdTime;
    }

    public long getModifiedTime() {
        return modifiedTime;
    }

    public long getAccessedTime() {
        return accessedTime;
    }

    public int getStartBlock() {
        return startBlock;
    }

    public int getBlockCount() {
        return blockCount;
    }

    public int getLastBlock() {
        return lastBlock;
    }

    // SETTERS:

    public void setType(byte type) {
        this.type = type;
    }

    public void setPermissions(byte permissions) {
        this.permissions = permissions;
    }

    public void setLinkCount(short linkCount) {
        this.linkCount = linkCount;
    }

    public void setUid(short uid) {
        this.uid = uid;
    }

    public void setGid(short gid) {
        this.gid = gid;
    }

    public void setSize(int size) {
        this.size = size;
    }

    public void setCreatedTime(long createdTime) {
        this.createdTime = createdTime;
    }

    public void setModifiedTime(long modifiedTime) {
        this.modifiedTime = modifiedTime;
    }

    public void setAccessedTime(long accessedTime) {
        this.accessedTime = accessedTime;
    }

    public void setStartBlock(int startBlock) {
        this.startBlock = startBlock;
    }

    public void setBlockCount(int blockCount) {
        this.blockCount = blockCount;
    }

    public void setLastBlock(int lastBlock) {
        this.lastBlock = lastBlock;
    }
}