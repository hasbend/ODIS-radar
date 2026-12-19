# ODIS data discovery notes

## Confirmed departure board feed

The ODIS MPVnet departure service is documented in a KODIS technical attachment:

`https://mpvnet.cz/odis/x/{CIS_STOP_ID}/?t=true&pz=true&pocet={COUNT}`

- `CIS_STOP_ID` is the up-to-7-digit CIS stop identifier.
- The response is XML.
- Each request returns data current at request time; refresh by making another request.
- Up to 300 minutes of departures may be returned.
- Example XML attributes include stop ID/name (`t id`, `zast`) and departure fields (`lin`, `alias`, `smer`, `odj`, `zpoz`, `np`).

Reference: https://smlouvy.gov.cz/smlouva/soubor/42005949/Smlouva%2004602-2024-DSH-P%C5%99%C3%ADloha%20%C4%8D.%207%2087-630..pro%20RS.pdf

## Map page and stop coordinates

The map is https://mpvnet.cz/odis/map.

A community reverse-engineering discussion reports that the map sends a POST request to `/odis/map/mapData` with a bounding box (`w`, `s`, `e`, `n`), zoom, `showStops`, and `mapFilterId`. It reports that the response contains vehicle positions and metadata. This is not an official public API specification; request/response fields may change.

Discussion: https://dadof.ggu.cz/d/3-zdroje-dat-o-ve-ejn-doprav/38

A separate geodata repository lists `other/MPVNet_ODIS.csv` as scraped from the MPVnet ODIS map. Its documented row format is stop name, latitude, longitude, district, country. This is useful as a coordinate reference but does not document CIS stop IDs, and may contain multiple platforms/duplicate names.

Source: https://github.com/Sap1k/jrunify-ext-geodata

## Important implementation constraint

Do not infer a CIS stop ID from a stop name, coordinate, or row order. The mobile app needs a validated mapping between each boarding platform and the CIS ID used by the departures endpoint.

## Next validation task

Use browser developer tools on the live map:
1. Open https://mpvnet.cz/odis/map.
2. Open Network, filter Fetch/XHR.
3. Enable the map's Stops layer and pan/zoom to Havířov.
4. Inspect the POST response from `/odis/map/mapData`.
5. Determine whether stop features include CIS IDs or another stable key.
6. If they do not, inspect the stop popup/search request and compare the selected stop with a known departure-board URL.

Do not ship a guessed or undocumented ID mapping.
