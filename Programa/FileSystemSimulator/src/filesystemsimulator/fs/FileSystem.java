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
import filesystemsimulator.security.UserTable;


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
        disk.openDisk(ruta);
        byte[] bytes = disk.readBlock(0);
        if (!MBR.isValid(bytes)) {
            throw new IllegalArgumentException("El archivo no tiene un MBR valido");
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
        return fileSystem;
    }

    public int makeDir(User user, int cwd, String ruta) throws Exception {
        int padreInode = getPathResolver().resolveParent(ruta, cwd);
        String nombre = getPathResolver().getLastName(ruta);

        if (directoryManager.find(padreInode, nombre) != null) {
            throw new FsException("El directorio ya existe");
        }

        return directoryManager.createDir(padreInode, nombre, user.getUid(), user.getGid(), (byte) 0x75);
    }

    // Crea un archivo vacío en la ruta especificada. Devuelve el inodo del archivo nuevo.
    public int createFile(User user, int cwd, String ruta) throws Exception {
        int padreInode = getPathResolver().resolveParent(ruta, cwd);
        String nombre = getPathResolver().getLastName(ruta);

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

    // Lee el contenido completo del archivo cuyo inodo es "numero".
    public byte[] readFile(User user, int numero) throws Exception {
        Inode inode = inodeTable.readInode(numero);

        if (inode.isDir()) {
            throw new FsException("Es un directorio, no se puede leer");
        }

        byte[] data = allocation.readData(inode);

        // actualizar la fecha y guardar el inodo
        inode.setAccessedTime(System.currentTimeMillis());
        inodeTable.writeInode(numero, inode);

        return data;
    }

    public void writeFile(User user, int numero, byte[] data) throws Exception {
        Inode inode = inodeTable.readInode(numero);

        if (inode.isDir()) {
            throw new FsException("Es un directorio, no se puede escribir");
        }

        allocation.writeData(inode, data);

        // actualizar la fecha y guardar el inodo
        inode.setAccessedTime(System.currentTimeMillis());
        inode.setModifiedTime(System.currentTimeMillis());
        inodeTable.writeInode(numero, inode);
    }

    // Devuelve el inodo número "numero" 
    public Inode stat(int numero) throws Exception {
        Inode inode = inodeTable.readInode(numero);
        if (inode.isFree()) {
            throw new FsException("No existe el inodo " + numero);
        }
        return inode;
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