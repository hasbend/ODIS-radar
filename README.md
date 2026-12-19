# ODIS Radar

Native Wear OS app for Samsung Galaxy Watch 5 Pro. The intended workflow is: obtain the watch location, select the closest ODIS stop from a verified stop catalogue, then show its live departures.

## Current status

Early MVP / not yet field-ready. The Android project, location flow, nearest-stop calculation and MPVnet XML client are in place. The stop catalogue is deliberately empty until official/verified stop IDs and coordinates are available. Without that catalogue the app cannot identify a stop and will show a clear empty-catalogue message.

## Live departures source

MPVnet XML endpoint:

`https://mpvnet.cz/odis/x/{CIS_STOP_ID}/?t=true&pz=true&pocet=10`

The CIS stop ID is required (up to 7 digits). The feed returns current departures in XML, including line (`lin` / `alias`), direction (`smer`), departure timestamp (`odj`), delay minutes (`zpoz`) and low-floor information (`np`). The feed is refreshed by making a new request. Operational data is supplied without guarantee.

Technical reference: [ODIS MPVnet web-service description](https://smlouvy.gov.cz/smlouva/soubor/29734797/TPS%20p%C5%99%C3%ADloha%20%C4%8D.%202%20-%20Popis%20zobrazov%C3%A1n%C3%AD%20informac%C3%AD%20na%20vnit%C5%99n%C3%ADch%20informa%C4%8Dn%C3%ADch%20panelech%20vozidel.pdf).

## Stop catalogue and geodata discovery

A regional stop-coordinate catalogue is available in the external repository
[Sap1k/jrunify-ext-geodata](https://github.com/Sap1k/jrunify-ext-geodata),
file `other/MPVNet_ODIS.csv`. Its rows contain `name,latitude,longitude,district,country`
and include stop locations across the ODIS region, including Havířov and Ostrava.

Important: this catalogue does **not** contain the CIS stop ID required by the
MPVnet departures endpoint. It is therefore a coordinate reference only, not a
drop-in `stops.csv`. The app must not guess a CIS ID from a name or coordinate.
A verified mapping between each boarding stop and its CIS ID is still required.
The external file is not copied into this repository; check its licensing and
update terms before redistribution.

## Stop catalogue

File: `app/src/main/assets/stops.csv`

Header:

`id,name,latitude,longitude`

Each row must contain the CIS stop ID and WGS84 coordinates. Only verified data should be committed. A stop may have multiple boarding platforms; the MPVnet stop response can include departures from multiple platforms.

## Build

Open the project in Android Studio (Ladybug or newer), allow Gradle sync, then run the `app` configuration on a Wear OS emulator or device.

- Minimum SDK: 30
- Target SDK: 35
- JDK: 17
- CI: GitHub Actions builds a debug APK on pushes and pull requests. The APK is published as the `odis-radar-debug` workflow artifact.

## Permissions

The app requests location permission at runtime and uses internet access for live departures. Location is requested only while the app is in use.

## Disclaimer

This is an unofficial community project, not affiliated with KODIS or MPVnet. Respect the source service's availability and usage terms.
