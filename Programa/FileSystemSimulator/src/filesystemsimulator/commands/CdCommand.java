package filesystemsimulator.commands;

import filesystemsimulator.fs.PathResolver;
import filesystemsimulator.fs.structs.Inode;
import filesystemsimulator.security.Permissions;
import filesystemsimulator.shell.Session;

public class CdCommand implements Command {

    @Override
    public String getHelp() {
        return "Cambia el directorio actual. Sin argumentos va al HOME. Uso: cd [ruta]";
    }

    @Override
    public void execute(Session session, String[] args) {
        // sin argumentos: ir al HOME del usuario
        if (args.length == 0) {
            try {
                session.goHome();
            } catch (Exception e) {
                session.console.printError("cd: " + e.getMessage());
            }
            return;
        }

        if (args.length > 1) {
            session.console.printError("cd: demasiados argumentos");
            return;
        }

        String ruta = args[0];
        try {
            PathResolver resolver = session.fs.getPathResolver();

            // x en cada carpeta del camino
            int inodeId = resolver.resolve(ruta, session.getCurrentDirectoryInode(), session.user);

            Inode inode = session.fs.stat(inodeId);
            if (!inode.isDir()) {
                session.console.printError("cd: " + ruta + ": No es un directorio");
                return;
            }

            // para entrar hace falta x en el destino (/ y /user son de paso para todos)
            if (!resolver.isPublicDir(inodeId) && !Permissions.canExec(session.user, inode)) {
                session.console.printError("cd: " + ruta + ": Permiso denegado");
                return;
            }

            session.setCurrentDirectoryInode(inodeId);
            session.setCurrentDirectoryPath(
                    PathResolver.normalize(ruta, session.getCurrentDirectoryPath()));
        } catch (Exception e) {
            session.console.printError("cd: " + ruta + ": " + e.getMessage());
        }
    }
}