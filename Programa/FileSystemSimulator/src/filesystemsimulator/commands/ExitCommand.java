package filesystemsimulator.commands;

import filesystemsimulator.fs.OpenFileTable;
import filesystemsimulator.shell.Session;

public class ExitCommand implements Command {

    @Override
    public String getHelp() {
        return "Finaliza la ejecución del simulador.";
    }

    @Override
    public void execute(Session session, String[] args) {
        session.exit();
        OpenFileTable oft = session.fs.getOpenFileTable();
        long pid = session.getPid();
        try {
            oft.closeAllOf(pid);
        } catch (Exception e) {
            session.console.printError("No se pudieron cerrar los archivos abiertos."); 
        }
    } 
}