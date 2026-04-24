import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.*;
import org.json.JSONArray; 
import org.json.JSONObject;

class QuizLeaderboardSolution {
    // API Details [cite: 19, 20, 38]
    private static final String BASE_URL = "https://devapigw.vidalhealthtpa.com/srm-quiz-task";
    private static final String REG_NO = "2024CS101"; // Replace with your actual Reg No

    public static void main(String[] args) throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        
        // Handling Duplicate API Response Data: (roundId + participant) [cite: 13, 69]
        Set<String> uniqueEventTracker = new HashSet<>();
        Map<String, Integer> participantAggregator = new HashMap<>();

        // Requirement: 10 polls must be executed [cite: 68]
        for (int pollIndex = 0; pollIndex <= 9; pollIndex++) {
            System.out.println("Executing Poll: " + pollIndex);
            
            // Request: GET /quiz/messages?regNo=...&poll=... [cite: 26]
            String getUrl = BASE_URL + "/quiz/messages?regNo=" + REG_NO + "&poll=" + pollIndex;
            HttpRequest getRequest = HttpRequest.newBuilder().uri(URI.create(getUrl)).GET().build();
            
            HttpResponse<String> response = client.send(getRequest, HttpResponse.BodyHandlers.ofString());
            JSONObject data = new JSONObject(response.body());
            JSONArray events = data.getJSONArray("events");

            // Deduplication Logic [cite: 56-66]
            for (int i = 0; i < events.length(); i++) {
                JSONObject event = events.getJSONObject(i);
                String roundId = event.getString("roundId");
                String name = event.getString("participant");
                int score = event.getInt("score");

                String dedupeKey = roundId + name; 

                if (uniqueEventTracker.add(dedupeKey)) { // Returns true if not previously seen
                    participantAggregator.put(name, participantAggregator.getOrDefault(name, 0) + score);
                }
            }

            // Requirement: Mandatory delay of 5 seconds 
            if (pollIndex < 9) {
                System.out.println("Waiting 5 seconds...");
                Thread.sleep(5000);
            }
        }

        // Final Leaderboard Generation [cite: 14, 15]
        List<Map.Entry<String, Integer>> sortedLeaderboard = new ArrayList<>(participantAggregator.entrySet());
        sortedLeaderboard.sort((a, b) -> b.getValue().compareTo(a.getValue()));

        submitFinalLeaderboard(client, sortedLeaderboard);
    }

    private static void submitFinalLeaderboard(HttpClient client, List<Map.Entry<String, Integer>> leaderboard) throws Exception {
        JSONObject payload = new JSONObject();
        payload.put("regNo", REG_NO);
        
        JSONArray boardArray = new JSONArray();
        for (Map.Entry<String, Integer> entry : leaderboard) {
            boardArray.put(new JSONObject().put("participant", entry.getKey()).put("totalScore", entry.getValue()));
        }
        payload.put("leaderboard", boardArray);

        // Requirement: Submit only once 
        HttpRequest postRequest = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/quiz/submit"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload.toString()))
                .build();

        HttpResponse<String> postResponse = client.send(postRequest, HttpResponse.BodyHandlers.ofString());
        System.out.println("Submission Response: " + postResponse.body());
    }
}