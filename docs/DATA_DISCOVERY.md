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


## Verified ODIS map stop response (2026-12-20)

A live response from `/odis/map/mapData` with the map centered on Havířov and the stops layer enabled returned:

```json
{
  "stops": [
    {
      "t": "P",
      "n": "Havířov,Město,Jitřenka",
      "s": "1",
      "x": 49.77786,
      "y": 18.441698,
      "c": 2,
      "sn": 51319
    },
    {
      "t": "P",
      "n": "Havířov,Město,Jitřenka",
      "s": "2",
      "x": 49.777588,
      "y": 18.441956,
      "c": 2,
      "sn": 51319
    }
  ]
}
```

This establishes the mapping used by the app:

- `sn`: shared stop identifier for the departures endpoint.
- `s`: boarding platform number.
- `x`: latitude.
- `y`: longitude.
- `n`: stop name.

The live XML request `/odis/x/51319/?t=true&pz=true&pocet=10` was then verified to return `<t id="51319" stan="1,2" ...>` and departure rows with `stan`, `alias`, `smer`, `odj`, and `zpoz`. Thus the map stop identifier `sn` is confirmed to work as the XML departures stop ID for this sample.

## Remaining reverse-engineering detail

The map response is viewport-dependent. To fetch stops dynamically around the watch GPS position, the app must reproduce the browser's POST request to `/odis/map/mapData`. The known request fields reported by community reverse engineering are `w`, `s`, `e`, `n`, `zoom`, `showStops`, and `mapFilterId`, but the exact content type, request body encoding, and any required cookies/headers still need to be confirmed from DevTools > Network > mapData > Payload and Request Headers.

Do not assume the map endpoint is a stable public API. The departures XML feed is separately documented; the map endpoint is reverse-engineered and may change.


## Verified mapData request payload (2026-12-20)

Chrome DevTools > Network > Payload for the ODIS map's `mapData` request showed these fields:

```json
{
  "w": 18.437467217445377,
  "s": 49.776708888532724,
  "e": 18.442751169204715,
  "n": 49.7798611808415,
  "zoom": 18,
  "showStops": true,
  "mapFilterId": null
}
```

Interpretation:

- `w` / `e`: west/east longitude bounds.
- `s` / `n`: south/north latitude bounds.
- `zoom`: map zoom level.
- `showStops`: request stop features.
- `mapFilterId`: optional map filter, null in the observed request.

The response was confirmed to contain stop features with `sn` (departures stop ID), `s` (platform), `x` (latitude), `y` (longitude), and `n` (name). For Jitřenka, `sn=51319` was verified against the XML departures endpoint.

Still required before implementing the HTTP client: capture the request's **Headers** and confirm its **Content-Type**, HTTP method, and body encoding. Do not assume JSON versus form encoding from the DevTools object preview alone.
