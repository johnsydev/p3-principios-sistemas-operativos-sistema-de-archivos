package filesystemsimulator.ui;

import org.jline.terminal.Attributes;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;
import org.jline.utils.AttributedStringBuilder;
import org.jline.utils.AttributedStyle;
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

    public Terminal terminal;
    private LineReader lineReader;

    public Console() throws Exception {
        this.terminal = TerminalBuilder.builder().system(true).build();
        this.lineReader = LineReaderBuilder.builder().terminal(terminal).build();
    }

    private void enterRawMode() {
        terminal.enterRawMode();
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
            return "";
        } catch (EndOfFileException e) { //ctrl+d
            return ""; // ver despues
        }
    }

    public String getColoredText(String message, TextColor color) {
        return new AttributedStringBuilder()
            .style(color.getStyle())
            .append(message)
            .style(AttributedStyle.DEFAULT)
            .toAnsi(terminal);
    }
}
