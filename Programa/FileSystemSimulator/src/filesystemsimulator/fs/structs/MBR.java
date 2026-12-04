package filesystemsimulator.fs.structs;

import filesystemsimulator.utils.ByteUtils;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

public class MBR {
    public static final int SIZE = 512;
    public static final int COUNT_PARTITIONS = 4;
    public static final int PARTITION_TYPE_DEFAULT = 0x53; 

    public static final int MSG_INVALID_TABLE = 1;
    public static final int MSG_LOAD_ERROR = 2;   
    public static final int MSG_NOT_FOUND = 3;  
      

    private String bootText;

    // la tabla siempre tiene 4 espacios, aunque solo se use el primero
    private Partition[] partitions = new Partition[COUNT_PARTITIONS];

    public MBR(String bootText) {
        this.bootText = bootText;
    }

    public void setPartition(int index, Partition partition) {
        partitions[index] = partition;
    }

    public Partition getPartition(int index) {
        return partitions[index];
    }

    public String getBootMessage(int index) {
        String[] parts = bootText.split("\0");
        if (index < parts.length) {
            return parts[index];
        }
        return "Error en el disco"; // si algo falla
    }

    public byte[] toBytes() {
        ByteBuffer buf = ByteBuffer.allocate(SIZE); // 512 bytes en 0

        // bytes 0 a 445 texto de arranque
        buf.put(0, ByteUtils.textToBytes(bootText, 446));

        // bytes 446 a 509 particiones de 16 bytes
        for (int i = 0; i < COUNT_PARTITIONS; i++) {
            if (partitions[i] != null) {
                buf.put(446 + i * Partition.SIZE, partitions[i].toBytes());
            }
        }

        // firma 55 AA
        buf.put(510, (byte) 0x55);
        buf.put(511, (byte) 0xAA);

        return buf.array();
    }

    public static MBR fromBytes(byte[] bytes) {
        // // texto de arranque: bytes 0 a 445 completos, para no perder los mensajes de boot
        String text = new String(bytes, 0, 446, StandardCharsets.US_ASCII);
        MBR mbr = new MBR(text);

        for (int i = 0; i < COUNT_PARTITIONS; i++) {
            int offset = 446 + i * Partition.SIZE;
            // si el tipo es 0, la particion esta vacia y se deja en null
            if (bytes[offset + 1] != 0) {
                mbr.setPartition(i, Partition.fromBytes(bytes, offset));
            }
        }
        return mbr;
    }

    // revisa si el bloque 0 es un MBR valido con la firma 55 AA
    public static boolean isValid(byte[] bytes) {
        return bytes.length >= SIZE
            && bytes[510] == (byte) 0x55
            && bytes[511] == (byte) 0xAA;
    }
}