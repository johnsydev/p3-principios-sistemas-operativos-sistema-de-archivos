package filesystemsimulator.fs.allocation;

import java.nio.ByteBuffer;
import java.util.List;

import filesystemsimulator.disk.Disk;
import filesystemsimulator.fs.Bitmap;
import filesystemsimulator.fs.FsException;
import filesystemsimulator.fs.structs.Inode;

public class LinkedAllocation implements AllocationStrategy {
    private Disk disk;
    private Bitmap bitmap;

    public LinkedAllocation(Disk disk, Bitmap bitmap) {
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
            int lengthToCopy = Math.min(blockData.length - 4, data.length - offset);
            System.arraycopy(blockData, 0, data, offset, lengthToCopy);
            offset += lengthToCopy;
        }

        // Implementación de lectura de datos para asignación enlazada
        return data;
    }

    @Override
    public void writeData(Inode inode, byte[] data) throws Exception {
        int blockSize = disk.getBlockSize();

        int neededBlocks = (int) Math.ceil((double) data.length / (blockSize - 4));

        if (neededBlocks == 0) {
            // archivo vacio
            freeAllData(inode);
            inode.setSize(0);
            inode.setBlockCount(0);
            inode.setStartBlock(0);
            inode.setLastBlock(0);
            inode.setModifiedTime(System.currentTimeMillis());
            bitmap.save();
            return;
        }

        // bloques que ya están
        List<Integer> blocks = getListBlocks(inode);

        // por si faltan más bloques
        int oldSize = blocks.size(); // cuantos tenia antes de pedir mas
        while (blocks.size() < neededBlocks) {
            int free = bitmap.findFree();
            if (free == -1) {
                // liberar los que se tomaron en esta escritura
                for (int k = oldSize; k < blocks.size(); k++) {
                    bitmap.clear(blocks.get(k));
                }
                throw new FsException("No hay espacio en el disco");
            }
            bitmap.set(free);
            blocks.add(free);
        }

        // por si sobran bloques
        while (blocks.size() > neededBlocks) {
            int last = blocks.remove(blocks.size() - 1);
            bitmap.clear(last);
        }

        // escribir los datos, un pedazo por bloque
        for (int i = 0; i < blocks.size(); i++) {
            int from = i * (blockSize - 4);
            byte[] piece = java.util.Arrays.copyOfRange(data, from, from + blockSize); // bloque completo, rellena con ceros
            int next = 0; // el ultimo apunta a 0
            if (i < blocks.size() - 1) {
                next = blocks.get(i + 1);
            }
            ByteBuffer.wrap(piece).putInt(blockSize - 4, next); // el puntero va en los ultimos 4 bytes
            disk.writeBlock(blocks.get(i), piece);
        }

        inode.setStartBlock(blocks.get(0));
        inode.setLastBlock(blocks.get(blocks.size() - 1));
        inode.setSize(data.length);
        inode.setBlockCount(blocks.size());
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
        inode.setLastBlock(0);

        bitmap.save();
    }

    @Override
    public List<Integer> getListBlocks(Inode inode) throws Exception {
        List<Integer> blockList = new java.util.ArrayList<>();
        if (!validateStartBlock(inode)) {
            return blockList; // archivo vacio
        }

        blockList.add(inode.getStartBlock()); // el primer bloque también es parte de la lista
        int nextBlock = inode.getStartBlock();
        
        while (nextBlock > 0 && blockList.size() < inode.getBlockCount()) {
            if (nextBlock == inode.getLastBlock()) {
                break;
            }
            byte[] startBlock = disk.readBlock(nextBlock);
            ByteBuffer buf = ByteBuffer.wrap(startBlock);
            int nextBlockIndex = disk.getBlockSize() - 4;
            int number = buf.getInt(nextBlockIndex); // lee 4 bytes
            if (number <= 0) {
                break; // no hay mas bloques
            }
            blockList.add(number);
            nextBlock = number;
        }
        return blockList;
    }

    // valida que el bloque de inicio del inodo sea válido y esté en uso
    public boolean validateStartBlock(Inode inode) {
        int startBlock = inode.getStartBlock();
        return startBlock > 0 && bitmap.isUsed(startBlock);
    }
}