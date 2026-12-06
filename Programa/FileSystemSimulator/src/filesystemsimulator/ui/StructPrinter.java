package filesystemsimulator.ui;

import filesystemsimulator.fs.Bitmap;
import filesystemsimulator.fs.structs.Group;
import filesystemsimulator.fs.structs.Inode;
import filesystemsimulator.fs.structs.OpenFileEntry;
import filesystemsimulator.fs.structs.Superblock;
import filesystemsimulator.fs.structs.User;
import filesystemsimulator.security.GroupTable;
import filesystemsimulator.security.UserTable;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class StructPrinter {

    private static final int MAX_BLOCKS_SHOWN = 32;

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

    public static String printOpenFiles(List<OpenFileEntry> lista, long currentPid, UserTable users) {
        DateTimeFormatter timeFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
                .withZone(ZoneId.systemDefault());
        Map<Short, String> names = new HashMap<>();   // <uid , username> , para no buscar dos veces

        StringBuilder sb = new StringBuilder();
        sb.append("Total de archivos abiertos: ").append(lista.size()).append("\n");

        if (lista.isEmpty()) {
            return sb.toString().trim();
        }

        sb.append(String.format("%-2s %-5s %-6s %-5s %-12s %-10s %s%n",
                "", "Slot", "Inodo", "Modo", "Usuario", "Terminal", "Hora"));

        boolean anyMine = false;
        for (OpenFileEntry e : lista) {
            // usuario se busca por uid
            String user = names.get(e.getUid());
            if (user == null) {
                try {
                    User u = users.findByUid(e.getUid());
                    user = (u != null) ? u.getUsername() : String.valueOf(e.getUid());
                } catch (Exception ex) {
                    // si falla por uid
                    user = String.valueOf(e.getUid());
                }
                names.put(e.getUid(), user);
            }

            boolean mine = e.getPid() == currentPid;
            anyMine |= mine;

            sb.append(String.format("%-2s %-5d %-6d %-5s %-12s %-10d %s%n",
                    mine ? "*" : "",
                    e.getSlot(),
                    e.getInode(),
                    String.valueOf((char) e.getMode()),
                    user,
                    e.getPid(),
                    timeFormat.format(Instant.ofEpochMilli(e.getOpenedAt()))));
        }

        if (anyMine) {
            sb.append("* = abierto por esta terminal");
        }
        return sb.toString().trim();
    }

    // FCB (inodo) en cuatro grupos: básica, direcciones, control de acceso y uso.
    // dataBlocks: bloques de datos en orden, sin contar el bloque índice.
    public static String printFcb(String name, int inodeNumber, Inode inode, byte strategy,
                                  List<Integer> dataBlocks, int blockSize,
                                  UserTable users, GroupTable groups,
                                  List<OpenFileEntry> openFiles) {
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
                .withZone(ZoneId.systemDefault());

        StringBuilder sb = new StringBuilder();
        sb.append("=== FCB de ").append(name).append(" (inodo ").append(inodeNumber).append(") ===\n");

        // a. Básica (nombre e inodo van en el encabezado)
        sb.append("Información básica\n");
        sb.append(fcbLine("Tipo", inode.isDir() ? "Directorio" : "Archivo"));

        // b. Direcciones
        sb.append("Direcciones\n");
        sb.append(fcbLine("Estrategia", strategyName(strategy)));
        sb.append(fcbLine("Tamaño usado", fmtNumber(inode.getSize()) + " bytes"));
        int n = dataBlocks.size();
        sb.append(fcbLine("Tamaño asignado", n + (n == 1 ? " bloque" : " bloques")
                + " (" + fmtNumber((long) n * blockSize) + " bytes)"));
        String start = (n == 0 && inode.getBlockCount() == 0)
                ? "(sin bloques)" : String.valueOf(inode.getStartBlock());
        sb.append(fcbLine(strategy == 2 ? "Bloque índice" : "Bloque de inicio", start));
        sb.append(fcbLine("Bloques de datos", formatBlocks(dataBlocks)));

        // c. Control de acceso: el byte son dos dígitos hex (dueño y otros), como 0x64
        int p = inode.getPermissions() & 0xFF;
        sb.append("Control de acceso\n");
        sb.append(fcbLine("Dueño", userName(users, inode.getUid()) + " (uid " + inode.getUid() + ")"));
        sb.append(fcbLine("Grupo", groupName(groups, inode.getGid()) + " (gid " + inode.getGid() + ")"));
        sb.append(fcbLine("Permisos", String.format("%02X", p) + " ("
                + rwx((p >> 4) & 7) + rwx(p & 7) + ")"));
        sb.append(fcbLine("Enlaces", String.valueOf(inode.getLinkCount())));

        // d. Uso
        sb.append("Uso\n");
        sb.append(fcbLine("Creado", dateFormat.format(Instant.ofEpochMilli(inode.getCreatedTime()))));
        sb.append(fcbLine("Modificado", dateFormat.format(Instant.ofEpochMilli(inode.getModifiedTime()))));
        sb.append(fcbLine("Último acceso", dateFormat.format(Instant.ofEpochMilli(inode.getAccessedTime()))));

        List<String> openers = new ArrayList<>();
        for (OpenFileEntry e : openFiles) {
            if (e.getInode() == inodeNumber) {
                openers.add(userName(users, e.getUid())
                        + " (" + (e.isWriteMode() ? "escritura" : "lectura")
                        + ", terminal " + e.getPid() + ")");
            }
        }
        sb.append(fcbLine("Estado", openers.isEmpty() ? "Cerrado" : "Abierto por " + String.join("; ", openers)));

        return sb.toString().trim();
    }

    // "  Etiqueta ........ valor", con la etiqueta rellena con puntos hasta 23 caracteres
    private static String fcbLine(String label, String value) {
        StringBuilder s = new StringBuilder(label).append(' ');
        while (s.length() < 23) {
            s.append('.');
        }
        return "  " + s + " " + value + "\n";
    }

    // 1 024 en vez de 1024
    private static String fmtNumber(long n) {
        return String.format(Locale.US, "%,d", n).replace(',', ' ');
    }

    // 6 -> rw-, 4 -> r--, 7 -> rwx
    private static String rwx(int bits) {
        return "" + ((bits & 4) != 0 ? 'r' : '-')
                  + ((bits & 2) != 0 ? 'w' : '-')
                  + ((bits & 1) != 0 ? 'x' : '-');
    }

    private static String formatBlocks(List<Integer> blocks) {
        if (blocks.isEmpty()) {
            return "(ninguno)";
        }
        StringBuilder s = new StringBuilder("[");
        int shown = Math.min(blocks.size(), MAX_BLOCKS_SHOWN);
        for (int i = 0; i < shown; i++) {
            if (i > 0) s.append(", ");
            s.append(blocks.get(i));
        }
        if (blocks.size() > shown) {
            s.append(", ... y ").append(blocks.size() - shown).append(" más");
        }
        return s.append("]").toString();
    }

    private static String userName(UserTable users, short uid) {
        try {
            User u = users.findByUid(uid);
            return u != null ? u.getUsername() : String.valueOf(uid);
        } catch (Exception e) {
            return String.valueOf(uid);
        }
    }

    private static String groupName(GroupTable groups, short gid) {
        try {
            Group g = groups.findByGid(gid);
            return g != null ? g.getName() : String.valueOf(gid);
        } catch (Exception e) {
            return String.valueOf(gid);
        }
    }
}