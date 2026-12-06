package filesystemsimulator.commands;

import filesystemsimulator.shell.Session;

public class MkdirCommand implements Command {

    @Override
    public String getHelp() {
        return "Crea un nuevo directorio.";
    }

    @Override
    public void execute(Session session, String[] args) {
        if (args.length == 0) {
            session.console.printError("Falta argumento: nombre del directorio");
            return;
        }

        for (String ruta : args) {
            try {
                session.fs.makeDir(session.user, session.getCurrentDirectoryInode(), ruta);
            } catch (Exception e) {
                // un error no detiene a los demas argumentos
                session.console.printError("No se puede crear el directorio '" + ruta + "': " + e.getMessage());
            }
        }
    }
}