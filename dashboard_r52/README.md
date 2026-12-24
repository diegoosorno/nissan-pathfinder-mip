# Dashboard R52 (`com.pathfinder.dashboardr52`, v2.2 — *Timeless Japanese Futurism*)

Tablero automotriz nativo para **Nissan Pathfinder 2017 (R52, IT Gen 5 / DENSO_SD)**,
rediseñado bajo la filosofía estética de los Nissan 2025 (Ariya / Pathfinder R53 / Murano:
fondo obsidiana, brillo sutil *Andon*, patrón geométrico *Kumiko*, acentos cian hielo y
cobre *Akatsuki*). Escrito en Java puro compatible con **Android 2.3.7 (API 10)** para la
pantalla táctil apaisada de `800×480` (WVGA).

## Vistas incluidas

1. **`TABLERO` / `CLUSTER` con selector instantáneo `CLÁSICA` ↔ `ENHANCED`:**
   - **Vista Clásica:** tacómetro (`0–8 ×1000 RPM`, zona roja `6500 RPM`, con recuperación automática de suscripción y respaldo `POWER/TORQUE`) a la izquierda y velocímetro (`0–260 km/h`) a la derecha, marcha calibrada en vivo (`1=P, 2=R, 3=N, 4=D, 6=L` + valor crudo `CAN:`), odómetro, DTE y barra inferior *Horizon* con **2 medidores analógicos de temperatura** (refrigerante `C–H` y aceite `C–H`) más cuadrícula 2×2 de telemetría.
   - **Vista Enhanced (Nissan 2025):** arcos laterales futuristas tipo paréntesis (RPM/par a la izquierda, `0–260 km/h` a la derecha) dejando abierto el escenario central con la silueta de la Pathfinder R52, ruedas delanteras giratorias, micro-etiquetas TPMS en las 4 llantas, línea de horizonte y 2 medidores analógicos de temperatura inferiores.
2. **`TPMS` (Vista superior SUV):**
   - Silueta superior con contorno luminoso cian, **ruedas delanteras girando en sentido real** (`TYPE_STEERING_ANGLE = 25`), faros (`ILLUMI 27` / `IOP_ILL 53` / `uiMode`), puertas abiertas (`DOOR_SW 50`) y direccionales (`FLASH_INDICATOR 51`).
   - **4 módulos HUD TPMS individuales** (`FL`, `FR`, `RL`, `RR`) en PSI, kPa y bar, panel de Fuerza G y pie de diagnóstico (`HB(45)` + estado nativo Clarion `ST`).
3. **`RAW DATA` (Diagnóstico y herramientas):**
   - Modo **`DEMO: ON/OFF`**, selector **`TEMA: AUTO / NOCHE / DÍA`** y recarga de **`FACTORY SPECS`**.
   - Matriz compacta de 1 línea por sensor para las **42 señales CAN (`TYPE 12..53`)**, filtro `SOLO ACTIVAS` / `ACTIVE ONLY`, **`FACTORY SPECS`** (`FactoryConfigProvider`) y **`ACERCA DE` / `ABOUT`** (GPS `"ivi"`, diagnóstico de sensores y hardware HU).

## Compilación y empaquetado `.epk`

```powershell
powershell -ExecutionPolicy Bypass -File .\dashboard_r52\build.ps1
# Genera: dashboard_r52/build/dashboard_r52.epk
```

Copiar `dashboard_r52\build\dashboard_r52.epk` a la raíz de una memoria USB FAT32 e
instalar desde **App Garage → App Garage Settings → Install App from USB**.
