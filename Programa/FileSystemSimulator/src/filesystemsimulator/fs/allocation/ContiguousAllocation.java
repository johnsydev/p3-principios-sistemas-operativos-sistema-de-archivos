package filesystemsimulator.fs.allocation;

import java.util.List;
import java.util.ArrayList;
import java.util.Arrays;

import filesystemsimulator.disk.Disk;
import filesystemsimulator.fs.Bitmap;
import filesystemsimulator.fs.FsException;
import filesystemsimulator.fs.structs.Inode;

public class ContiguousAllocation implements AllocationStrategy {
    private Disk disk;
    private Bitmap bitmap;

    public ContiguousAllocation(Disk disk, Bitmap bitmap) {
        this.disk = disk;
        this.bitmap = bitmap;
    }

    @Override
    public byte[] readData(Inode inode) throws Exception {
        if (!validateStartBlock(inode)) {
            return new byte[0]; // No hay datos
        }

        List<Integer> blockList = getListBlocks(inode);

        byte[] data = new byte[inode.getSize()];
        int offset = 0;
        for (int blockNum : blockList) {
            byte[] blockData = disk.readBlock(blockNum);
            int lengthToCopy = Math.min(blockData.length, data.length - offset);
            System.arraycopy(blockData, 0, data, offset, lengthToCopy);
            offset += lengthToCopy;
        }

        // Implementación de lectura de datos para asignación continua
        return data;
    }

    @Override
    public void writeData(Inode inode, byte[] data) throws Exception {
        int blockSize = disk.getBlockSize();

        int neededBlocks = (int) Math.ceil((double) data.length / blockSize);

        List<Integer> oldBlocks = getListBlocks(inode);
        // limpiamos los bloques antiguos
        for (int blockNum : oldBlocks) {
            bitmap.clear(blockNum);
        }

        // archivo vacio
        if (neededBlocks == 0) {
            inode.setStartBlock(0);
            inode.setSize(0);
            inode.setBlockCount(0);
            inode.setModifiedTime(System.currentTimeMillis());
            bitmap.save();
            return;
        }

        // asignamos nuevos bloques contiguos
        int free = bitmap.findFreeBlocks(neededBlocks);
        if (free == -1) {
            // no hay hueco, entonces devolver los bloques viejos como estaban y avisar
            for (int blockNum : oldBlocks) {
                bitmap.set(blockNum);
            }
            throw new FsException("No hay espacio contiguo suficiente para " + neededBlocks + " bloques");
        }

        for (int i = free; i < free + neededBlocks; i++) {
            bitmap.set(i);
            int from = (i - free) * blockSize;
            int to = Math.min(from + blockSize, data.length);
            byte[] piece = Arrays.copyOfRange(data, from, to); // rellena con ceros si es necesario
            disk.writeBlock(i, piece);
        }

        inode.setStartBlock(free);
        inode.setSize(data.length);
        inode.setBlockCount(neededBlocks);
        inode.setModifiedTime(System.currentTimeMillis());
        bitmap.save();
    }

    @Override
    public void freeAllData(Inode inode) throws Exception {
        for (int blockNum : getListBlocks(inode)) {
            bitmap.clear(blockNum);
        }

        // vaciar inodo
        inode.setSize(0);
        inode.setBlockCount(0);
        inode.setStartBlock(0);

        bitmap.save();
    }

    @Override
    public List<Integer> getListBlocks(Inode inode) throws Exception {
        List<Integer> blockList = new ArrayList<>();
        if (!validateStartBlock(inode)) {
            return blockList; // archivo vacio
        }

        int startBlock = inode.getStartBlock();

        for (int i = startBlock; i < startBlock + inode.getBlockCount(); i++) {
            blockList.add(i);
        }
        return blockList;
    }

    // valida que el bloque de inicio del inodo sea válido y esté en uso
    public boolean validateStartBlock(Inode inode) {
        int startBlock = inode.getStartBlock();
        return startBlock > 0 && bitmap.isUsed(startBlock);
    }
}
