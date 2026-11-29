package filesystemsimulator.commands;

import filesystemsimulator.shell.Session;

public class ExitCommand implements Command {

    @Override
    public String getHelp() {
        return "Finaliza la ejecución del simulador.";
    }

    @Override
    public void execute(Session session, String[] args) {
        session.exit();
    }
}