package filesystemsimulator.fs;

import filesystemsimulator.disk.Disk;
import filesystemsimulator.fs.structs.Superblock;
import java.util.Arrays;
import java.util.BitSet;

public class Bitmap {
    private Disk disk;
    private Superblock superblock;
    private BitSet bitmapSet; // bit n en 1 = el bloque n esta ocupado

    public Bitmap(Disk disk, Superblock superblock) throws Exception {
        this.disk = disk;
        this.superblock = superblock;
        reload();
    }

    // lee el bitmap del disco (al crearlo y otra vez si otra terminal lo cambio)
    public void reload() throws Exception {
        int blockSize = superblock.getBlockSize();
        int start = superblock.getBitMapStartBlock();
        int bitmapBlocks = superblock.getUsersStartBlock() - start; // el bitmap termina donde empiezan los usuarios

        // leer los bytes del bitmap del disco
        byte[] bytes = new byte[bitmapBlocks * blockSize];
        for (int i = 0; i < bitmapBlocks; i++) {
            byte[] block = disk.readBlock(start + i);
            System.arraycopy(block, 0, bytes, i * blockSize, blockSize);
        }

        bitmapSet = BitSet.valueOf(bytes); // los convierte a bits
    }

    // guarda el bitmap en sus bloques del disco, y el superbloque
    public void save() throws Exception {
        int blockSize = superblock.getBlockSize();
        int start = superblock.getBitMapStartBlock();
        int bitmapBlocks = superblock.getUsersStartBlock() - start;

        // para que mida exacto los bloques del bitmap
        byte[] bytes = Arrays.copyOf(bitmapSet.toByteArray(), bitmapBlocks * blockSize);

        for (int i = 0; i < bitmapBlocks; i++) {
            byte[] block = Arrays.copyOfRange(bytes, i * blockSize, (i + 1) * blockSize);
            disk.writeBlock(start + i, block);
        }
        disk.writeBlock(1, superblock.toBytes()); // actualiza superbloque con cantidad de bloques libres
    }

    public boolean isUsed(int n) {
        return bitmapSet.get(n);
    }

    public void set(int n) {
        if (bitmapSet.get(n)) return;    // ya estaba ocupado
        bitmapSet.set(n);
        superblock.useBlocks(1);
    }

    public void clear(int n) {
        if (!bitmapSet.get(n)) return;   // ya estaba libre
        bitmapSet.clear(n);
        superblock.clearBlocks(1);
    }

    // primer bloque libre, o -1 si el disco esta lleno (enlazada e indexada)
    public int findFree() {
        int n = bitmapSet.nextClearBit(superblock.getDataStartBlock()); // primer bit en 0 desde los datos
        if (n >= superblock.getTotalBlocks()) { //ultimo+1 sale como libre falsamente
            return -1;
        }
        return n;
    }

    // primer lugar con "count" bloques libres seguidos, o -1 si no hay (contigua)
    public int findFreeBlocks(int count) {
        int total = superblock.getTotalBlocks();      // esto de abajo es para que inicie desde el primer bloque de datos
        int start = bitmapSet.nextClearBit(superblock.getDataStartBlock());

        while (start + count <= total) {
            int nextUsed = bitmapSet.nextSetBit(start); // el primer ocupado despues de start actual
            if (nextUsed == -1 || nextUsed >= start + count) {
                return start; // hay "count" libres seguidos
            }
            start = bitmapSet.nextClearBit(nextUsed); // saltar despues del ocupado y probar de nuevo
        }
        return -1;
    }
}