package filesystemsimulator.utils;

import java.nio.charset.StandardCharsets;

public class ByteUtils {

    // texto -> arreglo de "length" bytes (rellena con 0 o corta)
    public static byte[] textToBytes(String text, int length) {
        byte[] result = new byte[length];   // todo en 0
        byte[] textBytes = text.getBytes(StandardCharsets.US_ASCII);
        for (int i = 0; i < length && i < textBytes.length; i++) {
            result[i] = textBytes[i];
        }
        return result;
    }

    // arreglo -> texto, leyendo desde offset hasta el primer 0
    public static String bytesToText(byte[] data, int offset, int length) {
        String text = "";
        for (int i = 0; i < length; i++) {
            if (data[offset + i] == 0) {
                break;
            }
            text += (char) data[offset + i];
        }
        return text;
    }
}