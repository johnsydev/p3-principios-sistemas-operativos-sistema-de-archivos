package filesystemsimulator.ui;

import org.jline.terminal.Attributes;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;
import org.jline.utils.AttributedStringBuilder;
import org.jline.utils.AttributedStyle;
import org.jline.utils.InfoCmp;
import org.jline.reader.EndOfFileException;
import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;
import org.jline.reader.UserInterruptException;

public class Console {

    public enum TextColor {
        BLACK(AttributedStyle.BLACK),
        RED(AttributedStyle.RED),
        GREEN(AttributedStyle.GREEN),
        YELLOW(AttributedStyle.YELLOW),
        BLUE(AttributedStyle.BLUE),
        MAGENTA(AttributedStyle.MAGENTA),
        CYAN(AttributedStyle.CYAN),
        WHITE(AttributedStyle.WHITE);

        private final int code;

        TextColor(int code) {
            this.code = code;
        }

        public AttributedStyle getStyle() {
            return AttributedStyle.BOLD.foreground(code);
        }
    }

    public enum KeyEnum {
        UP("UP"),
        DOWN("DOWN"),
        LEFT("LEFT"),
        RIGHT("RIGHT"),
        ENTER("ENTER"),
        ESCAPE("ESCAPE"),
        BACKSPACE("BACKSPACE"),
        CTRL_X("CTRL_X"),
        CHAR("CHAR"),
        UNKNOWN("UNKNOWN");

        private final String key;

        KeyEnum(String key) {
            this.key = key;
        }
    }

    public Terminal terminal;
    private LineReader lineReader;

    private char lastChar; // la ultima letra que lee readKey cuando devuelve CHAR

    public Console() throws Exception {
        this.terminal = TerminalBuilder.builder().system(true).build();
        this.lineReader = LineReaderBuilder.builder().terminal(terminal).build();
    }

    public Attributes enterRawMode() {
        return terminal.enterRawMode();
    }

    public void print(String message) {
        terminal.writer().print(message);
        terminal.flush();
    }

    public void println(String message) {
        terminal.writer().println(message);
        terminal.flush();
    }

    public void printError(String message) {
        terminal.writer().println(getColoredText(message, TextColor.RED));
        terminal.flush();
    }

    public String readCommand(String prompt) {
        String coloredPrompt = getColoredText(prompt, TextColor.BLUE);
        return readLine(coloredPrompt);
    }

    public String readLine(String prompt) {
        try {
            return lineReader.readLine(prompt);
        } catch (UserInterruptException e) { //ctrl+c
            return null;
        } catch (EndOfFileException e) { //ctrl+d
            return null; // ver despues
        }
    }

    public String readPassword(String prompt) {
        String coloredPrompt = getColoredText(prompt, TextColor.BLUE);
        try {
            return lineReader.readLine(coloredPrompt, '*');
        } catch (UserInterruptException e) { // ctrl+c
            return null;
        } catch (EndOfFileException e) {     // ctrl+d
            return null;
        }
    }

    public void clearScreen() {
        terminal.puts(InfoCmp.Capability.clear_screen);
        terminal.writer().print("\033[3J"); // borrar el historial no visible
        terminal.flush();
    }

    public void clearLines(int n) {
        for (int i = 0; i < n; i++) {
            print("\033[1A");  // subir una linea
            print("\r\033[2K"); // borrar esa linea completa
        }
    }

    public KeyEnum readKey() {
        Attributes original = terminal.enterRawMode();   // guardar como estaba
        try {
            int ch = terminal.reader().read();

            if (ch == 13 || ch == 10) {
                return KeyEnum.ENTER;
            }
            if (ch == 8 || ch == 127) {
                return KeyEnum.BACKSPACE;
            }
            if (ch == 24) {
                return KeyEnum.CTRL_X;
            }
            if (ch == 27) {
                int next1 = terminal.reader().read(150);
                if (next1 == '[' || next1 == 'O') {
                    int next2 = terminal.reader().read(150);
                    switch (next2) {
                        case 'A': return KeyEnum.UP;
                        case 'B': return KeyEnum.DOWN;
                        case 'C': return KeyEnum.RIGHT;
                        case 'D': return KeyEnum.LEFT;
                    }
                    return KeyEnum.UNKNOWN;
                }
                return KeyEnum.ESCAPE; 
            }
            if (ch >= 32 || ch == 9) {
                lastChar = (char) ch;
                return KeyEnum.CHAR;
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            terminal.setAttributes(original);
        }
        return KeyEnum.UNKNOWN;
    }

    public String getColoredText(String message, TextColor color) {
        return new AttributedStringBuilder()
            .style(color.getStyle())
            .append(message)
            .style(AttributedStyle.DEFAULT)
            .toAnsi(terminal);
    }


    public char getLastChar() {
        return lastChar;
    }

    // con ese escape se mueve el cursor
    public void moveCursor(int row, int col) {
        print("\033[" + row + ";" + col + "H");
    }

    public int getWidth() {
        int width = terminal.getColumns();
        if (width <= 0) {
            return 80; // por defecto
        }
        return width;
    }

    public int getHeight() {
        int height = terminal.getRows();
        if (height <= 0) {
            return 24;
        }
        return height;
    }

    // esto es para evitar error visual al pegar mucho texto
    public boolean hasPendingInput() {
        try {
            return terminal.reader().peek(1) >= 0;
        } catch (Exception e) {
            return false;
        }
    }
}
