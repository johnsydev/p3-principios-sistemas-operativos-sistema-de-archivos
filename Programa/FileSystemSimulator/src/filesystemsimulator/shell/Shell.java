package filesystemsimulator.shell;

import filesystemsimulator.commands.*;
import filesystemsimulator.fs.FsException;
import java.util.Arrays;
import java.util.HashMap;

public class Shell {
    private Session session;
    private HashMap<String, Command> commands = new HashMap<>();

    public Shell(Session session) {
        this.session = session;
        session.setRunning(true);

        commands.put("clear", new ClearCommand());
        commands.put("format", new FormatCommand());
        commands.put("exit", new ExitCommand());
        commands.put("help", new HelpCommand(commands));
        commands.put("viewblock", new ViewBlockCommand());
        commands.put("viewsb", new ViewSbCommand());
    }

    private String getPrompt() {
        String userName = "root";
        String currentDirectory = "";
        String currentFS = session.diskName != null ? session.diskName : "no-disk";

        String prompt = userName + "@" + currentFS + "> ";
        if (!currentDirectory.isEmpty()) {
            prompt = userName + "@" + currentFS + ":" + currentDirectory + "> ";
        }
        return prompt;
    }

    public void run() {
        if (session.fs == null) {
            //session.console.println("No hay disco abierto. Se creará uno nuevo.");
            try {
                commands.get("format").execute(session, new String[0]);
            } catch (Exception e) {
                throw new FsException("Error al formatear el disco: " + e.getMessage());
            }
        }
        

        while (session.isRunning()) {
            String input = session.console.readCommand(getPrompt());
            if (input == null) { // vacío o ctrl+c
                continue;
            }

            String[] parts = splitLine(input);
            if (parts.length == 0) {
                continue; 
            }

            String name = parts[0];
            String[] args = getArgs(parts);

            Command command = commands.get(name);
            if (command == null) {
                session.console.printError("Comando no reconocido: " + input);
            } else {
                try {
                    command.execute(session, args);
                } catch (Exception e) {
                    session.console.printError(e.getMessage());
                }
            }
        }
    }

    // parser

    // "rm -R  docs" -> ["rm", "-R", "docs"]
    private String[] splitLine(String line) {
        line = line.trim();
        if (line.isEmpty()) {
            return new String[0];
        }
        return line.split("\\s+");
    }

    // ["rm", "-R", "docs"] -> ["-R", "docs"]
    private String[] getArgs(String[] parts) {
        return Arrays.copyOfRange(parts, 1, parts.length);
    }
}
