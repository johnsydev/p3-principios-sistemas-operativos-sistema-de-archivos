package filesystemsimulator.ui;

import org.jline.terminal.Attributes;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;
import org.jline.reader.EndOfFileException;
import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;
import org.jline.reader.UserInterruptException;

public class Console {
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

    public String readLine(String prompt) {
        try {
            return lineReader.readLine(prompt);
        } catch (UserInterruptException e) { //ctrl+c
            return "";
        } catch (EndOfFileException e) { //ctrl+d
            return ""; // ver despues
        }
    }
}
