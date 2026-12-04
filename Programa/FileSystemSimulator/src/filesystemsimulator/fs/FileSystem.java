package filesystemsimulator.fs;

import filesystemsimulator.disk.Disk;
import filesystemsimulator.fs.structs.MBR;
import filesystemsimulator.fs.structs.Partition;
import filesystemsimulator.fs.structs.Superblock;

public class FileSystem {
    private Disk disk;
    private Superblock superblock;
    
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
            mbr.getBootMessage(MBR.MSG_INVALID_TABLE);
        }
        if (partition.getType() != MBR.PARTITION_TYPE_DEFAULT) {
            mbr.getBootMessage(MBR.MSG_NOT_FOUND);
        }
        bytes = disk.readBlock(partition.getStartBlock());
        if (!Superblock.isValid(bytes)) {
            mbr.getBootMessage(MBR.MSG_LOAD_ERROR);
        }
        FileSystem fileSystem = new FileSystem();
        fileSystem.superblock = Superblock.fromBytes(bytes);
        fileSystem.disk = disk;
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
}