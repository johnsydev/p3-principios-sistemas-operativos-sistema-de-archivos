package filesystemsimulator.commands;

import filesystemsimulator.shell.Session;

public class LnCommand implements Command {

    @Override
    public String getHelp() {
        return "Crea un enlace simbólico.";
    }

    @Override
    public void execute(Session session, String[] args) {
        if (args.length != 2) {
            session.console.printError("Uso: ln <origen> <destino>");
            return;
        }

        String sourcePath = args[0];
        String destPath = args[1];

        try {
            session.fs.link(session.user, session.getCurrentDirectoryInode(), sourcePath, destPath);
        } catch (Exception e) {
            session.console.printError("ln: " + e.getMessage());
        }
    }
}