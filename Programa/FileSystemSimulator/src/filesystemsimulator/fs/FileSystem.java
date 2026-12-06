package filesystemsimulator.fs;

import filesystemsimulator.disk.Disk;
import filesystemsimulator.fs.allocation.AllocationStrategy;
import filesystemsimulator.fs.structs.MBR;
import filesystemsimulator.fs.structs.Partition;
import filesystemsimulator.fs.structs.Superblock;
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
        return fileSystem;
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
        return new PathResolver(directoryManager, inodeTable);
    }
}