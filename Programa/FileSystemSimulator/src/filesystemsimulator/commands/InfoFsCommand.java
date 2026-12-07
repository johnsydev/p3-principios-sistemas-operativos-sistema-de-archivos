package filesystemsimulator.commands;

import filesystemsimulator.fs.structs.Superblock;
import filesystemsimulator.shell.Session;

import java.util.Locale;

public class InfoFsCommand implements Command {

    private static final double BYTES_PER_MB = 1024.0 * 1024.0;

    @Override
    public String getHelp() {
        return "Muestra la informacion del sistema de archivos.";
    }

    @Override
    public void execute(Session session, String[] args) {
        if (session.fs == null) {
            session.console.printError("infoFS: no hay un disco abierto");
            return;
        }

        Superblock sb = session.fs.getSuperblock();
        long blockSize = sb.getBlockSize();

        // tamaño = total x bloque; usado = (total - libres) x bloque; disponible = libres x bloque
        long size = sb.getTotalBlocks() * blockSize;
        long used = (long) (sb.getTotalBlocks() - sb.getFreeBlocks()) * blockSize;
        long free = sb.getFreeBlocks() * blockSize;

        int usedInodes = sb.getTotalInodes() - sb.getFreeInodes();

        // formato del enunciado
        session.console.println("Nombre del FileSystem: " + sb.getFsName());
        session.console.println("Tamaño: " + toMb(size));
        session.console.println("Espacio utilizado: " + toMb(used));
        session.console.println("Disponible: " + toMb(free));

        // datos extra
        session.console.println("Estrategia: " + strategyName(sb.getStrategy()));
        session.console.println("Tamaño de bloque: " + sb.getBlockSize() + " bytes");
        session.console.println("Inodos usados: " + usedInodes + ", libres: " + sb.getFreeInodes());
    }

    
    private String toMb(long bytes) {
        return String.format(Locale.US, "%.2f", bytes / BYTES_PER_MB).replace('.', ',') + " MB";
    }

    // 0: Contigua, 1: Enlazada, 2: Indexada
    private String strategyName(byte strategy) {
        switch (strategy) {
            case 0: return "Contigua";
            case 1: return "Enlazada";
            case 2: return "Indexada";
            default: return "Desconocida (" + strategy + ")";
        }
    }
}