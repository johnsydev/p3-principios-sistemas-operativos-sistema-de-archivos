package filesystemsimulator.commands;

import filesystemsimulator.fs.structs.User;
import filesystemsimulator.shell.Session;
import filesystemsimulator.ui.Console.TextColor;

public class SuCommand implements Command {

    @Override
    public String getHelp() {
        return "Cambia de usuario. Sin argumento va a root. Uso: su [usuario]";
    }

    @Override
    public void execute(Session session, String[] args) {
        if (args.length > 1) {
            session.console.printError("su: demasiados argumentos. Uso: su [usuario]");
            return;
        }

        try {
            // a. sin argumento: root; con argumento: ese usuario (si no existe, error)
            String targetName = (args.length == 0) ? "root" : args[0];
            User target = session.fs.getUserTable().findByName(targetName);
            if (target == null) {
                session.console.printError("su: el usuario '" + targetName + "' no existe");
                return;
            }

            // b. pedir la contraseña del destino
            String password = session.console.readPassword("Contraseña: ");
            if (password == null) {   // Ctrl+C / Ctrl+D
                session.console.printError("su: operacion cancelada");
                return;
            }

            // c. si coincide, cambiar de usuario; el directorio actual se mantiene
            if (!password.equals(target.getPassword())) {
                session.console.printError("su: autenticacion fallida");
                return;
            }
            session.user = target;
        } catch (Exception e) {
            session.console.printError("su: " + e.getMessage());
        }
    }
}