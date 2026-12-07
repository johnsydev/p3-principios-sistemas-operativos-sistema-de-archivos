package filesystemsimulator.commands;

import java.nio.charset.StandardCharsets;

import filesystemsimulator.fs.OpenFileTable;
import filesystemsimulator.fs.PathResolver;
import filesystemsimulator.fs.structs.OpenFileEntry;
import filesystemsimulator.shell.Session;
import filesystemsimulator.ui.TextPager;

public class LessCommand implements Command {

    @Override
    public String getHelp() {
        return "Muestra el contenido de un archivo de forma paginada.";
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
            PathResolver resolver = session.fs.getPathResolver();
            int inodeId = resolver.resolve(ruta, session.getCurrentDirectoryInode(), session.user);

            if (session.fs.getInodeTable().readInode(inodeId).isDir()) {
                session.console.printError("less: '" + ruta + "' es un directorio");
                return;
            }

            // abrir el archivo en modo lectura antes de leerlo
            oft = session.fs.getOpenFileTable();
            slot = oft.open(inodeId, session.user.getUid(), session.getPid(), OpenFileEntry.MODE_READ);

            byte[] data = session.fs.readFile(session.user, inodeId);
            String content = new String(data, StandardCharsets.UTF_8);

            // el archivo sigue abierto mientras el paginador está en pantalla
            TextPager pager = new TextPager(session.console);
            pager.show(resolver.getLastName(ruta), content);

        } catch (Exception ex) {
            session.console.printError("less: " + ex.getMessage());
        } finally {
            
            if (oft != null && slot >= 0) {
                try {
                    oft.close(slot);
                } catch (Exception ex) {
                    session.console.printError("less: no se pudo cerrar el archivo: " + ex.getMessage());
                }
            }
        }
    }
}