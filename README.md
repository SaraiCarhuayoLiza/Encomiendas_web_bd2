# RutaSur - Sistema Web de Gestión de Encomiendas

Aplicación web Full-Stack desarrollada con **Java 21**, **Spring Boot 3.3.5**, **JdbcTemplate** (SQL nativo sin JPA/Hibernate), **PostgreSQL en Supabase** y frontend **HTML5 / CSS3 / JavaScript vanilla** (`fetch API`).

Implementa arquitectura distribuida en base de datos:
- **Fragmentación Vertical (`clientes`)**: `clientes_publico` + `clientes_sensible` (`ON DELETE CASCADE`) reconstruidas mediante la vista `clientes_completo` (`INNER JOIN`).
- **Fragmentación Horizontal (`encomiendas`)**: tabla particionada `PARTITION BY LIST (agencia_origen)` en 6 nodos (`encomiendas_ica`, `encomiendas_lima`, `encomiendas_arequipa`, `encomiendas_cusco`, `encomiendas_trujillo` y `encomiendas_piura`), reconstruida mediante la vista `encomiendas_reconstruida` (`UNION ALL`).

---

## Estructura del Proyecto

```text
Encomiendas_web/
├── database/
│   ├── schema.sql          # Respaldo del esquema (particiones y vistas)
│   └── seed.sql            # Datos iniciales de prueba
├── src/main/
│   ├── java/com/rutasur/
│   │   ├── RutaSurApplication.java
│   │   ├── config/         # Configuración CORS / WebMvc
│   │   ├── controller/     # Endpoints REST (/api/clientes, /api/encomiendas, /api/auditoria)
│   │   ├── exception/      # Manejo global de errores REST
│   │   ├── model/          # Records de dominio y DTOs validados
│   │   ├── repository/     # Consultas SQL nativas con JdbcTemplate
│   │   └── service/        # Reglas de negocio y transacciones @Transactional
│   └── resources/
│       ├── application.properties
│       └── static/
│           ├── index.html
│           ├── styles.css
│           └── app.js
├── .env.example
├── .gitignore
└── pom.xml
```

---

## Requisitos Previos

- **Java JDK 21 o superior** (compatible con JDK 23).
- **Apache Maven 3.9+**.
- Proyecto **PostgreSQL en Supabase** con el esquema creado (respaldo disponible en `database/schema.sql` y datos de prueba en `database/seed.sql`).

---

## Configuración de Variables de Entorno

Las credenciales no están quemadas en `application.properties`; se leen desde las variables `DB_URL`, `DB_USER` y `DB_PASSWORD`.

1. Revisa `.env.example` como referencia:
   ```env
   DB_URL=jdbc:postgresql://aws-0-us-east-1.pooler.supabase.com:6543/postgres?sslmode=require&prepareThreshold=0
   DB_USER=postgres.tu_project_ref
   DB_PASSWORD=tu_password_seguro
   ```
   > **Nota Supabase Pooler (puerto 6543):** incluye `prepareThreshold=0` en la URL JDBC cuando uses el Transaction Pooler para evitar conflictos de sentencias preparadas.

2. Define las variables en tu sesión de **PowerShell** antes de iniciar el servidor:
   ```powershell
   $env:DB_URL="jdbc:postgresql://<host-supabase>:6543/postgres?sslmode=require&prepareThreshold=0"
   $env:DB_USER="postgres.<project_ref>"
   $env:DB_PASSWORD="<tu_password>"
   ```

---

## Compilación y Ejecución

```powershell
# 1. Compilar el proyecto
mvn clean compile

# 2. Levantar la aplicación en el puerto 8081
mvn spring-boot:run
```

Luego abre en tu navegador:
- **Aplicación Web:** `http://localhost:8081`

### Cuentas y Roles en Base de Datos (Formulario Único)
- **Formulario único de Registro e Inicio de Sesión:** todos los usuarios se registran con `nombre`, `ciudad`, `dni`, `telefono`, `email` y `password` (guardada con hash seguro `PBKDF2WithHmacSHA256` en `clientes_sensible`).
- **Rol en PostgreSQL / Supabase:** la columna `clientes_sensible.rol` (`'CLIENTE'` por defecto o `'ADMIN'`) determina qué panel ve cada cuenta al iniciar sesión:
  - `CLIENTE`: registra encomiendas a su nombre y ve únicamente **Mis Envíos**.
  - `ADMIN`: accede al **Panel Admin** (lista completa de clientes y encomiendas) y a **Auditoría Distribuida**.
- Ejecuta [database/schema.sql](database/schema.sql) y opcionalmente [database/seed.sql](database/seed.sql) en el SQL Editor de Supabase.

---

## Endpoints REST Principales

### Clientes (`/api/clientes`)
| Método | Ruta | Descripción |
| :--- | :--- | :--- |
| `POST` | `/api/clientes` | Registra un cliente dentro de `@Transactional` en `clientes_publico` (`RETURNING id`) y `clientes_sensible`. |
| `GET` | `/api/clientes/publico` | Lista únicamente `clientes_publico` (sin DNI, teléfono ni email). |
| `GET` | `/api/clientes` | Lista todos los registros desde la vista `clientes_completo`. |
| `PUT` | `/api/clientes/{id}` | Actualiza datos en `clientes_publico` y `clientes_sensible` dentro de `@Transactional`. |
| `DELETE` | `/api/clientes/{id}` | Elimina desde `clientes_publico` (borrado en cascada automático en `clientes_sensible`). |

### Encomiendas (`/api/encomiendas`)
| Método | Ruta | Descripción |
| :--- | :--- | :--- |
| `POST` | `/api/encomiendas` | Registra una encomienda en la tabla particionada `encomiendas`. |
| `GET` | `/api/encomiendas` | Lista todas las encomiendas con el nombre del remitente (`JOIN clientes_publico`). |
| `GET` | `/api/encomiendas/rastreo/{id}` | Rastreo público por ID (estado, agencia de origen, destino, descripción y fecha). |
| `PUT` | `/api/encomiendas/{id}` | Actualiza `estado` y `costoEnvio`. |
| `DELETE` | `/api/encomiendas/{id}?agenciaOrigen=Ica` | Elimina por clave compuesta `(id, agencia_origen)`. |

### Auditoría Distribuida (`/api/auditoria`)
| Método | Ruta | Descripción |
| :--- | :--- | :--- |
| `GET` | `/api/auditoria/vertical` | Devuelve en vivo `clientes_publico`, `clientes_sensible` y `clientes_completo` con sus conteos. |
| `GET` | `/api/auditoria/horizontal?nodo=ica\|lima\|arequipa\|reconstruida` | Consulta la partición física indicada o la vista `encomiendas_reconstruida` (`UNION ALL`) junto con el conteo por nodo. |
