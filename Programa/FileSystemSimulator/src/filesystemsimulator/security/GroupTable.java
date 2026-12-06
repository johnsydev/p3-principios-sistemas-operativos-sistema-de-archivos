package filesystemsimulator.security;

import filesystemsimulator.disk.Disk;
import filesystemsimulator.fs.FsException;
import filesystemsimulator.fs.structs.Group;
import filesystemsimulator.fs.structs.Superblock;
import java.util.ArrayList;
import java.util.List;

public class GroupTable {

    private final Disk disk;
    private final Superblock superblock;

    public GroupTable(Disk disk, Superblock superblock) {
        this.disk = disk;
        this.superblock = superblock;
    }

    // Bloque donde está el grupo i: groupsStart + (i × 32) / blockSize
    public int blockOf(int i) {
        return superblock.getGroupsStartBlock()
                + (int) (((long) i * Group.SIZE) / superblock.getBlockSize());
    }

    // Posición dentro de ese bloque: (i × 32) % blockSize
    public int offsetOf(int i) {
        return (int) (((long) i * Group.SIZE) % superblock.getBlockSize());
    }

    // Lee el grupo i. Devuelve null si el espacio está vacío (activo = 0).
    public Group readSlot(int i) throws Exception {
        byte[] block = disk.readBlock(blockOf(i));
        int offset = offsetOf(i);
        if (!Group.isActiveAt(block, offset)) {
            return null;
        }
        return Group.fromBytes(block, offset);
    }

    // Leer-modificar-escribir: no borra a los otros grupos del mismo bloque.
    public void writeSlot(int i, Group group) throws Exception {
        int blockNumber = blockOf(i);
        byte[] block = disk.readBlock(blockNumber);                          // leer el bloque completo
        System.arraycopy(group.toBytes(), 0, block, offsetOf(i), Group.SIZE); // copiar el grupo en su offset
        disk.writeBlock(blockNumber, block);                                 // escribir el bloque completo
    }

    // Todos los grupos activos, en orden de slot.
    public List<Group> list() throws Exception {
        List<Group> groups = new ArrayList<>();
        for (int i = 0; i < superblock.getMaxGroups(); i++) {
            Group group = readSlot(i);
            if (group != null) {
                groups.add(group);
            }
        }
        return groups;
    }

    // Grupo con ese nombre, o null si no existe.
    public Group findByName(String name) throws Exception {
        for (Group group : list()) {
            if (group.getName().equals(name)) {
                return group;
            }
        }
        return null;
    }

    // Grupo con ese gid, o null si no existe.
    public Group findByGid(short gid) throws Exception {
        for (Group group : list()) {
            if (group.getGid() == gid) {
                return group;
            }
        }
        return null;
    }

    // Guarda el grupo en el primer slot inactivo. Devuelve el slot usado.
    public int add(Group group) throws Exception {
        for (int i = 0; i < superblock.getMaxGroups(); i++) {
            if (readSlot(i) == null) {
                writeSlot(i, group);
                return i;
            }
        }
        throw new FsException("No hay espacio en la tabla de grupos");
    }

    // Reemplaza al grupo que tenga el mismo gid.
    public void update(Group group) throws Exception {
        for (int i = 0; i < superblock.getMaxGroups(); i++) {
            Group current = readSlot(i);
            if (current != null && current.getGid() == group.getGid()) {
                writeSlot(i, group);
                return;
            }
        }
        throw new FsException("No existe el grupo con gid " + group.getGid());
    }

    // Menor gid que no esté en uso (root = 0 ya existe después de formatear).
    public short nextGid() throws Exception {
        List<Group> groups = list();
        for (short gid = 0; gid < superblock.getMaxGroups(); gid++) {
            boolean used = false;
            for (Group group : groups) {
                if (group.getGid() == gid) {
                    used = true;
                    break;
                }
            }
            if (!used) {
                return gid;
            }
        }
        throw new FsException("No hay gids disponibles");
    }
}