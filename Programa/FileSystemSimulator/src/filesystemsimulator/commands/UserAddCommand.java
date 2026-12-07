package filesystemsimulator.commands;

import java.util.List;

import filesystemsimulator.fs.structs.Group;
import filesystemsimulator.fs.structs.User;
import filesystemsimulator.shell.Session;
import filesystemsimulator.ui.ArrowMenu;
import filesystemsimulator.ui.Console.TextColor;

public class UserAddCommand implements Command {

    private static final int MIN_PASSWORD_LENGTH = 6;

    @Override
    public String getHelp() {
        return "Agrega un nuevo usuario. Uso: useradd <username>";
    }

    @Override
    public void execute(Session session, String[] args) {
        // solo root
        if (session.user.getUid() != 0) {
            session.console.printError("useradd: permiso denegado");
            return;
        }

        // validar el nombre
        if (args.length != 1) {
            session.console.printError("useradd: falta el nombre de usuario. Uso: useradd <username>");
            return;
        }
        String username = args[0];
        if (username.length() > User.LEN_USERNAME) {
            session.console.printError("useradd: el nombre no puede tener mas de " + User.LEN_USERNAME + " caracteres");
            return;
        }
        if (username.matches(".*\\s.*") || username.contains("/")) {
            session.console.printError("useradd: el nombre no puede tener espacios ni '/'");
            return;
        }

        try {
            if (session.fs.getUserTable().findByName(username) != null) {
                session.console.printError("useradd: el usuario '" + username + "' ya existe");
                return;
            }

            // la tabla debe tener espacio antes de crear el HOME
            if (session.fs.getUserTable().list().size() >= session.fs.getSuperblock().getMaxUsers()) {
                session.console.printError("useradd: no hay espacio en la tabla de usuarios");
                return;
            }

            // nombre completo
            String fullName = session.console.readLine("Nombre completo: ").trim();
            if (fullName.length() > User.LEN_FULL_NAME) {
                session.console.printError("useradd: el nombre completo no puede tener mas de " + User.LEN_FULL_NAME + " caracteres");
                return;
            }

            // contraseña dos veces 
            String password;
            while (true) {
                password = session.console.readPassword("Contraseña (minimo " + MIN_PASSWORD_LENGTH + " caracteres): ");
                if (password == null) {   // Ctrl+C / Ctrl+D
                    session.console.printError("useradd: operacion cancelada");
                    return;
                }
                if (password.length() < MIN_PASSWORD_LENGTH || password.length() > User.LEN_PASSWORD) {
                    session.console.printError("La contraseña debe tener entre " + MIN_PASSWORD_LENGTH
                            + " y " + User.LEN_PASSWORD + " caracteres.");
                    continue;
                }
                String confirm = session.console.readPassword("Confirme la contraseña: ");
                if (confirm == null) {
                    session.console.printError("useradd: operacion cancelada");
                    return;
                }
                if (!password.equals(confirm)) {
                    session.console.printError("Las contraseñas no coinciden. Intente de nuevo.");
                    continue;
                }
                break;
            }

            // elegir el grupo con el menú
            List<Group> groups = session.fs.getGroupTable().list();
            String[] options = new String[groups.size()];
            for (int i = 0; i < groups.size(); i++) {
                options[i] = groups.get(i).getName();
            }
            int selected = new ArrowMenu(session.console).displayMenu("Seleccione el grupo principal:", options);
            if (selected == -1) {
                session.console.printError("useradd: operacion cancelada");
                return;
            }
            Group group = groups.get(selected);

            
            short uid = session.fs.getUserTable().nextUid();
            User nuevo = new User(uid, group.getGid(), User.ACTIVE, username, fullName, password, 0);
            nuevo.setHomeInode(session.fs.createHome(nuevo));
            session.fs.getUserTable().add(nuevo);

            session.console.println(session.console.getColoredText(
                    "Usuario '" + username + "' creado (uid " + uid + ", grupo " + group.getName() + ").", TextColor.GREEN));
        } catch (Exception e) {
            session.console.printError("useradd: " + e.getMessage());
        }
    }
}