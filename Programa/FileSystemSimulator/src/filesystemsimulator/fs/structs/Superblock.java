package filesystemsimulator.fs.structs;

import filesystemsimulator.utils.ByteUtils;
import java.nio.ByteBuffer;

public class Superblock {
    public static final int SIZE = 83;                 // bytes que ocupa el superbloque
    private static final String MAGIC = "FSSM";       // marca del fs para ver que sea correcto (FSSM)
    private static final int ROOT_INODE = 1;           // inodo raíz (siempre es el 1)

    private String fsName;                             // nombre del disco
    private int blockSize;                             // tamaño del bloque (en bytes)
    private int totalBlocks;                           // número total de bloques
    private int freeBlocks;                            // número de bloques libres
    private byte strategy;                             // estrategia de asignación
    private int totalInodes;                           // número total de inodos
    private int freeInodes;                            // número de inodos libres

    // Inicio de cada sección del disco (en bloques)    
    private int bitMapStartBlock;                      
    private int usersStartBlock;                        
    private int groupsStartBlock;                       
    private int openFilesStartBlock;                   
    private int inodesStartBlock;                      
    private int dataStartBlock;                        

    private long createdAt;                            // fecha de creación del fs

    // Límites del sistema de archivos
    private short maxUsers;                     
    private short maxGroups;                    
    private short maxOpenFiles;          
    
    // datos que eligio el usuario en format
    public Superblock(String fsName, int blockSize, int totalBlocks, byte strategy,
                      short maxUsers, short maxGroups, short maxOpenFiles) {
        this.fsName = fsName;
        this.blockSize = blockSize;
        this.totalBlocks = totalBlocks;
        this.strategy = strategy;
        this.maxUsers = maxUsers;
        this.maxGroups = maxGroups;
        this.maxOpenFiles = maxOpenFiles;
        this.createdAt = System.currentTimeMillis();
    }

    // datos que calcula el Formatter
    public void setSectionStartBlocks(int totalInodes, int bitMapStartBlock, int usersStartBlock,
                                      int groupsStartBlock, int openFilesStartBlock,
                                      int inodesStartBlock, int dataStartBlock) {
        this.totalInodes = totalInodes;
        this.bitMapStartBlock = bitMapStartBlock;
        this.usersStartBlock = usersStartBlock;
        this.groupsStartBlock = groupsStartBlock;
        this.openFilesStartBlock = openFilesStartBlock;
        this.inodesStartBlock = inodesStartBlock;
        this.dataStartBlock = dataStartBlock;

        // lo maneja el bitmap
        this.freeBlocks = totalBlocks;
        // el inodo 0 no se usa
        this.freeInodes = totalInodes - 1;
    }

    public byte[] toBytes() {
        ByteBuffer buf = ByteBuffer.allocate(SIZE);

        buf.put(0, ByteUtils.textToBytes(MAGIC, 4));     // 0 a 3
        buf.put(4, ByteUtils.textToBytes(fsName, 16));   // 4 a 19
        buf.putInt(20, blockSize);
        buf.putInt(24, totalBlocks);
        buf.putInt(28, freeBlocks);
        buf.put(32, strategy);                                  // 1 solo byte

        // Todos estos son de 4 bytes (int)
        buf.putInt(33, totalInodes);
        buf.putInt(37, freeInodes);
        buf.putInt(41, bitMapStartBlock);
        buf.putInt(45, usersStartBlock);
        buf.putInt(49, groupsStartBlock);
        buf.putInt(53, openFilesStartBlock);
        buf.putInt(57, inodesStartBlock);
        buf.putInt(61, dataStartBlock);
        buf.putInt(65, ROOT_INODE);

        buf.putLong(69, createdAt);                             // 8 bytes: 69 a 76

        // Todos estos son de 2 bytes (short)
        buf.putShort(77, maxUsers);
        buf.putShort(79, maxGroups);
        buf.putShort(81, maxOpenFiles);

        return buf.array(); // writeBlock rellena con ceros hasta el tamaño del bloque
    }

    public static Superblock fromBytes(byte[] bytes) {
        ByteBuffer buf = ByteBuffer.wrap(bytes);

        Superblock sb = new Superblock(
            ByteUtils.bytesToText(bytes, 4, 16),
            buf.getInt(20),
            buf.getInt(24),
            buf.get(32),
            buf.getShort(77),
            buf.getShort(79),
            buf.getShort(81));

        sb.setSectionStartBlocks(buf.getInt(33), buf.getInt(41), buf.getInt(45), buf.getInt(49),
                                 buf.getInt(53), buf.getInt(57), buf.getInt(61));

        sb.freeBlocks = buf.getInt(28);
        sb.freeInodes = buf.getInt(37);
        sb.createdAt = buf.getLong(69);

        return sb;
    }

    // revisar que el bloque 1 tenga la marca del fs
    public static boolean isValid(byte[] bytes) {
        return ByteUtils.bytesToText(bytes, 0, 4).equals(MAGIC);
    }

    public void useBlocks(int count) {
        if (count > freeBlocks) {
            throw new IllegalStateException("No hay suficientes bloques libres");
        }
        freeBlocks -= count;
    }

    public void clearBlocks(int count) {
        freeBlocks += count;
    }

    public void useInodes(int count) {
        freeInodes -= count;
    }

    public void clearInodes(int count) {
        freeInodes += count;
    }

    public void copyFrom(Superblock other) {
        this.freeBlocks = other.freeBlocks;
        this.freeInodes = other.freeInodes;
    }

    public String getFsName() {
        return fsName;
    }

    public int getBlockSize() {
        return blockSize;
    }

    public int getTotalBlocks() {
        return totalBlocks;
    }

    public int getFreeBlocks() {
        return freeBlocks;
    }

    public byte getStrategy() {
        return strategy;
    }

    public int getTotalInodes() {
        return totalInodes;
    }

    public int getFreeInodes() {
        return freeInodes;
    }

    public int getBitMapStartBlock() {
        return bitMapStartBlock;
    }

    public int getUsersStartBlock() {
        return usersStartBlock;
    }

    public int getGroupsStartBlock() {
        return groupsStartBlock;
    }

    public int getOpenFilesStartBlock() {
        return openFilesStartBlock;
    }

    public int getInodesStartBlock() {
        return inodesStartBlock;
    }

    public int getDataStartBlock() {
        return dataStartBlock;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public short getMaxUsers() {
        return maxUsers;
    }

    public short getMaxGroups() {
        return maxGroups;
    }

    public short getMaxOpenFiles() {
        return maxOpenFiles;
    }

    public static String getMagic() {
        return MAGIC;
    }

    public static int getRootInode() {
        return ROOT_INODE;
    }

    public int getInodesPerBlock() {
        return blockSize / Inode.SIZE;
    }
}
