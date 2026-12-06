package filesystemsimulator.commands;

import filesystemsimulator.shell.Session;
import filesystemsimulator.ui.StructPrinter;

public class ViewFilesOpenCommand implements Command {
    @Override
    public String getHelp(){
        return "Muestra los archivos abiertos en el sistema de archivos.";
    }

    @Override
    public void execute(Session session, String[] args) {
        try {
            session.console.println(StructPrinter.printOpenFiles(
                    session.fs.getOpenFileTable().list(), session.getPid(), session.fs.getUserTable()));
        } catch (Exception e) {
            session.console.printError("Error al consultar los archivos abiertos: " + e.getMessage());
        }
    }
}
