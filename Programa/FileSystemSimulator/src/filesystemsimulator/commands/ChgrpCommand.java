package filesystemsimulator.commands;

import filesystemsimulator.shell.Session;
import filesystemsimulator.fs.structs.Inode;
import filesystemsimulator.fs.structs.DirEntry;
import filesystemsimulator.fs.structs.Group;
import java.util.List;

public class ChgrpCommand implements Command {

    @Override
    public String getHelp() {
        return "Cambia el grupo de un archivo o directorio.";
    }

    @Override
    public void execute(Session session, String[] args) {
        if (args.length < 2) {
            session.console.printError("Faltan argumentos para chgrp. Uso: chgrp [-R] <grupo> <archivo>");
            return;
        }

        if (args.length > 3) {
            session.console.printError("Demasiados argumentos para chgrp. Uso: chgrp [-R] <grupo> <archivo>");
            return;
        }

        String groupName;
        String path;
        boolean recursive = false;

        if (args.length == 2) {
            groupName = args[0];
            path = args[1];
        } else {
            if (!args[0].equals("-R")) {
                session.console.printError("Opción no válida para chgrp. Uso: chgrp [-R] <grupo> <archivo>");
                return;
            }
            groupName = args[1];
            path = args[2];
            recursive = true;
        }

        try {
            // el grupo tiene que existir
            Group group = session.fs.getGroupTable().findByName(groupName);
            if (group == null) {
                session.console.printError("chgrp: el grupo '" + groupName + "' no existe");
                return;
            }
            int groupId = group.getGid();

            int inodeId = session.fs.getPathResolver().resolve(path, session.getCurrentDirectoryInode(), session.user);
            Inode inode = session.fs.getInodeTable().readInode(inodeId);

            // solo el dueño o root pueden cambiar el grupo
            if (session.user.getUid() != 0 && session.user.getUid() != inode.getUid()) {
                session.console.printError("chgrp: solo el dueño o root pueden cambiar el grupo");
                return;
            }

            // un usuario normal solo puede cambiar al grupo del que es parte (excepto root)
            if (session.user.getUid() != 0 && session.user.getGid() != groupId) {
                session.console.printError("chgrp: no se puede cambiar el grupo debido a que no perteneces a ese grupo");
                return;
            }

            if (recursive) {
                if (!inode.isDir()) {
                    session.console.printError("chgrp: la opción -R solo se puede usar con directorios");
                    return;
                }
                changeGroupRecursively(session, inodeId, groupId, path); // modifica esta carpeta y todo lo de adentro
            } else {
                inode.setGid((short) groupId);
                session.fs.getInodeTable().writeInode(inodeId, inode);
            }
        } catch (Exception ex) {
            session.console.printError("chgrp: " + ex.getMessage());
        }
    }

    private void changeGroupRecursively(Session session, int inodeId, int groupId, String path) throws Exception {
        Inode inode = session.fs.getInodeTable().readInode(inodeId);

        // cada archivo se revisa por separado, pues un usuario normal solo cambia los suyos
        if (session.user.getUid() != 0 && session.user.getUid() != inode.getUid()) {
            session.console.printError("chgrp: no se puede cambiar el grupo de '" + path + "': no es el dueño");
            return;
        }

        inode.setGid((short) groupId);
        session.fs.getInodeTable().writeInode(inodeId, inode);

        if (inode.isDir()) {
            List<DirEntry> children = session.fs.getDirectoryManager().list(inodeId);
            for (DirEntry child : children) {
                if (child.getName().equals(".") || child.getName().equals("..")) {
                    continue;
                }
                // la ruta del hijo
                changeGroupRecursively(session, child.getInode(), groupId, path + "/" + child.getName());
            }
        }
    }
}