package filesystemsimulator.commands;

import filesystemsimulator.fs.structs.Inode;
import filesystemsimulator.shell.Session;
import filesystemsimulator.ui.StructPrinter;

public class ViewFcbCommand implements Command {
    @Override
    public String getHelp() {
        return "Muestra el FCB de un archivo o directorio (viewFcb ruta).";
    }

    @Override
    public void execute(Session session, String[] args) {
        if (args.length != 1) {
            session.console.printError("Uso: viewfcb <ruta>");
            return;
        }
        try {
            int inodeNumber = session.fs.getPathResolver().resolve(args[0], session.getCurrentDirectoryInode(), session.user);
            Inode inode = session.fs.stat(inodeNumber);
            String name = args[0].equals("/") ? "/" : session.fs.getPathResolver().getLastName(args[0]);
            session.console.println(StructPrinter.printFcb(
                    name, inodeNumber, inode,
                    session.fs.getSuperblock().getStrategy(),
                    session.fs.getAllocation().getListBlocks(inode),
                    session.fs.getSuperblock().getBlockSize(), session.fs.getUserTable(),
                    session.fs.getGroupTable(), session.fs.getOpenFileTable().list()));
        } catch (Exception e) {
            session.console.printError("Error al consultar el FCB: " + e.getMessage());
        }
    }
}
