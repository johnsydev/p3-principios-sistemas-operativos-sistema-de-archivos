package filesystemsimulator.disk;

import filesystemsimulator.fs.FsException;
import java.io.File;
import java.io.RandomAccessFile;
import java.nio.channels.FileLock;
import java.util.Arrays;
import java.util.HexFormat;

public class Disk {
    private FileLock lock;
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
        // "rw" crea el archivo si no existe, por eso se revisa antes
        if (!new File(filePath).exists()) {
            throw new FsException("No existe el disco: " + filePath);
        }

        diskFile = new RandomAccessFile(filePath, "rw");
        lock();

        // la primera linea (bloque 0) dice cuanto mide cada bloque
        diskFile.seek(0);
        String firstLine = diskFile.readLine();

        // si no hay linea o tiene cantidad impar, no puede ser hex de bytes
        if (firstLine == null || firstLine.isEmpty() || firstLine.length() % 2 != 0) {
            close();
            throw new FsException("El archivo no es un disco valido");
        }

        this.blockSize = firstLine.length() / 2;   // 2 caracteres por byte
        this.lineLength = firstLine.length() + 1;  // + el \n

        // todas las lineas miden lo mismo, asi que el archivo tiene que dividirse exacto
        if (diskFile.length() % lineLength != 0) {
            close();
            throw new FsException("El archivo no es un disco valido");
        }

        this.totalBlocks = (int) (diskFile.length() / lineLength);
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

    public void close() throws Exception {
        unlock(); // nunca dejar el candado puesto al cerrar
        diskFile.close();
    }

    // toma el candado del disco, si otra terminal lo tiene, se queda esperando
    public void lock() throws Exception {
        if (lock == null) {
            lock = diskFile.getChannel().lock();
        }
    }

    // suelta el candado para que otra terminal pueda entrar
    public void unlock() throws Exception {
        if (lock != null) {
            lock.release();
            lock = null;
        }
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

    public int getBlockSize() {
        return blockSize;
    }

    public int getTotalBlocks() {
        return totalBlocks;
    }
}
