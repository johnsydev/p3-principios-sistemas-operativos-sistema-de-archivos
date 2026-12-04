package filesystemsimulator.ui;

public class HexDump {

    public static String format(byte[] bytes, int numBloque) {
        StringBuilder sb = new StringBuilder();

        // titulo y encabezado
        if (numBloque == 1) {
            sb.append("Superbloque\n");
        } else {
            sb.append("Bloque ").append(numBloque).append(" (").append(bytes.length).append(" bytes)\n");
        }
        
        sb.append("Offset  ");
        for (int i = 0; i < 16; i++) {
            sb.append(String.format("%02X ", i));
        }
        sb.append(" ASCII\n");

        int offset = 0;
        while (offset < bytes.length) {
            int len = Math.min(16, bytes.length - offset);

            // contar filas completas seguidas que estan en cero
            int zeroRows = 0;
            int pos = offset;
            while (pos + 16 <= bytes.length) {
                boolean allZero = true;
                for (int i = 0; i < 16; i++) {
                    if (bytes[pos + i] != 0) {
                        allZero = false;
                        break;
                    }
                }
                if (!allZero) break;
                zeroRows++;
                pos += 16;
            }

            // varias filas en cero seguidas: una sola linea con *
            if (zeroRows > 1) {
                sb.append("*\n");
                offset = pos;
                continue;
            }

            // fila normal: offset, bytes en hex y caracteres
            sb.append(String.format("%04X    ", offset));
            StringBuilder ascii = new StringBuilder();
            for (int i = 0; i < 16; i++) {
                if (i < len) {
                    int b = bytes[offset + i] & 0xFF;
                    sb.append(String.format("%02X ", b));
                    ascii.append(b >= 32 && b <= 126 ? (char) b : '.');
                } else {
                    sb.append("   "); // espacios para bytes faltantes
                }
            }
            sb.append(" ").append(ascii).append("\n");
            offset += len;
        }

        return sb.toString();
    }
}