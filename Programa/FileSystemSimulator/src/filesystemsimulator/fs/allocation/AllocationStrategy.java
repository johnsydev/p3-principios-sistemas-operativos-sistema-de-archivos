package filesystemsimulator.fs.allocation;

import filesystemsimulator.disk.Disk;
import filesystemsimulator.fs.Bitmap;
import filesystemsimulator.fs.FsException;
import filesystemsimulator.fs.structs.Inode;
import java.util.List;

public interface AllocationStrategy {
    // Leer datos de un inodo
    byte[] readData(Inode inode) throws Exception;

    // Escribir datos en un inodo
    void writeData(Inode inode, byte[] data) throws Exception;

    // Liberar bloques de un inodo
    void freeAllData(Inode inode) throws Exception;

    // Obtener la lista de bloques de un inodo
    List<Integer> getListBlocks(Inode inode) throws Exception;

    // Crear una estrategia de asignación según el tipo
    static AllocationStrategy create(byte strategy, Disk disk, Bitmap bitmap) throws FsException {
        switch (strategy) {
            //case 0: return new ContiguousAllocation(disk, bitmap);
            //case 1: return new LinkedAllocation(disk, bitmap);
            case 2: return new IndexedAllocation(disk, bitmap);
            default: throw new FsException("Estrategia desconocida: " + strategy);
        }
    }
}
