package filesystemsimulator.commands;

import filesystemsimulator.shell.Session;

public class MvCommand implements Command {

    @Override
    public String getHelp() {
        return "Mueve o renombra un archivo o directorio. Uso: mv <origen> <destino>";
    }

    @Override
    public void execute(Session session, String[] args) {
        if (args.length != 2) {
            session.console.printError("mv: se necesitan 2 argumentos. Uso: mv <origen> <destino>");
            return;
        }

        try {
            session.fs.move(session.user, session.getCurrentDirectoryInode(), args[0], args[1]);
        } catch (Exception e) {
            session.console.printError("mv: no se puede mover '" + args[0] + "': " + e.getMessage());
        }
    }
}