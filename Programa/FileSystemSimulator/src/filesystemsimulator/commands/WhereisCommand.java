package filesystemsimulator.commands;

import java.util.List;

import filesystemsimulator.fs.structs.DirEntry;
import filesystemsimulator.fs.structs.Superblock;
import filesystemsimulator.shell.Session;

public class WhereisCommand implements Command {

    @Override
    public String getHelp() {
        return "Busca un archivo o directorio por nombre desde la raiz. Uso: whereis <nombre>";
    }

    @Override
    public void execute(Session session, String[] args) {
        if (args.length != 1) {
            session.console.printError("whereis: falta el nombre. Uso: whereis <nombre>");
            return;
        }
        String name = args[0];

        try {
            // se recorre desde / usando directoryManager.list directo: no pasa por listDir ni por canExec
            int found = search(session, Superblock.getRootInode(), "/", name);
            if (found == 0) {
                session.console.printError("whereis: " + name + ": no se encontro");
            }
        } catch (Exception e) {
            session.console.printError("whereis: " + e.getMessage());
        }
    }

    // Recorre el directorio y sus subdirectorios. Cada vez que una entrada tiene ese nombre,
    // imprime la ruta del directorio donde esta. Devuelve cuantas encontro.
    private int search(Session session, int dirInode, String dirPath, String name) throws Exception {
        int found = 0;
        List<DirEntry> entries = session.fs.getDirectoryManager().list(dirInode);

        for (DirEntry entry : entries) {
            String entryName = entry.getName();
            if (entryName.equals(".") || entryName.equals("..")) {
                continue; // no se entra a si misma ni al padre
            }

            if (entryName.equals(name)) {
                session.console.println(dirPath);
                found++;
            }

            if (entry.isDir()) {
                String childPath = dirPath.equals("/") ? "/" + entryName : dirPath + "/" + entryName;
                found += search(session, entry.getInode(), childPath, name);
            }
        }
        return found;
    }
}