package filesystemsimulator.commands;

import filesystemsimulator.fs.structs.Inode;
import filesystemsimulator.shell.Session;

public class ViewInodeCommand implements Command {
    @Override
    public String getHelp() {
        return "Muestra los campos del inodo indicado (viewinode N).";
    }

    @Override
    public void execute(Session session, String[] args) {
        if (args.length != 1) {
            session.console.printError("Uso: viewinode <numero de inodo>");
            return;
        }

        final int number;
        try {
            number = Integer.parseInt(args[0]);
        } catch (NumberFormatException e) {
            session.console.printError("El numero de inodo debe ser un entero valido.");
            return;
        }

        try {
            Inode inode = session.fs.getInodeTable().readInode(number);
            String output = "Inodo " + number + "\n"
                    + "Tipo: " + inode.getType() + "\n"
                    + "Permisos: " + inode.getPermissions() + "\n"
                    + "Cantidad de enlaces: " + inode.getLinkCount() + "\n"
                    + "UID: " + inode.getUid() + "\n"
                    + "GID: " + inode.getGid() + "\n"
                    + "Tamaño: " + inode.getSize() + "\n"
                    + "Fecha de creación: " + inode.getCreatedTime() + "\n"
                    + "Fecha de modificación: " + inode.getModifiedTime() + "\n"
                    + "Fecha de último acceso: " + inode.getAccessedTime() + "\n"
                    + "Bloque inicial: " + inode.getStartBlock() + "\n"
                    + "Cantidad de bloques: " + inode.getBlockCount() + "\n"
                    + "Último bloque: " + inode.getLastBlock();
            session.console.println(output);
        } catch (Exception e) {
            session.console.printError("Error al consultar el inodo: " + e.getMessage());
        }
    }
}
