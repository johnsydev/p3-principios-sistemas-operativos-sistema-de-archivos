package filesystemsimulator.commands;

import filesystemsimulator.fs.PathResolver;
import filesystemsimulator.fs.structs.Inode;
import filesystemsimulator.shell.Session;

public class CdCommand implements Command {

    @Override
    public String getHelp() {
        return "Cambia el directorio actual.";
    }

    @Override
    public void execute(Session session, String[] args) {
        // si no hay argumentos, ir al home
        if (args.length == 0) {
            try {
                session.goHome();
            } catch (Exception e) {
                session.console.printError("cd:" + e.getMessage());
            }
            return;
        }

        if(args.length > 1) {
            session.console.printError("cd: demasiados argumentos");
            return;
        }

        String ruta = args[0];
        try {
            // resolver la ruta a un inodo
            int inodeId = session.fs.getPathResolver().resolve(ruta, session.getCurrentDirectoryInode(), session.user);

            // el último pedazo de la ruta tiene que ser un directorio
            Inode inode = session.fs.getInodeTable().readInode(inodeId);
            if (!inode.isDir()) {
                session.console.printError("cd: " + ruta + ": No es un directorio");
                return;
            }

            // actualizar el inodo y la ruta en texto (normalize resuelve "." y "..")
            session.setCurrentDirectoryInode(inodeId);
            session.setCurrentDirectoryPath(
                    PathResolver.normalize(ruta, session.getCurrentDirectoryPath()));
        } catch (Exception e) {
            session.console.printError("cd: " + ruta + ": " + e.getMessage());
        }

        
    }
}