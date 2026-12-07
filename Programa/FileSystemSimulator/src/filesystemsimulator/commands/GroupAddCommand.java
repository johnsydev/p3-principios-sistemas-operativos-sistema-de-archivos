package filesystemsimulator.commands;

import filesystemsimulator.fs.structs.Group;
import filesystemsimulator.shell.Session;
import filesystemsimulator.ui.Console.TextColor;

public class GroupAddCommand implements Command {

    @Override
    public String getHelp() {
        return "Agrega un nuevo grupo. Uso: groupadd <nombre>";
    }

    @Override
    public void execute(Session session, String[] args) {
        // solo root
        if (session.user.getUid() != 0) {
            session.console.printError("groupadd: permiso denegado");
            return;
        }

        // validar el nombre
        if (args.length != 1) {
            session.console.printError("groupadd: falta el nombre del grupo. Uso: groupadd <nombre>");
            return;
        }
        String name = args[0];
        if (name.length() > Group.LEN_NAME) {
            session.console.printError("groupadd: el nombre no puede tener mas de " + Group.LEN_NAME + " caracteres");
            return;
        }
        if (name.matches(".*\\s.*") || name.contains("/")) {
            session.console.printError("groupadd: el nombre no puede tener espacios ni '/'");
            return;
        }

        try {
            // que no exista
            if (session.fs.getGroupTable().findByName(name) != null) {
                session.console.printError("groupadd: el grupo '" + name + "' ya existe");
                return;
            }

            // crear el grupo con el menor gid libre y guardarlo
            short gid = session.fs.getGroupTable().nextGid();
            session.fs.getGroupTable().add(new Group(gid, Group.ACTIVE, name));

            session.console.println(session.console.getColoredText(
                    "Grupo '" + name + "' creado (gid " + gid + ").", TextColor.GREEN));
        } catch (Exception e) {
            session.console.printError("groupadd: " + e.getMessage());
        }
    }
}