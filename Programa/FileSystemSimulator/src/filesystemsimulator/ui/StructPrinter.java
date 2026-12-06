package filesystemsimulator.ui;

import filesystemsimulator.fs.Bitmap;
import filesystemsimulator.fs.structs.Superblock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class StructPrinter {

    // arma el texto del superbloque, campo por campo, con su offset
    public static String printSuperblock(Superblock sb) {
        String text = "SUPERBLOQUE (bloque 1)\n";

        // identificacion
        text += line(0,  "Marca",            Superblock.getMagic());
        text += line(4,  "Nombre del disco", sb.getFsName());

        // como esta hecho el disco
        text += line(20, "Tamaño de bloque", sb.getBlockSize() + " bytes");
        text += line(24, "Total de bloques", sb.getTotalBlocks() + " (" + sizeText((long) sb.getTotalBlocks() * sb.getBlockSize()) + ")");
        text += line(28, "Bloques libres",   sb.getFreeBlocks() + " (" + sizeText((long) sb.getFreeBlocks() * sb.getBlockSize()) + ")");
        text += line(32, "Estrategia",       strategyName(sb.getStrategy()));
        text += line(33, "Total de inodos",  sb.getTotalInodes() + "");
        text += line(37, "Inodos libres",    sb.getFreeInodes() + "");

        // donde empieza cada seccion
        text += line(41, "Inicio bitmap",    "bloque " + sb.getBitMapStartBlock());
        text += line(45, "Inicio usuarios",  "bloque " + sb.getUsersStartBlock());
        text += line(49, "Inicio grupos",    "bloque " + sb.getGroupsStartBlock());
        text += line(53, "Inicio abiertos",  "bloque " + sb.getOpenFilesStartBlock());
        text += line(57, "Inicio inodos",    "bloque " + sb.getInodesStartBlock());
        text += line(61, "Inicio datos",     "bloque " + sb.getDataStartBlock());
        text += line(65, "Inodo raiz",       Superblock.getRootInode() + "");

        // fecha y limites
        text += line(69, "Fecha de formato", dateText(sb.getCreatedAt()));
        text += line(77, "Max. usuarios",    sb.getMaxUsers() + "");
        text += line(79, "Max. grupos",      sb.getMaxGroups() + "");
        text += line(81, "Max. abiertos",    sb.getMaxOpenFiles() + "");

        return text;
    }

    // una linea: "  [20]  Tamaño de bloque .... 512 bytes"
    private static String line(int offset, String name, String value) {
        String dots = ".".repeat(Math.max(2, 20 - name.length()));
        return String.format("  [%2d]  %s %s %s%n", offset, name, dots, value);
    }

    // En MB o KB, redondeando hacia abajo. 1024 bytes = 1 KB, 1024 KB = 1 MB
    private static String sizeText(long bytes) {
        if (bytes >= 1024 * 1024) {
            return (bytes / (1024 * 1024)) + " MB";
        }
        return (bytes / 1024) + " KB";
    }

    // 0: Contigua, 1: Enlazada, 2: Indexada
    private static String strategyName(byte strategy) {
        switch (strategy) {
            case 0: return "Contigua";
            case 1: return "Enlazada";
            case 2: return "Indexada";
            default: return "Desconocida (" + strategy + ")";
        }
    }

    // milisegundos -> "02/12/2026 16:23:03"
    private static String dateText(long millis) {
        DateTimeFormatter format = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(format);
    }

    public static String printBlockMap(Bitmap bitmap, int total) {
        // Filas de 32 o 64 bloques, según el tamaño del bitmap
        int perRow = (total <= 1024) ? 32 : 64;

        // un solo recorrido: cuántos hay ocupados y cuál es el último
        int used = 0;
        int lastUsed = -1;
        for (int i = 0; i < total; i++) {
            if (bitmap.isUsed(i)) {
                used++;
                lastUsed = i;
            }
        }

        // hasta la última fila con algo ocupado, más una (si no hay nada ocupado, una sola)
        int totalRows = (total + perRow - 1) / perRow;
        int shownRows = (lastUsed < 0) ? 1 : Math.min(totalRows, lastUsed / perRow + 2);

        StringBuilder sb = new StringBuilder();
        for (int row = 0; row < shownRows; row++) {
            int start = row * perRow;
            int end = Math.min(start + perRow, total);
            sb.append(String.format("%6d  ", start));   // número del primer bloque de la fila
            for (int i = start; i < end; i++) {
                sb.append(bitmap.isUsed(i) ? "█" : "·");
            }
            sb.append("\n");
        }
        if (shownRows < totalRows) {
            sb.append("   ...\n");                       // filas omitidas
        }

        int free = total - used;
        String percent = String.format(Locale.US, "%.1f", used * 100.0 / total).replace('.', ',');
        sb.append("  Libres: ").append(free)
          .append("   Ocupados: ").append(used)
          .append("   Usado: ").append(percent).append(" %");
        return sb.toString();
    }
}