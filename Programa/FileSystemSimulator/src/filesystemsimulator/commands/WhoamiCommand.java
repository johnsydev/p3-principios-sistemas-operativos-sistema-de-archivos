package filesystemsimulator.commands;

import filesystemsimulator.shell.Session;

public class WhoamiCommand implements Command {

    @Override
    public String getHelp() {
        return "Imprime el nombre del usuario actual y su nombre.";
    }

    @Override
    public void execute(Session session, String[] args) {
        session.console.println("username: " + session.user.getUsername());
        session.console.println("Full name: " + session.user.getFullName());
    }
}
