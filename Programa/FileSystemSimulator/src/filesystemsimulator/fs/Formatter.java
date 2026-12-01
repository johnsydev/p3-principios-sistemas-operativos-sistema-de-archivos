package filesystemsimulator.fs;

import filesystemsimulator.disk.Disk;
import filesystemsimulator.fs.structs.MBR;
import filesystemsimulator.fs.structs.Partition;

public class Formatter {
    public static final byte PARTITION_TYPE_DEFAULT = (byte) 0x53; // S de "Simulator"
    public static final String BOOT_TEXT = "fileSystemSimulator bootloader v1\0"
                + "Tabla de particiones invalida\0"
                + "Error al cargar el sistema de archivos\0"
                + "No se encontro el sistema de archivos\0";

    public static Disk format(String diskName, int diskSizeKB, int blockSize, int strategy) throws Exception {
        int totalBlocks = diskSizeKB * 1024 / blockSize;

        Disk disk = new Disk();
        disk.createDisk(diskName + ".fs", blockSize, totalBlocks);

        Partition p = new Partition(Partition.ACTIVE, PARTITION_TYPE_DEFAULT, 1, totalBlocks - 1);

        MBR mbr = new MBR(BOOT_TEXT);
        mbr.setPartition(0, p);

        disk.writeBlock(0, mbr.toBytes());

        return disk;
    }
}
