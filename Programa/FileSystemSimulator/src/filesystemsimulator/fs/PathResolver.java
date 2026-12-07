package filesystemsimulator.fs;

import filesystemsimulator.fs.structs.DirEntry;
import filesystemsimulator.fs.structs.Inode;
import filesystemsimulator.fs.structs.Superblock;
import filesystemsimulator.fs.structs.User;
import filesystemsimulator.security.Permissions;
import java.util.ArrayList;

public class PathResolver {
    
    private static final int USER_DIR_INODE = 2;

    private DirectoryManager directoryManager;
    private InodeTable inodeTable;
    
    public PathResolver(DirectoryManager dirs, InodeTable inodes) {
        this.directoryManager = dirs;
        this.inodeTable = inodes;
    }

    // / y /user son de paso para todos 
    public boolean isPublicDir(int inodeId) {
        return inodeId == Superblock.getRootInode() || inodeId == USER_DIR_INODE;
    }

    // Resuelve la ruta revisando que el usuario pueda entrar (x) a cada directorio del camino.
    public int resolve(String path, int currentInodeId, User u) throws Exception {
        return walk(path, currentInodeId, u);
    }

    // Sin revisión de permisos: para whereis, que debe encontrar archivos aunque no sean del usuario.
    public int resolveAsRoot(String path, int currentInodeId) throws Exception {
        return walk(path, currentInodeId, null);
    }

    // u == null significa "sin revisión de permisos"
    private int walk(String path, int currentInodeId, User u) throws Exception {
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
                continue; 
            }

            // solo se puede buscar adentro de una carpeta
            Inode inode = inodeTable.readInode(current);
            if (!inode.isDir()) {
                throw new FsException("No es un directorio: " + part);
            }

            // para buscar adentro hace falta x, salvo en / y /user, que son de paso
            if (u != null && !isPublicDir(current) && !Permissions.canExec(u, inode)) {
                throw new FsException("Permiso denegado");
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

    public int resolveParent(String path, int currentInodeId, User u) throws Exception {
        return walk(parentPathOf(path), currentInodeId, u);
    }

    public int resolveParentAsRoot(String path, int currentInodeId) throws Exception {
        return walk(parentPathOf(path), currentInodeId, null);
    }

    // ruta de la carpeta que contiene el último pedazo
    private String parentPathOf(String path) {
        // quita / del final
        while (path.endsWith("/") && path.length() > 1) {
            path = path.substring(0, path.length() - 1);
        }

        int lastSlash = path.lastIndexOf("/");

        if (lastSlash == -1) {
            return "";                           // padre es carpeta actual
        } else if (lastSlash == 0) {
            return "/";                          // padre es la raiz
        } else {
            return path.substring(0, lastSlash); // sube un nivel
        }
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