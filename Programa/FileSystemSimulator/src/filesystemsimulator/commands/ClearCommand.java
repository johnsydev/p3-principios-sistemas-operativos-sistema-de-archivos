package filesystemsimulator.commands;

import filesystemsimulator.shell.Session;

public class ClearCommand implements Command {

    @Override
    public String getHelp() {
        return "Limpia la pantalla de la consola.";
    }

    @Override
    public void execute(Session session, String[] args) {
        session.console.clearScreen();
    }
}