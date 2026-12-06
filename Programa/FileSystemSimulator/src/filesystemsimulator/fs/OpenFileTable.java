package filesystemsimulator.fs;

import filesystemsimulator.disk.Disk;
import filesystemsimulator.fs.structs.OpenFileEntry;
import filesystemsimulator.fs.structs.Superblock;

import java.util.ArrayList;
import java.util.List;

public class OpenFileTable {

    private final Disk disk;
    private final Superblock superblock;

    public OpenFileTable(Disk disk, Superblock superblock) {
        this.disk = disk;
        this.superblock = superblock;
    }

    // Bloque donde está el slot i
    public int blockOf(int i) {
        return superblock.getOpenFilesStartBlock()
                + (int) (((long) i * OpenFileEntry.SIZE) / superblock.getBlockSize());
    }

    // Posición dentro de ese bloque
    public int offsetOf(int i) {
        return (int) (((long) i * OpenFileEntry.SIZE) % superblock.getBlockSize());
    }

    private void checkSlot(int slot) {
        if (slot < 0 || slot >= superblock.getMaxOpenFiles()) {
            throw new FsException("Slot de archivos abiertos fuera de rango: " + slot);
        }
    }

    // Lee el slot i. Devuelve null si está vacío 
    public OpenFileEntry readSlot(int i) throws Exception {
        byte[] block = disk.readBlock(blockOf(i));
        int offset = offsetOf(i);
        if (!OpenFileEntry.isActiveAt(block, offset)) {
            return null;
        }
        OpenFileEntry entry = OpenFileEntry.fromBytes(block, offset);
        entry.setSlot(i);
        return entry;
    }

    // no borra a las otras entradas del mismo bloque.
    private void writeSlot(int i, OpenFileEntry entry) throws Exception {
        int blockNumber = blockOf(i);
        byte[] block = disk.readBlock(blockNumber);
        System.arraycopy(entry.toBytes(), 0, block, offsetOf(i), OpenFileEntry.SIZE);
        disk.writeBlock(blockNumber, block);
    }

    // Registra el archivo como abierto en el primer slot libre. Devuelve el número de slot.
    public int open(int inode, short uid, long pid, byte mode) throws Exception {
        if (mode != OpenFileEntry.MODE_READ && mode != OpenFileEntry.MODE_WRITE) {
            throw new FsException("Modo de apertura invalido: " + mode);
        }
        for (int i = 0; i < superblock.getMaxOpenFiles(); i++) {
            if (readSlot(i) == null) {
                writeSlot(i, new OpenFileEntry(mode, inode, uid, pid));
                return i;
            }
        }
        throw new FsException("Demasiados archivos abiertos");
    }

    // Libera el slot (queda en ceros).
    public void close(int slot) throws Exception {
        checkSlot(slot);
        if (readSlot(slot) == null) {
            return; 
        }
        writeSlot(slot, new OpenFileEntry());
    }

    // Cierra todas las entradas abiertas por ese proceso. Devuelve cuántas cerró.
    public int closeAllOf(long pid) throws Exception {
        int closed = 0;
        for (int i = 0; i < superblock.getMaxOpenFiles(); i++) {
            OpenFileEntry entry = readSlot(i);
            if (entry != null && entry.getPid() == pid) {
                writeSlot(i, new OpenFileEntry());
                closed++;
            }
        }
        return closed;
    }

    // Cierra las entradas cuyo proceso ya no existe (una terminal que murió sin cerrar).
    // Devuelve cuántas cerró.
    public int cleanDead() throws Exception {
        int closed = 0;
        for (int i = 0; i < superblock.getMaxOpenFiles(); i++) {
            OpenFileEntry entry = readSlot(i);
            if (entry != null && !ProcessHandle.of(entry.getPid()).isPresent()) {
                writeSlot(i, new OpenFileEntry());
                closed++;
            }
        }
        return closed;
    }

    // Todas las entradas activas, en orden de slot.
    public List<OpenFileEntry> list() throws Exception {
        List<OpenFileEntry> entries = new ArrayList<>();
        for (int i = 0; i < superblock.getMaxOpenFiles(); i++) {
            OpenFileEntry entry = readSlot(i);
            if (entry != null) {
                entries.add(entry);
            }
        }
        return entries;
    }

    // Cantidad de archivos abiertos.
    public int count() throws Exception {
        return list().size();
    }

    
    public boolean isOpen(int inode) throws Exception {
        for (OpenFileEntry entry : list()) {
            if (entry.getInode() == inode) {
                return true;
            }
        }
        return false;
    }
}
