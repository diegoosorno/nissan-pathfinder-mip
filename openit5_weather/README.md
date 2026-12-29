# OpenIT5 Weather (`org.openit5.weather`)

Native automotive weather application for **Nissan / Infiniti IT Gen 5** head units (`800×480`, Android 2.3.7 / API 10, pure Java, zero external dependencies).

## Features

- **Offline-first cache:** stores the last compact forecast in internal storage so the head unit displays cached data immediately when starting without a phone link.
- **No API keys required:** fetches live weather through **OpenIT5 Companion** (`http://192.168.0.3:8088/api/weather`), which proxies **Open-Meteo** over the phone's internet connection.
- **Native `"ivi"` GPS integration:** automatically updates weather as you drive (with fallback to `GPS_PROVIDER` and last known coordinates).
- **Ahead-on-route forecast (45 km):** while moving (`≥ 10 km/h` with valid GPS bearing), displays weather conditions 45 km ahead in your direction of travel.
- **CAN-bus day/night dimming & speed:** listens to `TYPE_ILLUMI` (`27`) for automatic night dimming and `TYPE_VEHICLE_SPEED` (`17`) for live speed.
- **Driving advisories:** flags ice risk, heavy rain, thunderstorms, fog/low visibility, strong wind gusts, high UV, and upcoming sunset.
- **Three touch-friendly tabs:** `HOY / TODAY`, `5 DÍAS / 5 DAYS`, and `RUTA / ROUTE`, plus persistent `°C / °F` toggle and automatic **ES/EN** localization.

## Companion Dependency

Requires **OpenIT5 Companion** with the `/api/weather` endpoint running over Bluetooth Classic RFCOMM `"MIP"` (`192.168.0.3:8088`).

```text
GET http://192.168.0.3:8088/api/weather?lat=<lat>&lon=<lon>&units=metric|imperial[&ahead_lat=<lat>&ahead_lon=<lon>]
```

## Building from Source

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\openit5_weather\build.ps1
```

Outputs:
- `openit5_weather/build/openit5_weather.apk` (JAR v1 + v2 signed, API 10)
- `openit5_weather/build/openit5_weather.epk` (USB installer package for App Garage / InTouch)
