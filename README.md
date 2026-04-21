# ECHO - Emergency Coordination & Humanitarian Operations

Disaster Evacuation Route Optimizer – JavaFX desktop application with an embedded Leaflet / OpenStreetMap map, OpenRouteService routing, and Nominatim geocoding.

## Requirements

- JDK 17+
- Maven 3.8+
- Internet connection (for Nominatim + OpenRouteService + map tiles)

## Setup

1. **Get an OpenRouteService API key**
   - Create a free account at `https://openrouteservice.org`
   - Create an API key and copy it

2. **Clone / open the project**

   ```bash
   cd "c:\Users\HP\Desktop\Java Sem-2 Project V2\ECHO"
   ```

3. **Configure the API key**

   Edit `resources/config.properties` and set:

   ```properties
   openrouteservice.api.key=YOUR_REAL_API_KEY_HERE
   ```

4. **Build and run**

   ```bash
   mvn clean javafx:run
   ```

## Project Structure (simplified)

- `pom.xml` – Maven config, JavaFX + org.json dependencies
- `src/` – Java sources
  - `Main.java` – JavaFX entrypoint
  - `controllers.*` – `MainController`, `ReportIncidentController`, `EvacuationNavigatorController`
  - `models.*` – `Incident`, `Route`, `Location`
  - `services.*` – `GeocodingService`, `RoutingService`, `IncidentStorageService`, `IncidentSafetyChecker`, `NotificationService`
  - `utils.*` – `HttpClientUtil`, `IDGenerator`, `Validator`
- `resources/`
  - `views/main.fxml`, `report.fxml`, `navigator.fxml`
  - `map.html` – Leaflet map embedded in JavaFX `WebView`
  - `styles/main.css` – emergency-themed styling
  - `config.properties` – contains OpenRouteService API key
- `data/incidents.json` – local persistent incident storage

## Notes

- All HTTP calls (Nominatim + OpenRouteService) are made off the JavaFX UI thread using `Task` in the controllers.
- Nominatim is called with a custom User-Agent as required by their usage policy.
- If routing fails (network/invalid key), the UI shows a friendly error dialog.

