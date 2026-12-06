package filesystemsimulator.fs;

import filesystemsimulator.fs.structs.DirEntry;
import filesystemsimulator.fs.structs.Inode;
import filesystemsimulator.fs.structs.Superblock;

import java.util.ArrayList;

public class PathResolver {
    private DirectoryManager directoryManager;
    private InodeTable inodeTable;
    
    public PathResolver(DirectoryManager dirs, InodeTable inodes) {
        this.directoryManager = dirs;
        this.inodeTable = inodes;
    }

    public int resolve(String path, int currentInodeId) throws Exception {
        boolean isFromTop = path.startsWith("/");
        String[] parts = path.split("/");

        int current;
        if (isFromTop) {
            current = Superblock.getRootInode(); // 1
        } else {
            current = currentInodeId;
        }

        // recorrer la ruta pedazo por pedazo
        for (String part : parts) {
            if (part.isEmpty() || part.equals(".")) {
                continue; // "/user//ccampos" o "./docs"
            }

            // solo se puede buscar adentro de una carpeta
            Inode inode = inodeTable.readInode(current);
            if (!inode.isDir()) {
                throw new FsException("No es un directorio: " + part);
            }

            // buscar el nombre en la lista de esa carpeta
            DirEntry dirEntry = directoryManager.find(current, part);
            if (dirEntry == null) {
                throw new FsException("No existe el archivo o directorio: " + path);
            }

            current = dirEntry.getInode(); // avanzar
        }

        return current;
    }

    public int resolveParent(String path, int currentInodeId) throws Exception {
        // quita / del final
        while (path.endsWith("/") && path.length() > 1) {
            path = path.substring(0, path.length() - 1);
        }

        int lastSlash = path.lastIndexOf("/");

        String parentPath;
        if (lastSlash == -1) {
            parentPath = ""; // padre es carpeta actual
        } else if (lastSlash == 0) {
            parentPath = "/"; // padre es la raiz
        } else {
            parentPath = path.substring(0, lastSlash); // sube un nivel
        }

        return resolve(parentPath, currentInodeId);
    }

    // obtiene el ultimo nombre de la carpeta
    public String getLastName(String path) throws FsException {
        while (path.endsWith("/") && path.length() > 1) {
            path = path.substring(0, path.length() - 1);
        }

        int lastSlash = path.lastIndexOf("/");
        String name = path.substring(lastSlash+1);

        validateName(name);
        return name;
    }

    public static String normalize(String path, String cwdPath) {
        // si es relativa, se pega a donde esta parado
        if (!path.startsWith("/")) {
            path = cwdPath + "/" + path;
        }

        ArrayList<String> folders = new ArrayList<>();
        for (String part : path.split("/")) {
            if (part.equals("..")) {
                if (!folders.isEmpty()) folders.remove(folders.size() - 1); // subir
            } else if (!part.isEmpty() && !part.equals(".")) {
                folders.add(part);  // entrar
            }
        }

        return "/" + String.join("/", folders);
    }

    private void validateName(String name) throws FsException {
        if (name.isEmpty()) {
            throw new FsException("El nombre no puede estar vacio");
        }
        if (name.equals(".") || name.equals("..")) {
            throw new FsException("Nombre no permitido: " + name);
        }
        if (name.length() > 27) {
            throw new FsException("El nombre no puede tener mas de 27 caracteres");
        }
    }
}
