# WORKNOW map migration: MapLibre + OpenFreeMap

## What changed
- Replaced the native `react-native-maps` view with `@maplibre/maplibre-react-native`.
- Uses the public OpenFreeMap Liberty style: `https://tiles.openfreemap.org/styles/liberty`.
- Removed Google Maps API key handling from `app.config.js`.
- Kept Expo GPS permission/current-location flow and the existing `Coordinates` shape.
- Map taps now save the tapped longitude/latitude.
- Added a map-load failure message; GPS selection remains available if map tiles cannot load.
- Added visible OpenStreetMap/OpenFreeMap attribution.

## Cost and account requirements
The OpenFreeMap public instance currently advertises free use without registration, API keys, or per-view/request charges. It is a community-operated public service with no availability SLA; its terms and capacity can change. Do not treat it as a guaranteed hosted service for a critical production workload. See https://openfreemap.org/.

MapLibre itself is open-source software. No Google Maps key or Google Cloud billing account is required by this implementation.

## Install and rebuild on Windows
Run in PowerShell from the project directory:

```powershell
npm install
npx expo install --check
npx expo-doctor
npm run typecheck
npm test
npx expo prebuild --platform android
cd android
.\gradlew.bat assembleDebug
cd ..
```

`npm install` is required after this source change so npm can reconcile `package-lock.json` and install MapLibre's native package graph. Do not use `npm ci` until after `npm install` has updated and saved the lock file.

The existing Android native project is retained. The prebuild command above is intentionally non-clean; do not add `--clean`.

MapLibre contains native code and therefore requires a new native Android build. It will not work in Expo Go. This matches the project's existing installed development APK workflow.

## Notes
- The map picker opens at Cusco by default and recenters on a selected GPS coordinate.
- The web implementation remains unchanged and continues to offer an OpenStreetMap link for saved coordinates.
- Address search/geocoding is not added by this migration; this change preserves the existing tap-to-pin and GPS behavior.
