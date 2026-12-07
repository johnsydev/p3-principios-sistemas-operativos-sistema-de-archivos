package filesystemsimulator.commands;

import filesystemsimulator.shell.Session;
import filesystemsimulator.fs.structs.Inode;
import filesystemsimulator.fs.structs.DirEntry;
import filesystemsimulator.fs.structs.User;
import java.util.List;

public class ChownCommand implements Command {

    @Override
    public String getHelp() {
        return "Cambia el propietario de un archivo o directorio (solo root).";
    }

    @Override
    public void execute(Session session, String[] args) {
        if (args.length < 2) {
            session.console.printError("Faltan argumentos para chown. Uso: chown [-R] <usuario> <archivo>");
            return;
        }

        if (args.length > 3) {
            session.console.printError("Demasiados argumentos para chown. Uso: chown [-R] <usuario> <archivo>");
            return;
        }

        String userName;
        String path;
        boolean recursive = false;

        if (args.length == 2) {
            userName = args[0];
            path = args[1];
        } else {
            if (!args[0].equals("-R")) {
                session.console.printError("Opción no válida para chown. Uso: chown [-R] <usuario> <archivo>");
                return;
            }
            userName = args[1];
            path = args[2];
            recursive = true;
        }

        // solo root puede cambiar el dueño
        if (session.user.getUid() != 0) {
            session.console.printError("chown: solo root puede cambiar el propietario");
            return;
        }

        try {
            // el usuario tiene que existir
            User newOwner = session.fs.getUserTable().findByName(userName);
            if (newOwner == null) {
                session.console.printError("chown: el usuario '" + userName + "' no existe");
                return;
            }
            int userId = newOwner.getUid();

            int inodeId = session.fs.getPathResolver().resolve(path, session.getCurrentDirectoryInode(), session.user);
            Inode inode = session.fs.getInodeTable().readInode(inodeId);

            if (recursive) {
                if (!inode.isDir()) {
                    session.console.printError("chown: la opción -R solo se puede usar con directorios");
                    return;
                }
                changeOwnerRecursively(session, inodeId, userId); // cambia esta carpeta y todo lo de adentro
            } else {
                inode.setUid((short) userId);
                session.fs.getInodeTable().writeInode(inodeId, inode);
            }
        } catch (Exception ex) {
            session.console.printError("chown: " + ex.getMessage());
        }
    }

    private void changeOwnerRecursively(Session session, int inodeId, int userId) throws Exception {
        Inode inode = session.fs.getInodeTable().readInode(inodeId);
        inode.setUid((short) userId);
        session.fs.getInodeTable().writeInode(inodeId, inode);

        if (inode.isDir()) {
            List<DirEntry> children = session.fs.getDirectoryManager().list(inodeId);
            for (DirEntry child : children) {
                if (child.getName().equals(".") || child.getName().equals("..")) {
                    continue;
                }
                changeOwnerRecursively(session, child.getInode(), userId);
            }
        }
    }
}