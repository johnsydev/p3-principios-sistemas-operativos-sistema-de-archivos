package filesystemsimulator.commands;

import java.util.List;

import filesystemsimulator.fs.PathResolver;
import filesystemsimulator.fs.structs.DirEntry;
import filesystemsimulator.shell.Session;
import filesystemsimulator.ui.Console.TextColor;

public class LsCommand implements Command {

    @Override
    public String getHelp() {
        return "Muestra el contenido de un directorio.";
    }

    @Override
    public void execute(Session session, String[] args) {
        boolean recursive = false;
        String path = null;
        for (String arg : args) {
            if (arg.equals("-R")) {
                recursive = true;
            } else if (path == null) {
                path = arg;
            } else {
                session.console.printError("Demasiados argumentos");
                return;
            }
        }

        int dirInode = session.getCurrentDirectoryInode();
        String dirPath = session.getCurrentDirectoryPath();
        List<DirEntry> entries;
        try {
            if (path != null) {
                dirInode = session.fs.getPathResolver().resolve(path, dirInode);
                dirPath = PathResolver.normalize(path, dirPath); // solo para el titulo del -R
            }
            entries = session.fs.getDirectoryManager().list(dirInode);
        } catch (Exception e) {
            session.console.printError(e.getMessage());
            return;
        }

        if (recursive) {
            session.console.println(session.console.getColoredText(dirPath, TextColor.CYAN));
            printTree(session, dirInode, "");
            return;
        }

        // si no es recursivo: uno por linea:
        entries = getFilteredOrderedEntries(entries);
        for (DirEntry entry : entries) {
            if (entry.isDir()) {
                session.console.println(session.console.getColoredText(entry.getName(), TextColor.CYAN));
            } else {
                session.console.println(entry.getName());
            }
        }
    }

    private List<DirEntry> getFilteredOrderedEntries(List<DirEntry> entries) {
        // excluir "." y ".."
        entries.removeIf(entry -> entry.getName().equals("."));
        entries.removeIf(entry -> entry.getName().equals(".."));

        // ordenar carpetas primero, luego archivos, ambos alfabeticamente
        entries.sort((a, b) -> {
            if (a.isDir() && !b.isDir()) {
                return -1;
            } else if (!a.isDir() && b.isDir()) {
                return 1;
            } else {
                return a.getName().compareToIgnoreCase(b.getName());
            }
        });

        return entries;
    }

    private void printTree(Session session, int dirInodeId, String prefix) {
        try {
            List<DirEntry> entries = session.fs.getDirectoryManager().list(dirInodeId);
            entries = getFilteredOrderedEntries(entries);

            for (int i = 0; i < entries.size(); i++) {
                DirEntry entry = entries.get(i);
                boolean isLast = false;
                if (i == entries.size() - 1) {
                    isLast = true;
                }

                // el ultimo de la carpeta cierra la rama
                String line;
                if (isLast) {
                    line = "└───";
                } else {
                    line = "├───";
                }

                if (entry.isDir()) {
                    session.console.println(prefix + line + session.console.getColoredText(entry.getName(), TextColor.CYAN));

                    // si esta carpeta no es la ultima, la linea sigue bajando
                    String childPrefix;
                    if (isLast) {
                        childPrefix = prefix + "    ";
                    } else {
                        childPrefix = prefix + "│   ";
                    }
                    printTree(session, entry.getInode(), childPrefix); // recursión con el inodo de la carpeta
                } else {
                    session.console.println(prefix + line + entry.getName());
                }
            }
        } catch (Exception e) {
            session.console.printError("No se puede listar el directorio: " + e.getMessage());
        }
    }
}