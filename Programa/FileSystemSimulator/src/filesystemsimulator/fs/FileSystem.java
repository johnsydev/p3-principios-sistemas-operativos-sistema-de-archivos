package filesystemsimulator.fs;

import filesystemsimulator.disk.Disk;
import filesystemsimulator.fs.allocation.AllocationStrategy;
import filesystemsimulator.fs.structs.DirEntry;
import filesystemsimulator.fs.structs.Inode;
import filesystemsimulator.fs.structs.MBR;
import filesystemsimulator.fs.structs.Partition;
import filesystemsimulator.fs.structs.Superblock;
import filesystemsimulator.fs.structs.User;
import filesystemsimulator.security.GroupTable;
import filesystemsimulator.security.Permissions;
import filesystemsimulator.security.UserTable;
import java.util.List;

public class FileSystem {
    private Disk disk;
    private Superblock superblock;
    private UserTable userTable;
    private GroupTable groupTable;
    private Bitmap bitmap;
    private InodeTable inodeTable;
    private AllocationStrategy allocation;
    private DirectoryManager directoryManager;
    private PathResolver pathResolver;
    private OpenFileTable openFileTable;

        public static FileSystem mount(String ruta) throws Exception {
        // validar archivo existe
        Disk disk = new Disk();
        disk.openDisk(ruta); // aqui ya se tiene el candado

        try {
            byte[] bytes = disk.readBlock(0);
            if (!MBR.isValid(bytes)) {
                throw new FsException("El archivo no tiene un MBR valido");
            }
            MBR mbr = MBR.fromBytes(bytes);
            Partition partition = mbr.getPartition(0);
            if (partition == null || !partition.isActive()) {
                throw new FsException(mbr.getBootMessage(MBR.MSG_INVALID_TABLE));
            }
            if (partition.getType() != MBR.PARTITION_TYPE_DEFAULT) {
                throw new FsException(mbr.getBootMessage(MBR.MSG_NOT_FOUND));
            }
            bytes = disk.readBlock(partition.getStartBlock());
            if (!Superblock.isValid(bytes)) {
                throw new FsException(mbr.getBootMessage(MBR.MSG_LOAD_ERROR));
            }
            FileSystem fileSystem = new FileSystem();
            fileSystem.superblock = Superblock.fromBytes(bytes);
            fileSystem.disk = disk;
            fileSystem.userTable = new UserTable(disk, fileSystem.superblock);
            fileSystem.groupTable = new GroupTable(disk, fileSystem.superblock);
            fileSystem.bitmap = new Bitmap(disk, fileSystem.superblock);
            fileSystem.inodeTable = new InodeTable(disk, fileSystem.superblock);
            fileSystem.allocation = AllocationStrategy.create(fileSystem.superblock.getStrategy(), disk, fileSystem.bitmap);
            fileSystem.directoryManager = new DirectoryManager(fileSystem.inodeTable, fileSystem.allocation);
            fileSystem.pathResolver = new PathResolver(fileSystem.directoryManager, fileSystem.inodeTable);
            fileSystem.openFileTable = new OpenFileTable(fileSystem.disk, fileSystem.superblock);

            disk.unlock(); // ya se leyo todo lo necesario para montar, se suelta el candado
            return fileSystem;
        } catch (Exception e) {
            disk.close(); // si algo fallo, se suelta el candado y se cierra el disco
            throw e;
        }
    }

    private void require(boolean allowed) throws FsException {
        if (!allowed) {
            throw new FsException("Permiso denegado");
        }
    }

    // Crear en un directorio exige w y x sobre ese directorio (el padre)
    private void requireCreateIn(User user, Inode parent) throws FsException {
        require(Permissions.canWrite(user, parent) && Permissions.canExec(user, parent));
    }

    // r en el directorio
    public List<DirEntry> listDir(User user, int dir) throws Exception {
        Inode inode = inodeTable.readInode(dir);
        if (!inode.isDir()) {
            throw new FsException("No es un directorio");
        }
        require(Permissions.canRead(user, inode));
        return directoryManager.list(dir);
    }

    // w y x en el directorio padre
    public int makeDir(User user, int cwd, String ruta) throws Exception {
        int padreInode = getPathResolver().resolveParent(ruta, cwd, user);   // pide x en cada paso del camino
        String nombre = getPathResolver().getLastName(ruta);

        requireCreateIn(user, inodeTable.readInode(padreInode));

        if (directoryManager.find(padreInode, nombre) != null) {
            throw new FsException("El directorio ya existe");
        }

        return directoryManager.createDir(padreInode, nombre, user.getUid(), user.getGid(), (byte) 0x75);
    }

    // Crea un archivo vacío en la ruta especificada (w y x en el directorio padre).
    // Devuelve el inodo del archivo nuevo.
    public int createFile(User user, int cwd, String ruta) throws Exception {
        int padreInode = getPathResolver().resolveParent(ruta, cwd, user);   // pide x en cada paso del camino
        String nombre = getPathResolver().getLastName(ruta);

        requireCreateIn(user, inodeTable.readInode(padreInode));

        if (directoryManager.find(padreInode, nombre) != null) {
            throw new FsException("El archivo ya existe");
        }

        Inode inode = new Inode(Inode.FILE, (byte) 0x64, user.getUid(), user.getGid());
        int inodeId = inodeTable.allocate(inode);

        try {
            directoryManager.add(padreInode, new DirEntry(inodeId, Inode.FILE, nombre));
        } catch (Exception e) {
            inodeTable.freeInode(inodeId);   // no dejar el inodo reservado si add falló
            throw e;
        }
        return inodeId;
    }

    // Lee el contenido completo del archivo cuyo inodo es "numero" (r en el archivo).
    public byte[] readFile(User user, int numero) throws Exception {
        Inode inode = inodeTable.readInode(numero);

        if (inode.isDir()) {
            throw new FsException("Es un directorio, no se puede leer");
        }
        require(Permissions.canRead(user, inode));

        byte[] data = allocation.readData(inode);

        // actualizar la fecha y guardar el inodo
        inode.setAccessedTime(System.currentTimeMillis());
        inodeTable.writeInode(numero, inode);

        return data;
    }

    // Guarda el contenido del archivo (w en el archivo).
    public void writeFile(User user, int numero, byte[] data) throws Exception {
        Inode inode = inodeTable.readInode(numero);

        if (inode.isDir()) {
            throw new FsException("Es un directorio, no se puede escribir");
        }
        require(Permissions.canWrite(user, inode));

        allocation.writeData(inode, data);

        // actualizar la fecha y guardar el inodo
        inode.setAccessedTime(System.currentTimeMillis());
        inode.setModifiedTime(System.currentTimeMillis());
        inodeTable.writeInode(numero, inode);
    }

    // Borrar un archivo o directorio (w en el directorio que lo contiene)
    public void remove(User u, int cwd, String path, boolean recursive) throws Exception {
        String name = getPathResolver().getLastName(path);
        int parent = getPathResolver().resolveParent(path, cwd, u);

        DirEntry entry = directoryManager.find(parent, name);
        if (entry == null) {
            throw new FsException("No existe el archivo o directorio " + path);
        }

        // para borrar se necesita escribir en la carpeta que lo contiene, no en el archivo
        require(Permissions.canWrite(u, inodeTable.readInode(parent)));

        int inodeId = entry.getInode();

        if (entry.isDir()) {
            if (inodeId == cwd) { // si intenta borrar el directorio donde esta parado, no se puede
                throw new FsException("No se puede borrar el directorio donde esta parado");
            }
            if (!directoryManager.isEmpty(inodeId)) {
                if (!recursive) {
                    throw new FsException("El directorio no esta vacio, use rm -R");
                }
                removeTree(u, inodeId); // primero se vacia por dentro
            }
            // se quita el nombre antes de liberar
            directoryManager.remove(parent, name);
            freeDir(inodeId);
        } else {
            if (openFileTable.isOpen(inodeId)) {
                throw new FsException("El archivo esta abierto y no se puede borrar");
            }
            unlink(parent, name, inodeId);
        }
    }

    // Vacia una carpeta de adentro hacia afuera, primero lo que tiene y al final cada subcarpeta
    private void removeTree(User u, int dir) throws Exception {
        // para quitar nombres de esta carpeta hace falta w en ella
        require(Permissions.canWrite(u, inodeTable.readInode(dir)));

        for (DirEntry entry : directoryManager.list(dir)) {
            String name = entry.getName();
            if (name.equals(".") || name.equals("..")) {
                continue; // "." es ella misma y ".." es el padre, no se entra
            }

            if (entry.isDir()) {
                removeTree(u, entry.getInode()); // vaciar la subcarpeta
                directoryManager.remove(dir, name); // quitar su nombre
                freeDir(entry.getInode()); // liberarla vacia
            } else {
                if (openFileTable.isOpen(entry.getInode())) {
                    throw new FsException("El archivo " + name + " esta abierto y no se puede borrar");
                }
                unlink(dir, name, entry.getInode());
            }
        }
    }

    // Quita un nombre de un archivo y solo lo libera si era el ultimo nombre que tenia
    private void unlink(int parent, String name, int inodeId) throws Exception {
        directoryManager.remove(parent, name);

        Inode inode = inodeTable.readInode(inodeId);
        inode.setLinkCount((short) (inode.getLinkCount() - 1));

        if (inode.getLinkCount() <= 0) {
            // ya nadie lo puede encontrar, entonces se limpian sus bloques y su inodo
            allocation.freeAllData(inode);
            inodeTable.freeInode(inodeId);
        } else {
            // si todavia tiene otro nombre (un ln), solo se guarda el contador nuevo
            inodeTable.writeInode(inodeId, inode);
        }
    }

    // Libera una carpeta que ya esta vacia
    private void freeDir(int inodeId) throws Exception {
        Inode inode = inodeTable.readInode(inodeId);
        allocation.freeAllData(inode);
        inodeTable.freeInode(inodeId);
    }

    // Mueve o renombra. Solo cambian los nombres, el inodo y los bloques no se tocan
    public void move(User u, int cwd, String source, String dest) throws Exception {
        String srcName = getPathResolver().getLastName(source);
        int srcParent = getPathResolver().resolveParent(source, cwd, u);

        DirEntry entry = directoryManager.find(srcParent, srcName);
        if (entry == null) {
            throw new FsException("No existe el archivo o directorio " + source);
        }

        // si el destino ya existe y es una carpeta, el archivo va adentro con el mismo nombre
        int existing = -1;
        try {
            existing = getPathResolver().resolve(dest, cwd, u);
        } catch (FsException e) {
            existing = -1; // el destino no existe, entonces es el nombre nuevo
        }

        int destParent;
        String destName;
        if (existing != -1 && inodeTable.readInode(existing).isDir()) {
            destParent = existing;
            destName = srcName;
        } else {
            destParent = getPathResolver().resolveParent(dest, cwd, u);
            destName = getPathResolver().getLastName(dest);
        }

        if (directoryManager.find(destParent, destName) != null) {
            throw new FsException("Ya existe " + destName + " en el destino");
        }

        // w en las dos carpetas, la de origen y la de destino
        require(Permissions.canWrite(u, inodeTable.readInode(srcParent)));
        require(Permissions.canWrite(u, inodeTable.readInode(destParent)));

        // una carpeta no se puede meter dentro de si misma porque quedaria desconectada del arbol
        if (entry.isDir() && isInside(destParent, entry.getInode())) {
            throw new FsException("No se puede mover una carpeta dentro de si misma");
        }

        // primero se pone el nombre nuevo y despues se quita el viejo, asi nunca queda sin nombre
        directoryManager.add(destParent, new DirEntry(entry.getInode(), entry.getType(), destName));
        directoryManager.remove(srcParent, srcName);

        // si una carpeta cambio de padre, su ".." tiene que apuntar al padre nuevo
        if (entry.isDir() && destParent != srcParent) {
            directoryManager.updateParent(entry.getInode(), destParent);
        }
    }

    // Revisa si una carpeta esta dentro de otra subiendo por los ".." hasta llegar a la raiz
    private boolean isInside(int dir, int ancestor) throws Exception {
        int current = dir;
        while (true) {
            if (current == ancestor) {
                return true;
            }
            if (current == Superblock.getRootInode()) {
                return false;
            }
            current = directoryManager.find(current, "..").getInode();
        }
    }

    // Crea otro nombre para el mismo archivo (lo que va a usar ln). No copia nada
    public void link(User u, int cwd, String original, String linkPath) throws Exception {
        int inodeId = getPathResolver().resolve(original, cwd, u);
        Inode inode = inodeTable.readInode(inodeId);

        // solo archivos, porque enlazar carpetas podria hacer ciclos en el arbol
        if (inode.isDir()) {
            throw new FsException("No se pueden enlazar directorios");
        }
        require(Permissions.canRead(u, inode)); // r en el original

        int parent = getPathResolver().resolveParent(linkPath, cwd, u);
        String name = getPathResolver().getLastName(linkPath);

        require(Permissions.canWrite(u, inodeTable.readInode(parent))); // w en el directorio destino
        if (directoryManager.find(parent, name) != null) {
            throw new FsException("Ya existe " + name);
        }

        // el nombre nuevo apunta al mismo inodo, y el inodo cuenta un nombre mas
        directoryManager.add(parent, new DirEntry(inodeId, Inode.FILE, name));
        inode.setLinkCount((short) (inode.getLinkCount() + 1));
        inodeTable.writeInode(inodeId, inode);
    }


    // Devuelve el inodo número "numero" 
    public Inode stat(int numero) throws Exception {
        Inode inode = inodeTable.readInode(numero);
        if (inode.isFree()) {
            throw new FsException("No existe el inodo " + numero);
        }
        return inode;
    }

    public void refresh() throws Exception {
        byte[] bytes = disk.readBlock(1);
        Superblock fresh = Superblock.fromBytes(bytes);
        superblock.copyFrom(fresh);
        bitmap.reload();
    }

    // Crea /user/<username> como root 
    public int createHome(User nuevo) throws Exception {
        // root lo crea
        int userDir = pathResolver.resolveAsRoot("/user", Superblock.getRootInode());

        int homeInode = directoryManager.createDir(userDir, nuevo.getUsername().trim(),
                (short) 0, (short) 0, (byte) 0x75);

        // cambiar dueño, grupo y permisos
        Inode inode = inodeTable.readInode(homeInode);
        inode.setUid(nuevo.getUid());
        inode.setGid(nuevo.getGid());
        inode.setPermissions((byte) 0x70);
        inodeTable.writeInode(homeInode, inode);

        return homeInode;
    }

    public AllocationStrategy getAllocationStrategy() {
        return allocation;
    }

    public Disk getDisk() {
        return disk;
    }

    public Superblock getSuperblock() {
        return superblock;
    }

    public void setDisk(Disk disk) {
        this.disk = disk;
    }

    public void setSuperblock(Superblock superblock) {
        this.superblock = superblock;
    }

    public UserTable getUserTable() {
        return userTable;
    }

    public GroupTable getGroupTable() {
        return groupTable;
    }

    public Bitmap getBitmap() {
        return bitmap;
    }

    public InodeTable getInodeTable() {
        return inodeTable;
    }

    public AllocationStrategy getAllocation() {
        return allocation;
    }

    public DirectoryManager getDirectoryManager() {
        return directoryManager;
    }

    public PathResolver getPathResolver() {
        return pathResolver;
    }

    public OpenFileTable getOpenFileTable() {
        return openFileTable;
    }

    public void setOpenFileTable(OpenFileTable openFileTable) {
        this.openFileTable = openFileTable;
    }
}