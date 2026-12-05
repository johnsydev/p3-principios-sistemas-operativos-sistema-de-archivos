package filesystemsimulator.security;

import java.util.ArrayList;
import java.util.List;

import filesystemsimulator.disk.Disk;
import filesystemsimulator.fs.FsException;
import filesystemsimulator.fs.structs.Superblock;
import filesystemsimulator.fs.structs.User;

public class UserTable {

    private final Disk disk;
    private final Superblock superblock;

    public UserTable(Disk disk, Superblock superblock) {
        this.disk = disk;
        this.superblock = superblock;
    }

    // Bloque donde está el usuario i: usersStart + (i × 128) / blockSize
    public int blockOf(int i) {
        return superblock.getUsersStartBlock()
                + (int) (((long) i * User.SIZE) / superblock.getBlockSize());
    }

    // Posición dentro de ese bloque: (i × 128) % blockSize
    public int offsetOf(int i) {
        return (int) (((long) i * User.SIZE) % superblock.getBlockSize());
    }

    public User readSlot(int i) throws Exception {
        byte[] block = disk.readBlock(blockOf(i));
        int offset = offsetOf(i);
        if (!User.isActiveAt(block, offset)) {
            return null;
        }
        return User.fromBytes(block, offset);
    }

    public void writeSlot(int i, User user) throws Exception {
        int blockNumber = blockOf(i);
        byte[] block = disk.readBlock(blockNumber);                      // leer el bloque completo
        System.arraycopy(user.toBytes(), 0, block, offsetOf(i), User.SIZE); // copiar el usuario en su offset
        disk.writeBlock(blockNumber, block);                             // escribir el bloque completo
    }

    public List<User> list() throws Exception {
        List<User> users = new ArrayList<>();
        for (int i = 0; i < superblock.getMaxUsers(); i++) {
            User user = readSlot(i);
            if (user != null) {
                users.add(user);
            }
        }
        return users;
    }

    // Usuario con ese username, o null si no existe.
    public User findByName(String username) throws Exception {
        for (User user : list()) {
            if (user.getUsername().equals(username)) {
                return user;
            }
        }
        return null;
    }

    // Usuario con ese uid, o null si no existe.
    public User findByUid(short uid) throws Exception {
        for (User user : list()) {
            if (user.getUid() == uid) {
                return user;
            }
        }
        return null;
    }

    // Guarda el usuario en el primer slot inactivo. Devuelve el slot usado.
    public int add(User user) throws Exception {
        for (int i = 0; i < superblock.getMaxUsers(); i++) {
            if (readSlot(i) == null) {
                writeSlot(i, user);
                return i;
            }
        }
        throw new FsException("No hay espacio en la tabla de usuarios");
    }

    // Reemplaza al usuario que tenga el mismo uid.
    public void update(User user) throws Exception {
        for (int i = 0; i < superblock.getMaxUsers(); i++) {
            User current = readSlot(i);
            if (current != null && current.getUid() == user.getUid()) {
                writeSlot(i, user);
                return;
            }
        }
        throw new FsException("No existe el usuario con uid " + user.getUid());
    }

    // Menor uid que no esté en uso (root = 0 ya existe después de formatear).
    public short nextUid() throws Exception {
        List<User> users = list();
        for (short uid = 0; uid < superblock.getMaxUsers(); uid++) {
            boolean used = false;
            for (User user : users) {
                if (user.getUid() == uid) {
                    used = true;
                    break;
                }
            }
            if (!used) {
                return uid;
            }
        }
        throw new FsException("No hay uids disponibles");
    }
}