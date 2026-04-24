import java.net.URI;
import java.net.http.*;
import java.util.*;

class QuizLeaderboard {
    private static final String BASE_URL = "https://devapigw.vidalhealthtpa.com/srm-quiz-task";
    private static final String REG_NO = "YOUR_REG_NO"; // Replace with your actual Reg No

    public static void main(String[] args) throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        
        // 1. Use a Set to track unique (roundId + participant) keys [cite: 13, 63]
        Set<String> processedEvents = new HashSet<>();
        // 2. Use a Map to aggregate scores per participant [cite: 14]
        Map<String, Integer> scores = new HashMap<>();

        // 3. Poll the API 10 times (0-9) [cite: 11, 23, 68]
        for (int i = 0; i < 10; i++) {
            System.out.println("Polling index: " + i);
            String url = BASE_URL + "/quiz/messages?regNo=" + REG_NO + "&poll=" + i;
            
            HttpRequest request = HttpRequest.newBuilder().uri(URI.create(url)).GET().build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            // Note: You'll need a JSON library like Jackson or Gson here to parse the response
            // For now, imagine we extract 'events' from the JSON [cite: 32]
            processResponse(response.body(), processedEvents, scores);

            // 4. Mandatory 5-second delay between polls 
            if (i < 9) Thread.sleep(5000); 
        }

        // 5. Submit the final leaderboard 
        submitResults(client, scores);
    }

    private static void processResponse(String json, Set<String> processedEvents, Map<String, Integer> scores) {
        // Logic: Create key (roundId + participant) [cite: 13]
        // If processedEvents.add(key) returns true, it's new -> add score to Map [cite: 65, 66]
    }

    private static void submitResults(HttpClient client, Map<String, Integer> scores) {
        // Logic to submit results
    }
}