package filesystemsimulator.commands;

import filesystemsimulator.shell.Session;
import java.util.HashMap;

public class HelpCommand implements Command {

    private HashMap<String, Command> commands;

    public HelpCommand(HashMap<String, Command> commands) {
        this.commands = commands;
    }

    @Override
    public String getHelp() {
        return "Muestra información sobre los comandos disponibles.";
    }

    @Override
    public void execute(Session session, String[] args) {
        session.console.println("Comandos disponibles:");
        // imprime ordenados
        commands.keySet().stream().sorted().forEach(commandName -> {
            Command command = commands.get(commandName);
            session.console.println(commandName + ": " + command.getHelp());
        });
    }
}
