package filesystemsimulator.commands;

import filesystemsimulator.shell.Session;

public class TouchCommand implements Command {

    @Override
    public String getHelp() {
        return "Crea un archivo vacío.";
    }

    @Override
    public void execute(Session session, String[] args) {
        if (args.length == 0) {
            session.console.printError("Falta argumento: nombre del archivo");
            return;
        }
        for (String arg : args) {
            
            String ruta = arg;
            try {
                session.fs.createFile(session.user, session.getCurrentDirectoryInode(), ruta);
            } catch (Exception e) {
                session.console.printError("No se puede crear el archivo '" + ruta + "': " + e.getMessage());
                continue;
            }

            session.console.println("Archivo '" + ruta + "' creado exitosamente.");
        }
    }
}