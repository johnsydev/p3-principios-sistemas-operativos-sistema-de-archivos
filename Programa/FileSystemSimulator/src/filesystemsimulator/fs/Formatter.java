package filesystemsimulator.fs;

import filesystemsimulator.disk.Disk;
import filesystemsimulator.fs.allocation.AllocationStrategy;
import filesystemsimulator.fs.structs.Group;
import filesystemsimulator.fs.structs.MBR;
import filesystemsimulator.fs.structs.Partition;
import filesystemsimulator.fs.structs.Superblock;
import filesystemsimulator.fs.structs.User;
import filesystemsimulator.security.GroupTable;
import filesystemsimulator.security.UserTable;

public class Formatter {
    public static final byte PARTITION_TYPE_DEFAULT = (byte) 0x53; // S de "Simulator"
    public static final String BOOT_TEXT = "fileSystemSimulator bootloader v1\0"
                + "Tabla de particiones invalida\0"
                + "Error al cargar el sistema de archivos\0"
                + "No se encontro el sistema de archivos\0";

    // Límites del sistema de archivos que se pasan al superbloque
    public static final short MAX_USERS = 16;
    public static final short MAX_GROUPS = 16;
    public static final short MAX_OPEN_FILES = 16;
    public static final int BLOCKS_PER_INODE = 4;

    // permisos de los directorios iniciales
    private static final byte PERMS_ROOT_DIR = (byte) 0x75;   // /
    private static final byte PERMS_USER_DIR = (byte) 0x75;   // /user
    private static final byte PERMS_HOME_ROOT = (byte) 0x70;  // /root

    // tamaño en bytes de cada registro
    private static final int USER_SIZE = 128;
    private static final int GROUP_SIZE = 32;
    private static final int OPEN_FILE_SIZE = 32;
    private static final int INODE_SIZE = 64;

    public static Disk format(String diskName, int diskSizeKB, int blockSize, byte strategy, String rootPassword) throws Exception {
        int totalBlocks = diskSizeKB * 1024 / blockSize;

        Disk disk = new Disk();
        disk.createDisk(diskName + ".fs", blockSize, totalBlocks);

        Partition p = new Partition(Partition.ACTIVE, PARTITION_TYPE_DEFAULT, 1, totalBlocks - 1);

        MBR mbr = new MBR(BOOT_TEXT);
        mbr.setPartition(0, p);

        disk.writeBlock(0, mbr.toBytes());

        Superblock sb = createSuperblock(diskName, blockSize, totalBlocks, strategy);
        disk.writeBlock(1, sb.toBytes());

        
        Bitmap bitmap = new Bitmap(disk, sb);
        for (int n = 0; n < sb.getDataStartBlock(); n++) {
            bitmap.set(n); // MBR, superbloque, bitmap, tablas e inodos
        }
        bitmap.save();

        // grupo root
        GroupTable groups = new GroupTable(disk, sb);
        groups.add(new Group((short) 0, Group.ACTIVE, "root"));

        // directorios iniciales: / (inodo 1), /user (inodo 2) y /root (inodo 3)
        InodeTable inodeTable = new InodeTable(disk, sb);
        AllocationStrategy allocation = createAllocation(strategy, disk, sb, bitmap);
        DirectoryManager dirs = new DirectoryManager(inodeTable, allocation);

        int rootDir = dirs.createRoot((short) 0, (short) 0, PERMS_ROOT_DIR);
        dirs.createDir(rootDir, "user", (short) 0, (short) 0, PERMS_USER_DIR);
        int rootHome = dirs.createDir(rootDir, "root", (short) 0, (short) 0, PERMS_HOME_ROOT);

        //usuario root, con su HOME ya creado
        UserTable users = new UserTable(disk, sb);
        users.add(new User((short) 0, (short) 0, User.ACTIVE,
                "root", "Administrador", rootPassword, rootHome));

        // guardar lo que cambió
        bitmap.save();
        disk.writeBlock(1, sb.toBytes());

        return disk;
    }

    // 0 = Contigua, 1 = Enlazada, 2 = Indexada
    private static AllocationStrategy createAllocation(byte strategy, Disk disk, Superblock sb, Bitmap bitmap) {
        return AllocationStrategy.create(strategy, disk, bitmap);
    }

    private static Superblock createSuperblock(String diskName, int blockSize, int totalBlocks, byte strategy) {
        int totalInodes = totalBlocks / BLOCKS_PER_INODE;

        // 0 = MBR, 1 = superbloque, desde el 2 van las secciones una tras otra
        int bitMapStartBlock = 2;
        int usersStartBlock = bitMapStartBlock + blocksNeededFor(totalBlocks / 8, blockSize); // 1 bit por bloque
        int groupsStartBlock = usersStartBlock + blocksNeededFor(MAX_USERS * USER_SIZE, blockSize);
        int openFilesStartBlock = groupsStartBlock + blocksNeededFor(MAX_GROUPS * GROUP_SIZE, blockSize);
        int inodesStartBlock = openFilesStartBlock + blocksNeededFor(MAX_OPEN_FILES * OPEN_FILE_SIZE, blockSize);
        int dataStartBlock = inodesStartBlock + blocksNeededFor(totalInodes * INODE_SIZE, blockSize);

        Superblock sb = new Superblock(diskName, blockSize, totalBlocks, (byte) strategy,
                                       MAX_USERS, MAX_GROUPS, MAX_OPEN_FILES);
        sb.setSectionStartBlocks(totalInodes, bitMapStartBlock, usersStartBlock, groupsStartBlock,
                                 openFilesStartBlock, inodesStartBlock, dataStartBlock);
        return sb;
    }

    // cuantos bloques hacen falta para guardar "bytes"
    private static int blocksNeededFor(int bytes, int blockSize) {
        return (bytes + blockSize - 1) / blockSize;
    }
}