# Reservas API

Backend de la app de reservas de la Escuela Marcela Paz. Está hecho con Java 21 y Spring Boot, guarda los datos en Cloud Firestore y usa JWT para las sesiones.

App Android: [app-mpaz-tickets-reservas-de-espacios](https://github.com/BastianNei/app-mpaz-tickets-reservas-de-espacios)

## Requisitos

- JDK 21
- Maven 3.9 o superior
- Proyecto de Firebase con Firestore
- Archivo JSON de una cuenta de servicio (no subirlo a GitHub)
- Uptimerobot

## Ejecutar en local (PowerShell)

```powershell
$env:GOOGLE_APPLICATION_CREDENTIALS = "C:\ruta-segura\firebase-admin.json"
$env:FIREBASE_PROJECT_ID = "ID_DE_TU_PROYECTO"
$env:JWT_SECRET = "un-secreto-propio-de-al-menos-32-caracteres"
.\mvnw.cmd spring-boot:run
```

Queda en `http://localhost:8080`. Para probar: `http://localhost:8080/api/health`.

## Despliegue

Se despliega en Render con el `Dockerfile`. Hay que definir las mismas variables de entorno. `JWT_SECRET` es obligatorio en la práctica, porque el valor por defecto está en el código.

## Endpoints principales (`/api`)

| Método | Ruta | Uso |
|---|---|---|
| GET | `/health` | Estado del servicio |
| POST | `/usuarios/registro`, `/usuarios/login` | Cuenta e inicio de sesión |
| GET | `/usuarios/{email}` | Datos del usuario |
| GET, POST | `/solicitudes` | Listar y crear |
| GET, PATCH, DELETE | `/solicitudes/{id}` | Ver, modificar y eliminar |
| GET, PUT | `/espacios` | Estado de las salas (PUT solo Inspectoría) |
| GET, POST | `/documentos` | Listar y subir PDF (POST solo Inspectoría) |
| GET | `/documentos/archivo/{id}?token=...` | Abrir un PDF |
| DELETE | `/documentos/{id}` | Eliminar (solo Inspectoría) |

También existe `/v2/solicitudes`, con respuestas HATEOAS.

Salvo `health`, registro, login, recuperar y abrir un PDF, las rutas piden el encabezado `Authorization: Bearer <token>`.

## Reglas

- No se puede reservar un espacio que ya está tomado a la misma fecha y hora de inicio. No se revisan horarios que solo se cruzan.
- No se puede reservar una sala en mantenimiento.
- Las solicitudes aprobadas o rechazadas creadas hace más de 2 días se eliminan.

## PDF

Se guardan en Firestore divididos en trozos (colecciones `documentos_pdf` y `documentos_pdf_partes`), así que no se necesita Cloud Storage. Máximo 5 MB. Quien tenga el enlace puede abrir el archivo.

## Roles

Las cuentas nuevas quedan como `SOLICITANTE`. Para crear un inspector, cambiar el campo `role` a `INSPECTORIA` en la colección `usuarios`.

## Estructura

`controller` (endpoints), `service` (lógica), `repository` (Firestore), `model` y `dto` (datos), `config` (Firebase y seguridad), `assembler` (HATEOAS).
