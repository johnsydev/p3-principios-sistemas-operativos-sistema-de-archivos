package filesystemsimulator.fs.allocation;

import filesystemsimulator.disk.Disk;
import filesystemsimulator.fs.Bitmap;
import filesystemsimulator.fs.FsException;
import filesystemsimulator.fs.structs.Inode;
import java.nio.ByteBuffer;
import java.util.List;

public class IndexedAllocation implements AllocationStrategy {
    private Disk disk;
    private Bitmap bitmap;

    public IndexedAllocation(Disk disk, Bitmap bitmap) {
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

        // Implementación de lectura de datos para asignación indexada
        return data;
    }

    @Override
    public void writeData(Inode inode, byte[] data) throws Exception {
        int blockSize = disk.getBlockSize();

        int neededBlocks = (int) Math.ceil((double) data.length / blockSize);
        if (neededBlocks > blockSize / 4) {
            throw new FsException("File too large"); // por si no caben en un solo bloque índice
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

        // si no hay bloque índice, hay que crear uno
        if (neededBlocks > 0 && !validateStartBlock(inode)) {
            int index = bitmap.findFree();
            if (index == -1) {
                // liberar los bloques de datos que se tomaron arriba en esta escritura, pues no se podrán guardar
                for (int k = oldSize; k < blocks.size(); k++) {
                    bitmap.clear(blocks.get(k));
                }
                throw new FsException("No hay espacio en el disco");
            }
            bitmap.set(index);
            inode.setStartBlock(index);
        } else if (neededBlocks == 0 && validateStartBlock(inode)) { // liberarlo si quedó vacío
            bitmap.clear(inode.getStartBlock());
            inode.setStartBlock(0);
        }

        // escribir los datos, un pedazo por bloque
        for (int i = 0; i < blocks.size(); i++) {
            int from = i * blockSize;
            int to = Math.min(from + blockSize, data.length);
            byte[] piece = java.util.Arrays.copyOfRange(data, from, to); // rellena con ceros si es necesario
            disk.writeBlock(blocks.get(i), piece);
        }

        // escribir la lista en el bloque indice
        if (neededBlocks > 0) {
            ByteBuffer buf = ByteBuffer.allocate(blockSize);
            for (int i = 0; i < blocks.size(); i++) {
                buf.putInt(i * 4, blocks.get(i));
            }
            disk.writeBlock(inode.getStartBlock(), buf.array());
        }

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
        if (validateStartBlock(inode)) {
            bitmap.clear(inode.getStartBlock()); // limpiar bloque indice
        }

        // vaciar inodo
        inode.setSize(0);
        inode.setBlockCount(0);
        inode.setStartBlock(0);

        bitmap.save();
    }

    @Override
    public List<Integer> getListBlocks(Inode inode) throws Exception {
        List<Integer> blockList = new java.util.ArrayList<>();
        if (!validateStartBlock(inode)) {
            return blockList; // archivo vacio: no tiene indice todavia
        }

        byte[] indexBlock = disk.readBlock(inode.getStartBlock());
        ByteBuffer buf = ByteBuffer.wrap(indexBlock);

        for (int i = 0; i < inode.getBlockCount(); i++) {
            int number = buf.getInt(i * 4); // lee 4 bytes
            if (number <= 0) {
                break; // no hay mas bloques
            }
            blockList.add(number);
        }
        return blockList;
    }

    // valida que el bloque de inicio del inodo sea válido y esté en uso
    public boolean validateStartBlock(Inode inode) {
        int startBlock = inode.getStartBlock();
        return startBlock > 0 && bitmap.isUsed(startBlock);
    }
}
