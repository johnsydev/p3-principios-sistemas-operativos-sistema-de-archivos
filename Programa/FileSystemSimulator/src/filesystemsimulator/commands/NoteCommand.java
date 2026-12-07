package filesystemsimulator.commands;

import java.nio.charset.StandardCharsets;

import filesystemsimulator.fs.OpenFileTable;
import filesystemsimulator.fs.PathResolver;
import filesystemsimulator.fs.structs.DirEntry;
import filesystemsimulator.fs.structs.OpenFileEntry;
import filesystemsimulator.shell.Session;
import filesystemsimulator.ui.TextEditor;

public class NoteCommand implements Command {

    @Override
    public String getHelp() {
        return "Abre un archivo de texto para escribir notas. Si el archivo no existe, se crea uno nuevo.";
    }

    @Override
    public void execute(Session session, String[] args) {
        if (args.length != 1) {
            session.console.printError("Debe especificar el nombre del archivo. Uso: note <archivo>");
            return;
        }
        String ruta = args[0];

        OpenFileTable oft = null;
        int slot = -1;   

        try {
            // ocupamos el path real
            PathResolver resolver = session.fs.getPathResolver();
            int cwd = session.getCurrentDirectoryInode();

            // lo buscamos con carpeta donde va + nombre
            int parent = resolver.resolveParent(ruta, cwd, session.user);
            String name = resolver.getLastName(ruta);
            DirEntry entry = session.fs.getDirectoryManager().find(parent, name);

            int fileInode;
            if (entry == null) {
                fileInode = session.fs.createFile(session.user, cwd, ruta); // si no existe se crea vacio
            } else if (entry.isDir()) {
                session.console.printError("note: '" + ruta + "' es un directorio");
                return;
            } else {
                fileInode = entry.getInode();
            }

            // abrir el archivo en modo escritura antes de leerlo
            oft = session.fs.getOpenFileTable();
            slot = oft.open(fileInode, session.user.getUid(), session.getPid(), OpenFileEntry.MODE_WRITE);

            // leer el contenido del archivo
            byte[] data = session.fs.readFile(session.user, fileInode);
            String text = new String(data, StandardCharsets.UTF_8);

            // abrir el editor
            TextEditor editor = new TextEditor(session.console);
            String newText = editor.edit(text, name, false);

            // si el usuario guardó, escribir el contenido en el archivo
            if (newText != null) {
                session.fs.writeFile(session.user, fileInode, newText.getBytes(StandardCharsets.UTF_8));
                session.console.println("Archivo '" + name + "' guardado.");
            }
        } catch (Exception e) {
            session.console.printError("note: " + e.getMessage());
        } finally {
            // cerrar siempre, aunque el editor o la escritura hayan fallado
            if (oft != null && slot >= 0) {
                try {
                    oft.close(slot);
                } catch (Exception e) {
                    session.console.printError("note: no se pudo cerrar el archivo: " + e.getMessage());
                }
            }
        }
    }
}