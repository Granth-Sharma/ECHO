import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Properties;

public class TestRoute {
    public static void main(String[] args) throws Exception {
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(Paths.get("c:/Users/HP/Desktop/Java Sem-2 Project V2/ECHO/resources/config.properties"))) {
            props.load(in);
        }
        String apiKey = props.getProperty("openrouteservice.api.key");
        
        // India Gate
        String startLat = "28.6129";
        String startLng = "77.2295";
        
        // Bennett
        String endLat = "28.4506";
        String endLng = "77.5843";

        HttpClient client = HttpClient.newHttpClient();
        
        JSONObject body = new JSONObject();
        JSONArray coords = new JSONArray();
        
        JSONArray start = new JSONArray();
        start.put(Double.parseDouble(startLng));
        start.put(Double.parseDouble(startLat));
        
        JSONArray end = new JSONArray();
        end.put(Double.parseDouble(endLng));
        end.put(Double.parseDouble(endLat));
        
        coords.put(start);
        coords.put(end);
        body.put("coordinates", coords);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://api.openrouteservice.org/v2/directions/driving-car"))
                .header("Authorization", apiKey)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        System.out.println("Response Status Code: " + response.statusCode());
        System.out.println("Response: " + response.body().substring(0, Math.min(200, response.body().length())));
    }
}
