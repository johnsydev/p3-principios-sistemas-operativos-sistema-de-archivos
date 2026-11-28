/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package filesystemsimulator;

import org.jline.terminal.Attributes;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;

/**
 *
 * @author johns
 */
public class FileSystemSimulator {

    /**
     * @param args the command line arguments
     */
    public static void main(String[] args) throws Exception {
        Terminal terminal = TerminalBuilder.builder().system(true).build();

        System.out.println("Tipo de terminal: " + terminal.getType());
        System.out.println("Presione teclas (q para salir)...");

        // modo raw: cada tecla llega apenas se presiona
        Attributes original = terminal.enterRawMode();

        while (true) {
            int c = terminal.reader().read();
            if (c == 'q') {
                break;
            }
            if (c == 27) { // ESC, puede ser el inicio de una flecha
                int c2 = terminal.reader().read(150);
                int c3 = terminal.reader().read(150);
                // ESC [ A   -    ESC O A
                if (c2 == '[' || c2 == 'O') {
                    if (c3 == 'A') System.out.println("ARRIBA\r");
                    else if (c3 == 'B') System.out.println("ABAJO\r");
                    else if (c3 == 'C') System.out.println("DERECHA\r");
                    else if (c3 == 'D') System.out.println("IZQUIERDA\r");
                    else System.out.println("Secuencia rara: 27 " + c2 + " " + c3 + "\r");
                } else {
                    System.out.println("ESC (llego: " + c2 + " " + c3 + ")\r");
                }
            }
        }

        // consola normal
        terminal.setAttributes(original);
        terminal.close();
        System.out.println("JLine funciona.");
    }
    
}
