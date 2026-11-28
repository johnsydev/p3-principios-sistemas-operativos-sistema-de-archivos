# File System Simulator

## Información del proyecto

**Estudiantes:** 

2024178835 - Johnsy Steven López Aguilar  
2023344598 - Sergio Montoya Badilla

**Curso:** Principios de Sistemas Operativos  

**Proyecto:** Proyecto #3 - Sistema de Archivos

**Estado del proyecto:** -

**Enlace del video:** -

---

## Descripción


---

## Objetivo



---

## Objetivos alcanzados y no alcanzados

### Alcanzados

### No alcanzados


---

# Manual de Ejecución y Usuario

## Requisitos previos

Para ejecutar el proyecto se requiere:

- **Java 17 o superior.**
- **Apache NetBeans**, únicamente si se desea ejecutar el proyecto desde el IDE.
- Sistema operativo compatible con Java.

No es necesario instalar herramientas adicionales para utilizar la aplicación una vez que el proyecto ha sido descargado con todas sus dependencias.

---

## Descargar el proyecto

El repositorio puede clonarse mediante Git:

```bash
git clone https://github.com/johnsydev/p3-principios-sistemas-operativos-sistema-de-archivos.git
```

Después de clonar el repositorio, ingresar a la carpeta del proyecto:

```bash
cd p3-principios-sistemas-operativos-sistema-de-archivos
```

---

## Opción 1: Ejecutar desde NetBeans

1. Abrir **Apache NetBeans**.
2. Seleccionar **File → Open Project**.
3. Buscar la carpeta del proyecto clonado.
4. Abrir el proyecto.
5. Localizar la clase principal:

```text
FileSystemSimulator.java
```

6. Ejecutar el proyecto utilizando **F6** o la opción **Run Project**.

Al iniciar la aplicación se crea la ventana principal del simulador y se puede interactuar con ella.

---

## Opción 2: Ejecutar desde la línea de comandos

Ingresar a la carpeta donde se encuentra el proyecto:

```bash
cd Programa/FileSystemSimulator
```

### Compilar

En Windows PowerShell se puede utilizar:

```bash
./compilar
```

El comando compila las clases Java ubicadas dentro de `src` y coloca los archivos `.class` generados en ```build/classes```.

### Ejecutar

Una vez compilado el proyecto:

```bash
./ejecutar
```

La aplicación debería abrir la ventana principal del simulador.

No cierre la consola hasta que termine de utilizar el simulador.

Los scripts de compilación y ejecución se encuentran en el archivo `compilar.bat` y `ejecutar.bat` dentro de la carpeta del proyecto.

---

# Guía de uso

## 1. Configurar el sistema

## 2. Ejecución

# Arquitectura del sistema

El proyecto utiliza una separación por responsabilidades entre los diferentes componentes.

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
        ├── build.xml
        ├── manifest.mf
        ├── build/          (Clases compiladas)
        ├── lib/
        ├── nbproject/      (Configuración de NetBeans)
        ├── src/
        │   └── filesystemsimulator/
        │       ├── FileSystemSimulator.java
        └── test/

```

## Funcionalidades de cada componente

| Componente | Capa | Responsabilidad |
| --- | --- | --- |
| `FileSystemSimulator.java` | Principal | Punto de entrada de la aplicación.
---

# Funcionamiento interno

---

# Consideraciones y limitaciones


---

# Tecnologías utilizadas

* **Java (JDK 17+)**
* **Java Swing**
* **Apache NetBeans / IDE Java**
* **Git / GitHub**

La aplicación se ejecuta de manera local y no requiere dependencias ni servicios externos adicionales.

---

# Conclusión

---

*JohnsyDev & Sermonbadi, 2026*