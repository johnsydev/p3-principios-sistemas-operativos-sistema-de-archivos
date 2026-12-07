package filesystemsimulator.commands;

import filesystemsimulator.shell.Session;
import filesystemsimulator.fs.structs.Inode;
import filesystemsimulator.security.Permissions;

public class ChmodCommand implements Command {

    @Override
    public String getHelp() {
        return "Cambia los permisos de un archivo o directorio.";
    }

    @Override
    public void execute(Session session, String[] args) {
        if (args.length < 2) {
            session.console.printError("Faltan argumentos para chmod. Uso: chmod <permisos> <archivo>");
            return;
        }

        if (args.length > 2) {
            session.console.printError("Demasiados argumentos para chmod. Uso: chmod <permisos> <archivo>");
            return;
        }

        String mode = args[0];
        String path = args[1];

        try {
            byte newPermissions = (byte) Permissions.parse(mode);

            int inodeId = session.fs.getPathResolver().resolve(path, session.getCurrentDirectoryInode(), session.user);
            Inode inode = session.fs.getInodeTable().readInode(inodeId);

            // solo el dueño o root pueden cambiar los permisos
            if (session.user.getUid() != 0 && session.user.getUid() != inode.getUid()) {
                session.console.printError("chmod: solo el dueño o root pueden cambiar los permisos");
                return;
            }

            inode.setPermissions(newPermissions);
            session.fs.getInodeTable().writeInode(inodeId, inode);
        } catch (Exception ex) {
            session.console.printError("chmod: " + ex.getMessage());
        }
    }
}