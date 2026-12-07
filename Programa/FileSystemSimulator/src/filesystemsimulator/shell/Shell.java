package filesystemsimulator.shell;

import filesystemsimulator.commands.*;
import filesystemsimulator.fs.FsException;
import filesystemsimulator.fs.structs.User;
import filesystemsimulator.security.Authenticator;
import filesystemsimulator.ui.Console.TextColor;
import java.util.Arrays;
import java.util.HashMap;
import filesystemsimulator.fs.structs.Inode;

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
        commands.put("pwd", new PwdCommand());
        commands.put("viewblock", new ViewBlockCommand());
        commands.put("viewmap", new ViewMapCommand());
        commands.put("viewsb", new ViewSbCommand());
        commands.put("whoami", new WhoamiCommand());
        commands.put("mkdir", new MkdirCommand());
        commands.put("cd", new CdCommand());
        commands.put("ls", new LsCommand());
        commands.put("touch", new TouchCommand());
        commands.put("note", new NoteCommand());
        commands.put("cat", new CatCommand());
        commands.put("less", new LessCommand());
        commands.put("viewFilesOpen", new ViewFilesOpenCommand());
        commands.put("viewFCB", new ViewFcbCommand());
        commands.put("viewInode", new ViewInodeCommand());
        commands.put("useradd", new UserAddCommand());
        commands.put("groupadd", new GroupAddCommand());
        commands.put("passwd", new PasswdCommand());
        commands.put("su", new SuCommand());
        commands.put("whereis", new WhereisCommand());
        commands.put("rm", new RmCommand());
        commands.put("chown", new ChownCommand());
        commands.put("chgrp", new ChgrpCommand());
        commands.put("chmod", new ChmodCommand());
        commands.put("ln", new LnCommand());
        commands.put("mv", new MvCommand());
        commands.put("infoFS", new InfoFsCommand());
    }

    private String getPrompt() {
        String userName = session.user != null ? session.user.getUsername().trim() : "root";
        String currentDirectory = session.getCurrentDirectoryPath();
        String currentFS = session.diskName != null ? session.diskName : "no-disk";

        String prompt = userName + "@" + currentFS + "> ";
        if (!currentDirectory.isEmpty()) {
            prompt = userName + "@" + currentFS + ":" + currentDirectory + "> ";
        }
        return prompt;
    }

    private String validateLoginInput(String input) {
        if (input == null) {
            session.console.printError("Inicio de sesión cancelado.");
            session.exit();
            return null;
        }
        return input;
    }

    private void login() {
        if (session.fs == null) {
            return;
        }

        for (int i = 0; i < 3; i++) {
            if (!session.isRunning()) {
                return;
            }
            session.console.println("Ingrese sus credenciales para continuar.");
            Authenticator auth = new Authenticator(session.fs.getUserTable());
            String username = validateLoginInput(session.console.readLine(session.console.getColoredText("[login] user: ", TextColor.CYAN)));
            if (username == null) {
                return;
            }
            String password = validateLoginInput(session.console.readPassword(session.console.getColoredText("[login] password: ", TextColor.CYAN)));
            if (password == null) {
                return;
            }

            try {
                User authenticatedUser = auth.authenticate(username, password);
                if (authenticatedUser == null) {
                    int remainingAttempts = 2 - i;
                    String attemptMessage = "[" + remainingAttempts + " intentos restantes]\n";
                    if (remainingAttempts == 1) {
                        attemptMessage = "[1 intento restante]\n";
                    }
                    if (remainingAttempts > 0) {
                        session.console.printError("Autenticación fallida. Intente nuevamente. " + attemptMessage);
                    } else {
                        session.console.printError("Autenticación fallida. Límite de intentos alcanzado. Saliendo del programa.");
                    }
                    continue;
                }
                session.user = authenticatedUser;
                session.goHome();
                session.console.println("¡Autenticación exitosa!\n");
                return; // autenticación exitosa
            } catch (Exception e) {
                session.console.printError("Error durante la autenticación: " + e.getMessage());
                session.exit();
                return;
            }
        }

        // intentos agotados
        session.exit();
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
        else {
            login();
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

            Command command = commands.get(name);   // distingue mayúsculas de minúsculas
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