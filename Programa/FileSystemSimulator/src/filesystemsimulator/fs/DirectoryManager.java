package filesystemsimulator.fs;

import filesystemsimulator.fs.allocation.AllocationStrategy;
import filesystemsimulator.fs.structs.DirEntry;
import filesystemsimulator.fs.structs.Inode;
import filesystemsimulator.fs.structs.Superblock;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class DirectoryManager {

    private final InodeTable inodeTable;
    private final AllocationStrategy allocation;

    public DirectoryManager(InodeTable inodeTable, AllocationStrategy allocation) {
        this.inodeTable = inodeTable;
        this.allocation = allocation;
    }

    public List<DirEntry> list(int dir) throws Exception {
        Inode inode = inodeTable.readInode(dir);                 // leer el inodo del directorio
        if (!inode.isDir()) {
            throw new FsException("El inodo " + dir + " no es un directorio");
        }

        byte[] data = allocation.readData(inode);                  // leer el contenido del directorio

        List<DirEntry> entries = new ArrayList<>();
        int limit = Math.min(inode.getSize(), data.length);
        for (int offset = 0; offset + DirEntry.SIZE <= limit; offset += DirEntry.SIZE) {
            DirEntry entry = DirEntry.fromBytes(data, offset); // cortar el bloque de bytes y convertirlo en un DirEntry
            if (!entry.isEmpty()) {                            // descartar entradas vacías
                entries.add(entry);
            }
        }
        return entries;
    }

    public DirEntry find(int dir, String nombre) throws Exception {
        List<DirEntry> entries = list(dir);
        for (DirEntry entry : entries) {
            if (entry.getName().equals(nombre)) {
                return entry;
            }
        }
        return null;
    }

    // Agrega una entrada: usa el primer hueco (inodo 0) o la agrega al final.
    public void add(int dir, DirEntry newEntry) throws Exception {
        Inode inode = inodeTable.readInode(dir);
        if (!inode.isDir()) {
            throw new FsException("El inodo " + dir + " no es un directorio");
        }
        if (newEntry.isEmpty()) {
            throw new FsException("La entrada debe tener un inodo distinto de 0");
        }
        if (newEntry.getName().length() > DirEntry.LEN_NAME) {
            throw new FsException("El nombre no puede tener mas de " + DirEntry.LEN_NAME + " caracteres");
        }

        byte[] data = allocation.readData(inode);
        int size = Math.min(inode.getSize(), data.length);

        // un solo recorrido: buscar el primer hueco y revisar que el nombre no exista
        int freeOffset = -1;
        for (int offset = 0; offset + DirEntry.SIZE <= size; offset += DirEntry.SIZE) {
            DirEntry entry = DirEntry.fromBytes(data, offset);
            if (entry.isEmpty()) {
                if (freeOffset < 0) {
                    freeOffset = offset;
                }
            } else if (entry.getName().equals(newEntry.getName())) {
                throw new FsException("La entrada " + newEntry.getName() + " ya existe en el directorio");
            }
        }

        // si no hay hueco el directorio crece 32 bytes y la entrada va al final
        if (freeOffset < 0) {
            freeOffset = size;
            data = Arrays.copyOf(data, size + DirEntry.SIZE);
            inode.setSize(size + DirEntry.SIZE);
        }
        // copiar la nueva entrada al bloque de bytes y escribirlo en el disco
        System.arraycopy(newEntry.toBytes(), 0, data, freeOffset, DirEntry.SIZE);
        allocation.writeData(inode, data);

        inode.setModifiedTime(System.currentTimeMillis());
        inodeTable.writeInode(dir, inode);   // guardar el inodo con el nuevo size y la nueva fecha
    }

    // Pone en ceros la entrada con ese nombre y guarda el directorio.
    public void remove(int dir, String nombre) throws Exception {
        if (nombre.equals(".") || nombre.equals("..")) {
            throw new FsException("No se puede eliminar la entrada " + nombre);
        }

        Inode inode = inodeTable.readInode(dir);
        if (!inode.isDir()) {
            throw new FsException("El inodo " + dir + " no es un directorio");
        }

        byte[] data = allocation.readData(inode);
        int size = Math.min(inode.getSize(), data.length);

        for (int offset = 0; offset + DirEntry.SIZE <= size; offset += DirEntry.SIZE) {
            DirEntry entry = DirEntry.fromBytes(data, offset);
            if (!entry.isEmpty() && entry.getName().equals(nombre)) {
                // dejar los 32 bytes en ceros de inodo, tipo y nombre
                System.arraycopy(new DirEntry().toBytes(), 0, data, offset, DirEntry.SIZE);
                allocation.writeData(inode, data);
                inode.setModifiedTime(System.currentTimeMillis());
                inodeTable.writeInode(dir, inode);
                return;
            }
        }
        throw new FsException("La entrada " + nombre + " no existe en el directorio");
    }

    public int createDir(int padre, String nombre, short uid, short gid, byte permisos) throws Exception {
        Inode inodoPadre = inodeTable.readInode(padre);
        if (!inodoPadre.isDir()) {
            throw new FsException("El inodo " + padre + " no es un directorio");
        }

        if (nombre.isEmpty() || nombre.equals(".") || nombre.equals("..") || nombre.contains("/")) {
            throw new FsException("Nombre invalido: " + nombre);
        }
        if (nombre.length() > DirEntry.LEN_NAME) {
            throw new FsException("El nombre no puede tener mas de " + DirEntry.LEN_NAME + " caracteres");
        }

        for (DirEntry entry : list(padre)) {
            if (entry.getName().equals(nombre)) {
                throw new FsException("La entrada " + nombre + " ya existe en el directorio");
            }
        }

        Inode nuevoInodo = new Inode(Inode.DIR, permisos, uid, gid);
        int nuevoInodoId = inodeTable.allocate(nuevoInodo);

        try {
            // contenido inicial: "." (él mismo) y ".." (el padre)
            byte[] data = new byte[DirEntry.SIZE * 2];
            System.arraycopy(new DirEntry(nuevoInodoId, Inode.DIR, ".").toBytes(), 0, data, 0, DirEntry.SIZE);
            System.arraycopy(new DirEntry(padre, Inode.DIR, "..").toBytes(), 0, data, DirEntry.SIZE, DirEntry.SIZE);
            nuevoInodo.setSize(data.length);

            // escribir los datos y volver a guardar el inodo con startBlock, blockCount, etc.
            allocation.writeData(nuevoInodo, data);
            inodeTable.writeInode(nuevoInodoId, nuevoInodo);

            // enlazar en el padre
            add(padre, new DirEntry(nuevoInodoId, Inode.DIR, nombre));
        } catch (Exception e) {
            freeNewInode(nuevoInodo, nuevoInodoId);   // no dejar inodo ni bloques reservados si algo falló
            throw e;
        }
        return nuevoInodoId;
    }

    public int createRoot(short uid, short gid, byte permisos) throws Exception {
        Inode rootInode = new Inode(Inode.DIR, permisos, uid, gid);
        int rootInodeId = inodeTable.allocate(rootInode);

        try {
            if (rootInodeId != Superblock.getRootInode()) {
                throw new FsException("La raiz debe ser el inodo " + Superblock.getRootInode()
                        + " y se asigno el " + rootInodeId);
            }

            // contenido inicial: "." (él mismo) y ".." (él mismo)
            byte[] data = new byte[DirEntry.SIZE * 2];
            System.arraycopy(new DirEntry(rootInodeId, Inode.DIR, ".").toBytes(), 0, data, 0, DirEntry.SIZE);
            System.arraycopy(new DirEntry(rootInodeId, Inode.DIR, "..").toBytes(), 0, data, DirEntry.SIZE, DirEntry.SIZE);
            rootInode.setSize(data.length);

            // escribir los datos y volver a guardar el inodo con startBlock, blockCount, etc.
            allocation.writeData(rootInode, data);
            inodeTable.writeInode(rootInodeId, rootInode);
        } catch (Exception e) {
            freeNewInode(rootInode, rootInodeId);
            throw e;
        }
        return rootInodeId;
    }

    // Libera un inodo recién reservado y los bloques que alcanzó a tener (si ya los tenía)
    private void freeNewInode(Inode inode, int inodeId) {
        try {
            if (inode.getBlockCount() > 0) {
                allocation.freeAllData(inode);
            }
            inodeTable.freeInode(inodeId);
        } catch (Exception ignored) {
            // si la limpieza también falla, se deja pasar para no tapar el error original
        }
    }

    // Cambia a donde apunta la entrada ".." de una carpeta (lo usa move cuando la carpeta cambia de padre)
    public void updateParent(int dir, int newParent) throws Exception {
        Inode inode = inodeTable.readInode(dir);
        byte[] data = allocation.readData(inode);
        int size = Math.min(inode.getSize(), data.length);

        for (int offset = 0; offset + DirEntry.SIZE <= size; offset += DirEntry.SIZE) {
            DirEntry entry = DirEntry.fromBytes(data, offset);
            if (!entry.isEmpty() && entry.getName().equals("..")) {
                // se cambia solo esa entrada y se guarda la carpeta otra vez
                DirEntry newEntry = new DirEntry(newParent, Inode.DIR, "..");
                System.arraycopy(newEntry.toBytes(), 0, data, offset, DirEntry.SIZE);
                allocation.writeData(inode, data);
                inode.setModifiedTime(System.currentTimeMillis());
                inodeTable.writeInode(dir, inode);
                return;
            }
        }
        throw new FsException("La carpeta no tiene entrada ..");
    }

    // vacío = no tiene nada aparte de "." y ".."
    public boolean isEmpty(int dir) throws Exception {
        for (DirEntry entry : list(dir)) {
            String name = entry.getName();
            if (!name.equals(".") && !name.equals("..")) {
                return false;
            }
        }
        return true;
    }
}