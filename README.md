# ODIS Radar

Native Wear OS app for Samsung Galaxy Watch 5 Pro.

The app finds the nearest ODIS public-transport stop using the watch location and displays live departures from MPVnet.

## Current status

Early MVP scaffold. The live departures XML endpoint is documented, but the geodata catalogue of ODIS stops still needs to be added and validated before the app can identify nearby stops in the field.

## Data source

MPVnet departure board endpoint:

`https://mpvnet.cz/odis/x/{CIS_STOP_ID}/?t=true&pz=true&pocet=10`

The response is XML. The app parses stop metadata and departure rows (`lin`, `smer`, `odj`, `zpoz`, `np`).

## Build

Open the project in Android Studio (Ladybug or newer), allow Gradle sync, then run the `app` configuration on a Wear OS emulator or device.

Minimum SDK: 30. Target SDK: 35.

## Stop catalogue format

Place `stops.csv` in `app/src/main/assets/` with this header:

`id,name,latitude,longitude`

Each row must contain the CIS stop ID, display name and WGS84 coordinates. Do not commit guessed or unverified stop IDs.

## Permissions

Location permission is requested at runtime. Internet access is used for live departures.

## Disclaimer

MPVnet describes its departure feed as operational information without guarantee. This project is unofficial and is not affiliated with KODIS or MPVnet.
