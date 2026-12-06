package filesystemsimulator.commands;

import filesystemsimulator.shell.Session;

public class PwdCommand implements Command {

    @Override
    public String getHelp() {
        return "Muestra la ruta del directorio actual.";
    }

    @Override
    public void execute(Session session, String[] args) {
        session.console.println(session.getCurrentDirectoryPath());
    }
}