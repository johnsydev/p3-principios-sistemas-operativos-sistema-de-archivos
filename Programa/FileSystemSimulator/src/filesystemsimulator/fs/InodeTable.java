package filesystemsimulator.fs;

import filesystemsimulator.disk.Disk;
import filesystemsimulator.fs.structs.Inode;
import filesystemsimulator.fs.structs.Superblock;

public class InodeTable {
    private Disk disk;
    private Superblock superblock;

    public InodeTable(Disk disk, Superblock superblock) {
        this.disk = disk;
        this.superblock = superblock;
    }

    public Inode readInode(int n) throws Exception {
        validateInodeIndex(n);
        byte[] block = disk.readBlock(blockOf(n));
        return Inode.fromBytes(block, byteOfBlock(n));
    }

    public void writeInode(int n, Inode inode) throws Exception {
        validateInodeIndex(n);
        byte[] block = disk.readBlock(blockOf(n));
        System.arraycopy(inode.toBytes(), 0, block, byteOfBlock(n), Inode.SIZE);
        disk.writeBlock(blockOf(n), block);
    }

    // guarda el inodo en el primer espacio libre y devuelve su numero
    public int allocate(Inode inode) throws Exception {
        for (int n = 1; n < superblock.getTotalInodes(); n++) { // el 0 no se usa
            if (readInode(n).isFree()) {
                writeInode(n, inode);
                superblock.useInodes(1);
                disk.writeBlock(1, superblock.toBytes());
                return n;
            }
        }
        throw new FsException("No hay inodos libres");
    }

    public void freeInode(int n) throws Exception {
        if (readInode(n).isFree()) return; // ya estaba libre
        writeInode(n, new Inode());
        superblock.clearInodes(1);
        disk.writeBlock(1, superblock.toBytes());
    }

    private void validateInodeIndex(int n) {
        if (n < 0 || n >= superblock.getTotalInodes()) {
            throw new FsException("Numero de inodo fuera de rango: " + n);
        }
    }

    // en que bloque esta el inodo n
    private int blockOf(int n) {
        return superblock.getInodesStartBlock() + (n * Inode.SIZE) / superblock.getBlockSize();
    }

    // en que byte de ese bloque empieza
    private int byteOfBlock(int n) {
        return (n * Inode.SIZE) % superblock.getBlockSize();
    } 
}