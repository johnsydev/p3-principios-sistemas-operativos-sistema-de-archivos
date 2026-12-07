package filesystemsimulator.commands;

import filesystemsimulator.fs.structs.User;
import filesystemsimulator.shell.Session;
import filesystemsimulator.ui.Console.TextColor;

public class PasswdCommand implements Command {

    private static final int MIN_PASSWORD_LENGTH = 6;

    @Override
    public String getHelp() {
        return "Cambia la contraseña de un usuario. Uso: passwd [usuario]";
    }

    @Override
    public void execute(Session session, String[] args) {
        if (args.length > 1) {
            session.console.printError("passwd: demasiados argumentos. Uso: passwd [usuario]");
            return;
        }

        boolean isRoot = session.user.getUid() == 0;

        try {
            // sin argumento: el usuario actual
            //con argumento: otro usuario, solo si es root
            User target;
            if (args.length == 0) {
                target = session.fs.getUserTable().findByUid(session.user.getUid());
            } else {
                if (!isRoot && !args[0].equals(session.user.getUsername().trim())) {
                    session.console.printError("passwd: permiso denegado");
                    return;
                }
                target = session.fs.getUserTable().findByName(args[0]);
                if (target == null) {
                    session.console.printError("passwd: el usuario '" + args[0] + "' no existe");
                    return;
                }
            }
            if (target == null) {
                session.console.printError("passwd: no se encontro al usuario");
                return;
            }

            // si no es root, pedir primero la contraseña actual
            if (!isRoot) {
                String current = session.console.readPassword("Contraseña actual: ");
                if (current == null || !current.equals(target.getPassword())) {
                    session.console.printError("passwd: La contraseña actual es incorrecta");
                    return;
                }
            }

            // contraseña nueva y su confirmación
            String newPassword = session.console.readPassword("Nueva contraseña: ");
            if (newPassword == null) {
                session.console.printError("passwd: operacion cancelada");
                return;
            }
            if (newPassword.length() < MIN_PASSWORD_LENGTH || newPassword.length() > User.LEN_PASSWORD) {
                session.console.printError("passwd: La contraseña debe tener entre "
                        + MIN_PASSWORD_LENGTH + " y " + User.LEN_PASSWORD + " caracteres");
                return;
            }
            String confirm = session.console.readPassword("Confirme la nueva contraseña: ");
            if (confirm == null) {
                session.console.printError("passwd: operacion cancelada");
                return;
            }
            if (!newPassword.equals(confirm)) {
                session.console.printError("passwd: Las contraseñas no coinciden");
                return;
            }

            
            target.setPassword(newPassword);
            session.fs.getUserTable().update(target);

            
            if (target.getUid() == session.user.getUid()) {
                session.user.setPassword(newPassword);
            }

            session.console.println(session.console.getColoredText(
                    "passwd: contraseña actualizada correctamente", TextColor.GREEN));
        } catch (Exception e) {
            session.console.printError("passwd:" + e.getMessage());
        }
    }
}