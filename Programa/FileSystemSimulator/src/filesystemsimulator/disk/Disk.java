package filesystemsimulator.disk;

import java.io.RandomAccessFile;
import java.util.Arrays;
import java.util.HexFormat;

public class Disk {
    private RandomAccessFile diskFile;
    private int blockSize;
    private int totalBlocks;
    private int lineLength;

    public void createDisk(String filePath, int blockSize, int totalBlocks) throws Exception {
        this.blockSize = blockSize;
        this.totalBlocks = totalBlocks;
        this.lineLength = blockSize * 2 + 1;

        diskFile = new RandomAccessFile(filePath, "rw");
        
        diskFile.setLength(0);

        byte[] emptyBlock = new byte[blockSize]; // todo en 0
        for (int i = 0; i < totalBlocks; i++) {
            writeBlock(i, emptyBlock);
        }
    }

    public void openDisk(String filePath) throws Exception {
        diskFile = new RandomAccessFile(filePath, "rw");
        // seguir despues
    }

    public void writeBlock(int blockNumber, byte[] data) throws Exception {
        checkBlockNumber(blockNumber);
        if (data.length > blockSize) {
            throw new IllegalArgumentException("Datos demasiado grandes para el bloque");
        }

        // si los datos son mas cortos, se rellena con ceros hasta el tamaño del bloque
        byte[] fullBlock = Arrays.copyOf(data, blockSize);
        String hex = byteToHex(fullBlock);

        diskFile.seek((long) blockNumber * lineLength);
        diskFile.writeBytes(hex + "\n");
    }

    public void writeBlock(int blockNumber, String normalData) throws Exception {
        writeBlock(blockNumber, normalData.getBytes());
    }

    public byte[] readBlock(int blockNumber) throws Exception {
        checkBlockNumber(blockNumber);

        diskFile.seek((long) blockNumber * lineLength);
        String hex = diskFile.readLine();
        return byteFromHex(hex);
    }


    // Utils

    private String byteToHex(byte[] data) {
        return HexFormat.of().withUpperCase().formatHex(data);
    }

    private byte[] byteFromHex(String hex) {
        return HexFormat.of().parseHex(hex);
    }

    // Validaciones
    private void checkBlockNumber(int blockNumber) {
        if (blockNumber < 0 || blockNumber >= totalBlocks) {
            throw new IllegalArgumentException("Numero de bloque invalido: " + blockNumber);
        }
    }
}
