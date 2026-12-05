package filesystemsimulator.security;

import filesystemsimulator.fs.structs.User;

public class Authenticator {
    private UserTable userTable;

    public Authenticator(UserTable userTable) {
        this.userTable = userTable;
    }

    // devuelve el usuario si el nombre y la contraseña son correctos, o null si no
    public User authenticate(String username, String password) throws Exception {
        User user = userTable.findByName(username);

        if (user == null || !user.isActive()) {
            return null;
        }
        if (!user.getPassword().equals(password)) {
            return null;
        }
        return user;
    }
}
