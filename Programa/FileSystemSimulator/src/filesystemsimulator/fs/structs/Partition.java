package filesystemsimulator.fs.structs;

import java.nio.ByteBuffer;

public class Partition {
    public static final int SIZE = 16;
    public static final byte ACTIVE = (byte) 0x80;

    private byte status;
    private byte type;
    private int startBlock;
    private int totalBlocks;

    public Partition(byte status, byte type, int startBlock, int totalBlocks) {
        this.status = status;
        this.type = type;
        this.startBlock = startBlock;
        this.totalBlocks = totalBlocks;
    }

    public byte[] toBytes() {
        ByteBuffer buf = ByteBuffer.allocate(SIZE); // 16 bytes en 0
        buf.put(0, status);          // 80 = activa
        buf.put(1, type);            // 53 = S (de Simulator)
        buf.putInt(2, startBlock);   // 2-5 porque es int
        buf.putInt(6, totalBlocks);  // 6-9 la cantidad de bloques que tiene la particion
        return buf.array();          // el resto en 0
    }

    // offset: donde empieza esta particion dentro del arreglo (446, 462, 478 o 494)
    public static Partition fromBytes(byte[] bytes, int offset) {
        ByteBuffer buf = ByteBuffer.wrap(bytes);
        byte status = buf.get(offset);
        byte type = buf.get(offset + 1);
        int startBlock = buf.getInt(offset + 2);
        int totalBlocks = buf.getInt(offset + 6);
        return new Partition(status, type, startBlock, totalBlocks);
    }

    public boolean isActive() {
        return status == ACTIVE;
    }

    public byte getStatus() { return status; }
    public byte getType() { return type; }
    public int getStartBlock() { return startBlock; }
    public int getTotalBlocks() { return totalBlocks; }
}