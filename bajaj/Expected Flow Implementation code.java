import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.*;
import org.json.JSONArray; // You may need to add the 'org.json' library
import org.json.JSONObject;

class QuizIntegrator {
    private static final String REG_NO = "2024CS101"; // Use your actual RegNo [cite: 21]
    private static final String BASE_URL = "https://devapigw.vidalhealthtpa.com/srm-quiz-task"; // [cite: 19]

    public static void main(String[] args) throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        
        // Handling Duplicate API Response Data [cite: 56]
        // Strategy: (roundId + participant) must be unique [cite: 13]
        Set<String> seenEvents = new HashSet<>();
        Map<String, Integer> participantScores = new HashMap<>();

        // 1. Poll the validator API 10 times [cite: 11]
        for (int i = 0; i < 10; i++) {
            System.out.println("Processing Poll Index: " + i);
            
            // GET Request Details [cite: 20, 26]
            String getUrl = BASE_URL + "/quiz/messages?regNo=" + REG_NO + "&poll=" + i;
            HttpRequest getRequest = HttpRequest.newBuilder().uri(URI.create(getUrl)).GET().build();
            
            HttpResponse<String> response = client.send(getRequest, HttpResponse.BodyHandlers.ofString());
            JSONObject jsonResponse = new JSONObject(response.body());
            JSONArray events = jsonResponse.getJSONArray("events");

            // 2. Process and Deduplicate [cite: 13, 69]
            for (int j = 0; j < events.length(); j++) {
                JSONObject event = events.getJSONObject(j);
                String roundId = event.getString("roundId");
                String name = event.getString("participant");
                int score = event.getInt("score");

                String uniqueKey = roundId + "|" + name; // Logic for deduplication [cite: 13]

                if (!seenEvents.contains(uniqueKey)) {
                    seenEvents.add(uniqueKey);
                    participantScores.put(name, participantScores.getOrDefault(name, 0) + score);
                } else {
                    System.out.println("Ignored Duplicate: " + uniqueKey); // [cite: 65]
                }
            }

            // 3. Mandatory 5-second delay between polls 
            if (i < 9) Thread.sleep(5000);
        }

        // 4. Generate leaderboard sorted by totalScore [cite: 15]
        List<Map.Entry<String, Integer>> leaderboard = new ArrayList<>(participantScores.entrySet());
        leaderboard.sort((a, b) -> b.getValue().compareTo(a.getValue()));

        // 5. Submit leaderboard once 
        submitResults(client, leaderboard);
    }

    private static void submitResults(HttpClient client, List<Map.Entry<String, Integer>> leaderboard) throws Exception {
        JSONObject submission = new JSONObject();
        submission.put("regNo", REG_NO);
        
        JSONArray boardArray = new JSONArray();
        for (Map.Entry<String, Integer> entry : leaderboard) {
            JSONObject p = new JSONObject();
            p.put("participant", entry.getKey());
            p.put("totalScore", entry.getValue());
            boardArray.put(p);
        }
        submission.put("leaderboard", boardArray);

        // POST Request Details [cite: 38, 40]
        HttpRequest postRequest = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/quiz/submit"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(submission.toString()))
                .build();

        HttpResponse<String> postResponse = client.send(postRequest, HttpResponse.BodyHandlers.ofString());
        System.out.println("Final Result: " + postResponse.body()); // [cite: 48]
    }
}