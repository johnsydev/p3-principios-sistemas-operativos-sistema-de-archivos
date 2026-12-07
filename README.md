
r# File System Simulator

## Información del proyecto

**Estudiantes:**

2024178835 - Johnsy Steven López Aguilar  
2023344598 - Sergio Montoya Badilla

**Curso:** Principios de Sistemas Operativos

**Proyecto:** Proyecto #3 - Sistema de Archivos

**Estado del proyecto:** Completo (Excelente)

---

## Descripción

Simulador de un sistema de archivos tipo UNIX que se usa desde una consola con comandos similares a los de Linux. Todo el sistema vive dentro de un único archivo `.fs`, que representa el disco y se guarda en hexadecimal, una línea por bloque. Dentro del disco se encuentran el MBR, el superbloque, el bitmap de bloques libres, las tablas de usuarios, grupos y archivos abiertos, la tabla de inodos y los bloques de datos.

---

## Objetivo

Aplicar los conceptos de gestión de archivos vistos en el curso (bloques, inodos o FCB, directorios, estrategias de asignación, espacio libre y protección) construyendo un sistema de archivos funcional cuyas estructuras internas se guardan y se leen realmente desde el disco simulado.

---

## Objetivos alcanzados y no alcanzados

### Alcanzados

- Creación (`format`) y apertura de discos `.fs` con MBR, superbloque y validación al montar.
- Bitmap de bloques libres y tabla de inodos guardados en el disco.
- Las tres estrategias de asignación: secuencial (contigua), lista (enlazada) e índice (indexada).
- Árbol de directorios con rutas absolutas y relativas.
- Usuarios y grupos con login, permisos de dueño y grupo, y el usuario root.
- Comandos: `mkdir`, `cd`, `pwd`, `ls` (`-R`), `touch`, `note`, `cat`, `less`, `rm` (comodines y `-R`), `ln`, `chmod`, `chown` (`-R`), `chgrp` (`-R`), `whoami`, `viewBlock`, `viewSB`, `viewMap`. (completar)
- Tabla de archivos abiertos en el disco.

### No alcanzados

- Teníamos pensado realizar un visor con interfaz gráfica pero por limitaciones en tiempo no fue posible.

---

# Manual de Ejecución y Usuario

## Requisitos previos

- **Java 21 o superior.**
- **Windows**, usando la consola `cmd` o PowerShell.
- La librería **JLine 4.7.1** ya viene incluida en `Programa/FileSystemSimulator/lib`, no hay que instalar nada más.

---

## Descargar el proyecto

```bash
git clone https://github.com/johnsydev/p3-principios-sistemas-operativos-sistema-de-archivos.git
cd p3-principios-sistemas-operativos-sistema-de-archivos
```

---

## Compilar y ejecutar

Los scripts están en la carpeta raíz del repositorio.

```bash
./compilar.bat
./ejecutar.bat
```

`compilar.bat` compila todo lo que está en `src` y deja las clases en `build/classes`. `ejecutar.bat` cambia la consola a UTF-8 y arranca el simulador.

Para abrir un disco que ya existe, se pasa su nombre:

```bash
./ejecutar.bat disco.fs
```

> El simulador debe ejecutarse en `cmd` o PowerShell. La consola integrada de NetBeans no soporta el manejo de teclas de JLine (flechas, editor `note`, `less`), por lo que NetBeans solo se recomienda para editar el código.

---

# Guía de uso

## 1. Crear un disco

Si se ejecuta sin indicar un disco, el programa pide los datos del disco nuevo con menús de flechas: nombre, tamaño del disco, tamaño de bloque y estrategia de asignación. Después se define la contraseña de root y se entra directamente como root.

## 2. Abrir un disco existente

Con `./ejecutar.bat disco.fs`, el programa valida el disco y pide usuario y contraseña (3 intentos).

## 3. Comandos

El comando `help` muestra la lista completa. Algunos ejemplos:

```text
mkdir docs              crea una carpeta
cd docs                 entra a la carpeta
touch notas.txt         crea un archivo vacío
note notas.txt          abre el editor (Ctrl+X para salir)
cat notas.txt           muestra el contenido
ls -R                   muestra el árbol completo
chmod 64 notas.txt      dueño lee y escribe, grupo solo lee
rm -R docs              borra la carpeta con todo su contenido
viewMap                 muestra los bloques libres y ocupados
```

---

# Arquitectura del sistema

El proyecto está organizado en paquetes según su responsabilidad.

## Estructura de archivos

```text
p3-principios-sistemas-operativos-sistema-de-archivos/
├── compilar.bat
├── ejecutar.bat
├── README.md
├── Ejemplo/
│   └── disk1.fs
└── Programa/
    └── FileSystemSimulator/
        ├── lib/                  (JLine)
        └── src/
            ├── myFileSystem.java (punto de entrada)
            └── filesystemsimulator/
                ├── commands/     (un archivo por comando)
                ├── disk/         (lectura y escritura de bloques)
                ├── fs/           (sistema de archivos)
                │   ├── allocation/  (estrategias de asignación)
                │   └── structs/     (MBR, superbloque, inodo, entradas...)
                ├── security/     (usuarios, grupos, permisos, login)
                ├── shell/        (consola de comandos y sesión)
                ├── ui/           (consola, menús, editor, paginador)
                └── utils/
```

## Funcionalidades de cada componente

| Componente | Responsabilidad |
| --- | --- |
| `disk` | Lee y escribe bloques completos en el archivo `.fs` (en hexadecimal). |
| `fs` | Formatea, monta y ofrece las operaciones del sistema de archivos (crear, leer, escribir, borrar, mover, enlazar). |
| `fs/allocation` | Las tres estrategias de asignación de bloques. |
| `fs/structs` | Cómo se guarda cada estructura en bytes (MBR, superbloque, inodo, entrada de directorio). |
| `security` | Tablas de usuarios y grupos, autenticación y revisión de permisos. |
| `shell` | Lee los comandos, los separa en argumentos y llama al comando correspondiente. |
| `commands` | La lógica de cada comando. |
| `ui` | Colores, menús con flechas, editor de texto y paginador. |

---

# Funcionamiento interno

Distribución del disco (ejemplo con 256 KB y bloques de 512 bytes):

| Bloques | Contenido |
| --- | --- |
| 0 | MBR (texto de arranque, tabla de particiones, firma 55AA) |
| 1 | Superbloque |
| 2 | Bitmap de bloques libres |
| 3 - 6 | Tabla de usuarios |
| 7 | Tabla de grupos |
| 8 | Tabla de archivos abiertos |
| 9 - 24 | Tabla de inodos |
| 25 en adelante | Datos |

Cada archivo y carpeta tiene un inodo con su tipo, permisos, dueño, grupo, tamaño, fechas y la información de sus bloques. Las carpetas son archivos cuyo contenido son entradas de 32 bytes (número de inodo, tipo y nombre), incluidas `.` y `..`.

---

# Consideraciones y limitaciones

- Los permisos usan dos dígitos (dueño y grupo), como indica el enunciado; no existe la clase "otros". Por eso `/` y `/user` se pueden atravesar por todos, para que cada usuario llegue a su carpeta.
- Cada usuario pertenece a un solo grupo, elegido al crearlo.
- Los nombres tienen como máximo 27 caracteres y no pueden tener espacios.
- Con asignación indexada, un archivo puede ocupar como máximo `tamaño de bloque / 4` bloques.
- (completar)

---

# Tecnologías utilizadas

* **Java 21**
* **JLine 4.7.1** (manejo de la consola)
* **Apache NetBeans**
* **Git / GitHub**

---

# Conclusión

(completar)

---

*JohnsyDev & Sermonbadi, 2026*