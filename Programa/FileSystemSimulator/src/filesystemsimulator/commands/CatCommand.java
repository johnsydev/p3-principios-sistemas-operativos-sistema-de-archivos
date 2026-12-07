package filesystemsimulator.commands;

import filesystemsimulator.fs.OpenFileTable;
import filesystemsimulator.fs.structs.Inode;
import filesystemsimulator.fs.structs.OpenFileEntry;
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

        OpenFileTable oft = null;
        int slot = -1;
    
        try {
            int inodeId = session.fs.getPathResolver().resolve(ruta, session.getCurrentDirectoryInode(), session.user);
            Inode inode = session.fs.stat(inodeId);
            if (inode.isDir()) {
                session.console.printError("cat: " + ruta + ": Es un directorio");
                return;
            }

            oft = session.fs.getOpenFileTable();
            short uid = session.user.getUid();
            long pid = session.getPid();
            slot = oft.open(inodeId, uid, pid, OpenFileEntry.MODE_READ); // abrir el archivo en modo lectura

            byte[] data = session.fs.readFile(session.user, inodeId);
            String content = new String(data, "UTF-8");
            if (!content.isEmpty()) {
                session.console.println(content);
            }
                
        } catch (Exception ex) {
            session.console.printError("cat: " + ex.getMessage());
        } finally {
            // cerrar siempre, aunque la lectura haya fallado
            if (oft != null && slot >= 0) {
                try {
                    oft.close(slot);
                } catch (Exception ex) {
                    session.console.printError("cat: no se pudo cerrar el archivo: " + ex.getMessage());
                }
            }
        }

        
    }
}