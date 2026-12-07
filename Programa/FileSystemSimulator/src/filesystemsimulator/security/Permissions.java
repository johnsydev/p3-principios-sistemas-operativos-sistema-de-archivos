package filesystemsimulator.security;

import filesystemsimulator.fs.FsException;
import filesystemsimulator.fs.structs.Inode;
import filesystemsimulator.fs.structs.User;

public class Permissions {

    public static final int READ = 4;
    public static final int WRITE = 2;
    public static final int EXEC = 1;

    // Bits que le tocan a este usuario sobre este inodo
    private static int bitsFor(User u, Inode i) {
        int perms = i.getPermissions() & 0xFF;
        if (u.getUid() == i.getUid()) {
            return (perms >> 4) & 0x0F;
        } else if (u.getGid() == i.getGid()) {
            return perms & 0x0F;
        } else {
            return 0;
        }
    }

    public static boolean canRead(User u, Inode i) {
        if (u.getUid() == 0) return true;   // root puede todo
        return (bitsFor(u, i) & READ) != 0;
    }

    public static boolean canWrite(User u, Inode i) {
        if (u.getUid() == 0) return true;
        return (bitsFor(u, i) & WRITE) != 0;
    }

    public static boolean canExec(User u, Inode i) {
        if (u.getUid() == 0) return true;
        return (bitsFor(u, i) & EXEC) != 0;
    }

   
    public static int parse(String mode) throws FsException {
        if (mode == null || mode.length() != 2) {
            throw new FsException("Modo inválido");
        }
        int high = mode.charAt(0) - '0';
        int low = mode.charAt(1) - '0';
        if (high < 0 || high > 7 || low < 0 || low > 7) {
            throw new FsException("Modo inválido");
        }
        return (high << 4) | low;
    }

    
    public static String toText(int permissions) {
        return nibbleToText((permissions >> 4) & 0x0F) + nibbleToText(permissions & 0x0F);
    }

    // 6 -> "rw-", 4 -> "r--", 7 -> "rwx"
    private static String nibbleToText(int bits) {
        return "" + ((bits & READ) != 0 ? 'r' : '-')
                  + ((bits & WRITE) != 0 ? 'w' : '-')
                  + ((bits & EXEC) != 0 ? 'x' : '-');
    }
}