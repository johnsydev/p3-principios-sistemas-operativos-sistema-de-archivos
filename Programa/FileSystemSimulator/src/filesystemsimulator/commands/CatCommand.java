package filesystemsimulator.commands;

import filesystemsimulator.fs.structs.Inode;
import filesystemsimulator.shell.Session;

public class CatCommand implements Command {

    @Override
    public String getHelp() {
        return "Muestra el contenido de un archivo.";
    }

    @Override
    public void execute(Session session, String[] args) {
        if (args.length == 0) {
            session.console.printError("Falta argumento: nombre del archivo");
            return;
        }
        String ruta = args[0];
    
        try {
            int inodeId = session.fs.getPathResolver().resolve(ruta, session.getCurrentDirectoryInode());
            Inode inode = session.fs.stat(inodeId);
            if (inode.isDir()) {
                session.console.printError("cat: " + ruta + ": Es un directorio");
                return;
            }

            byte[] data = session.fs.readFile(session.user, inodeId);
            session.console.print(new String(data, "UTF-8"));
                
        } catch (Exception ex) {
            session.console.printError("cat: " + ex.getMessage());
        }
        

        
    }
}