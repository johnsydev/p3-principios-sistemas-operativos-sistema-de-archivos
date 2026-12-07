package filesystemsimulator.commands;

import filesystemsimulator.fs.structs.DirEntry;
import filesystemsimulator.shell.Session;

public class RmCommand implements Command {

    @Override
    public String getHelp() {
        return "Elimina un archivo o directorio vacío (con -R borra carpetas con contenido).";
    }

    @Override
    public void execute(Session session, String[] args) {
        if (args.length < 1) {
            session.console.printError("Faltan argumentos para rm. Uso: rm <archivo o carpeta>");
            return;
        }

        if (args.length > 2) {
            session.console.printError("Demasiados argumentos para rm. Uso: rm <archivo o carpeta>");
            return;
        }

        boolean recursive = false;
        String path = args[0];
        if (args.length == 2) {
            if (!args[0].equals("-R")) {
                session.console.printError("Opción no válida para rm. Uso: rm [-R] <archivo o carpeta>");
                return;
            }
            recursive = true;
            path = args[1];
        }

        if (path.contains("*") || path.contains("?")) {
            removePattern(session, path, recursive);
        } else {
            removeOne(session, path, recursive);
        }
    }

    private void removeOne(Session session, String path, boolean recursive) {
        try {
            session.fs.remove(session.user, session.getCurrentDirectoryInode(), path, recursive);
        } catch (Exception e) {
            session.console.printError("rm: " + path + ": " + e.getMessage());
        }
    }

    // "docs/*.txt" se busca en docs todo lo que termine en .txt
    private void removePattern(Session session, String path, boolean recursive) {
        int lastSlash = path.lastIndexOf("/");
        String directoryPart = path.substring(0, lastSlash + 1); // "docs/", "/" o "" (la carpeta actual)
        String pattern = path.substring(lastSlash + 1);    // "*.txt"
        String regex = toRegex(pattern);

        try {
            int dir = session.fs.getPathResolver().resolve(directoryPart, session.getCurrentDirectoryInode(), session.user);

            boolean found = false;
            for (DirEntry entry : session.fs.listDir(session.user, dir)) {
                String name = entry.getName();
                if (name.equals(".") || name.equals("..")) {
                    continue;
                }
                if (name.matches(regex)) {
                    found = true;
                    removeOne(session, directoryPart + name, recursive);
                }
            }

            if (!found) {
                session.console.printError("rm: no se encontro nada con '" + path + "'");
            }
        } catch (Exception e) {
            session.console.printError("rm: " + path + ": " + e.getMessage());
        }
    }

    // convierte a regexp
    private String toRegex(String pattern) {
        StringBuilder regex = new StringBuilder();
        for (char c : pattern.toCharArray()) {
            if (c == '*') {
                regex.append(".*"); // cualquier cosa
            } else if (c == '?') {
                regex.append("."); // un solo caracter
            } else if (Character.isLetterOrDigit(c)) {
                regex.append(c); // letras y numeros van igual
            } else {
                regex.append("\\").append(c); // el resto se escapa para que sea literal
            }
        }
        return regex.toString();
    }
}