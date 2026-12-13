# Reservas API

Backend REST para la aplicación Android de reservas del Colegio Marcela Paz. Está desarrollado con Java 21 y Spring Boot. Usa Firebase Admin SDK para acceder a Firestore y Cloud Storage.

## Requisitos

- JDK 21
- Maven 3.9 o superior
- Un proyecto de Firebase con Firestore y Cloud Storage habilitados
- Credenciales de cuenta de servicio autorizadas para ese proyecto

## Configuración local en Windows

Las credenciales de Firebase son privadas. Guarda el archivo JSON fuera del repositorio y no lo subas a GitHub.

Abre PowerShell en la carpeta principal del proyecto y configura las variables de entorno. Reemplaza la ruta y los valores de ejemplo por los correspondientes a tu proyecto:

```powershell
$env:GOOGLE_APPLICATION_CREDENTIALS = "C:\ruta-segura\firebase-admin.json"
$env:FIREBASE_PROJECT_ID = "ID_DE_TU_PROYECTO_FIREBASE"
$env:FIREBASE_STORAGE_BUCKET = "NOMBRE_DE_TU_BUCKET"
$env:JWT_SECRET = "escribe-un-secreto-propio-de-al-menos-32-caracteres"

## Arquitectura

Este repositorio contiene una aplicación backend Spring Boot desplegable como un solo servicio. Su código está organizado por responsabilidades:

| Componente | Responsabilidad |
|---|---|
| `controller` | Recibe las peticiones HTTP y expone los endpoints REST. |
| `service` | Aplica la lógica de negocio y coordina el acceso a los datos. |
| `repository` | Lee y escribe información en Firestore. |
| `model` | Define las entidades del sistema, como usuarios, solicitudes y espacios. |
| `dto` | Representa los datos que entran y salen de la API. |
| `config` | Configura Firebase, seguridad y autenticación JWT. |
| `assembler` | Construye respuestas HATEOAS para solicitudes. |

### Flujo de una petición

```mermaid
flowchart LR
    A[App Android] -->|HTTP /api| B[Controladores Spring Boot]
    B --> C[Servicios]
    C --> D[Repositorios]
    D --> E[(Firestore)]
    C --> F[Cloud Storage]
