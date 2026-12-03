# Citafy

Proyecto final de **Programación 1**. Citafy es una aplicación web para reservar y administrar citas en barberías, clínicas y salones. Un cliente puede buscar un establecimiento, elegir un servicio y reservar con un profesional. El propietario recibe esa reserva en su agenda y puede confirmarla, completarla o cancelarla.

Una misma cuenta puede administrar su propio establecimiento y reservar citas en otros negocios.

## Integrantes

| Integrante | GitHub | Aportes principales |
|---|---|---|
| Albert Hichez | [@Alxbertt](https://github.com/Alxbertt) | Configuración del proyecto y PostgreSQL, modelo de datos, registro e inicio de sesión, publicación de negocios, reservas por cuenta y navegación. |
| Brianda | [@briandaort](https://github.com/briandaort) | Gestión de clientes y servicios, formulario para agendar citas y filtros de la agenda. |
| Iván Rodríguez | [@julioivan716-droid](https://github.com/julioivan716-droid) | Gestión de profesionales, validación de horarios, cambios de estado y resumen diario de citas. |

## Cómo funciona

1. **El propietario prepara su negocio.** Crea una cuenta, guarda la ficha de su establecimiento, registra los profesionales y servicios que ofrece y publica el negocio.
2. **El cliente busca y reserva.** Desde la portada puede buscar por nombre o categoría. En la ficha de un negocio publicado, elige un profesional, un servicio y una fecha y hora. La reserva queda en estado `PENDIENTE`.
3. **Citafy comprueba el horario.** El sistema usa la duración del servicio para detectar solapamientos. Por ejemplo, si un profesional tiene una cita de 10:00 a 10:30, otra reserva con ese profesional a las 10:15 se rechaza.
4. **El propietario gestiona su agenda.** Puede filtrar las citas por fecha y estado, confirmarlas, completarlas o cancelarlas. El resumen diario muestra el total del día y su distribución por estado y profesional.
5. **El cliente consulta Mis citas.** Las pendientes con horario futuro aparecen en **Próximas**. Las completadas, canceladas y pendientes cuyo horario ya pasó aparecen en **Historial**. Mientras una cita está confirmada, permanece en la agenda del propietario y se oculta de la vista personal del cliente.

## Tecnologías

| Componente | Tecnología |
|---|---|
| Aplicación web | Java 21 y Spring Boot |
| Controladores y vistas | Spring MVC, Thymeleaf, HTML, CSS y Bootstrap |
| Cuentas y sesiones | Spring Security |
| Persistencia | Spring Data JPA, Hibernate y PostgreSQL |
| Compilación y ejecución | Maven Wrapper |
| Control de versiones | Git y GitHub |

## Ejecutar el proyecto en local

Se necesita **JDK 21**, **Git** y una instancia de **PostgreSQL** en ejecución. El repositorio incluye Maven Wrapper. Los siguientes comandos se pueden ejecutar desde Git Bash.

### 1. Clonar el repositorio

```bash
git clone https://github.com/Alxbertt/citafy.git
cd citafy
```

### 2. Crear la base de datos

Desde pgAdmin o `psql`, conéctate a PostgreSQL y ejecuta una vez:

```sql
CREATE DATABASE citafy_db;
```

### 3. Configurar la conexión

Desde la raíz del proyecto, copia el archivo de ejemplo:

```bash
cp src/main/resources/application-local.properties.example \
   src/main/resources/application-local.properties
```

Abre `src/main/resources/application-local.properties` y coloca las credenciales de tu instalación:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/citafy_db
spring.datasource.username=postgres
spring.datasource.password=TU_CLAVE_DE_POSTGRESQL
```

El archivo `application-local.properties` está excluido de Git para que cada integrante pueda usar sus propias credenciales.

### 4. Iniciar Citafy

```bash
bash mvnw spring-boot:run
```

Abre **http://localhost:8080**. Al iniciar, Hibernate prepara las tablas. Si todavía no existen tipos de negocio, la aplicación carga las categorías iniciales **Barbería**, **Clínica** y **Salón**.

## Cómo probar una reserva de principio a fin

Para observar al cliente y al propietario al mismo tiempo, usa una ventana normal para una cuenta y una ventana de incógnito para la otra.

| Paso | Cuenta | Acción y resultado esperado |
|---|---|---|
| 1 | Propietario | En **Mi negocio**, guarda la ficha, registra al menos un profesional y un servicio, y publica el establecimiento. |
| 2 | Cliente | En **Negocios**, busca el establecimiento, abre **Ver ficha** y pulsa **Reservar cita**. Elige un horario futuro. |
| 3 | Cliente | Abre **Mis citas**. La reserva aparece en **Próximas** con estado `PENDIENTE`. |
| 4 | Propietario | En **Agenda de mi negocio**, confirma la reserva y luego márcala como `COMPLETADA`. |
| 5 | Cliente | Actualiza **Mis citas**. La cita aparece en **Historial** con el nombre del establecimiento, el servicio, el profesional y su estado final. |

## Organización del código

| Ubicación | Contenido |
|---|---|
| `src/main/java/com/citafy/citafy/config` | Configuración de seguridad y carga de datos iniciales. |
| `src/main/java/com/citafy/citafy/controller` | Registro, directorio de negocios, gestión del establecimiento, reservas y agenda. |
| `src/main/java/com/citafy/citafy/model` | Entidades como `Usuario`, `Negocio`, `Cliente`, `Profesional`, `Servicio` y `Cita`. |
| `src/main/java/com/citafy/citafy/repository` | Consultas y operaciones de persistencia con Spring Data JPA. |
| `src/main/java/com/citafy/citafy/dto` | Formularios de registro de cuenta y configuración de negocio. |
| `src/main/resources/templates` | Vistas Thymeleaf, formularios y fragmentos compartidos de navegación. |
| `src/main/resources/static` | Estilos de la interfaz. |

Las vistas comparten el diseño de `templates/fragments/layout.html`. Para agregar una pantalla, crea su plantilla en la carpeta del módulo y pasa al layout el título y la sección de contenido.

## Pruebas

Con PostgreSQL en ejecución y la conexión local configurada, ejecuta:

```bash
bash mvnw test
```

La prueba incluida comprueba que el contexto de Spring Boot arranque correctamente. La tabla de demostración anterior permite comprobar manualmente el recorrido de una reserva.
