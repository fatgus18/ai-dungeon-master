package com.rpgengine.aigame;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class GameService {

    @Autowired
    private GameStateRepository gameStateRepository;

    @Autowired
    private PlayerRepository playerRepository;

    @Value("${ai.api.key}")
    private String apiKey;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Transactional
    public GameState startNewGame(String playerName, String characterClass) {
        Player player = new Player();
        player.setName(playerName);
        player.setCharacterClass(characterClass);
        player.setHealth(100);
        player.setMaxHealth(100);
        player.setInventory("a rusty sword,a piece of bread");

        String initialPrompt = String.format(
            "You are a Dungeon Master for a text-based RPG. Create a starting scenario for a %s named %s. " +
            "Describe the initial location and present a simple, immediate quest. Keep the description to two paragraphs.",
            characterClass, playerName
        );

        String startingNarrative = callAi(initialPrompt);

        Player savedPlayer = playerRepository.save(player);

        GameState gameState = new GameState();
        gameState.setPlayer(savedPlayer);
        gameState.setStoryHistory(initialPrompt + "\n\n" + startingNarrative);
        gameState.setWorldStateSummary("The adventure is just beginning for " + playerName + ".");
        gameState.setCreatedAt(LocalDateTime.now());
        gameState.setLastUpdatedAt(LocalDateTime.now());

        return gameStateRepository.save(gameState);
    }

    @Transactional
    public String processPlayerAction(Long gameId, String playerAction) {
        GameState gameState = gameStateRepository.findById(gameId)
                .orElseThrow(() -> new IllegalArgumentException("Game not found with ID: " + gameId));

        Player player = gameState.getPlayer();
        String prompt = buildGamePrompt(gameState, player, playerAction);
        String aiJsonResponse = callAi(prompt);

        try {
            GeminiDto.GameApiResponse response = objectMapper.readValue(aiJsonResponse, GeminiDto.GameApiResponse.class);
            
            player.setHealth(response.playerStateChanges().health());
            player.setInventory(response.playerStateChanges().inventory());

            gameState.setWorldStateSummary(response.worldStateSummary());
            String newHistory = gameState.getStoryHistory() + "\n\n> " + playerAction + "\n\n" + response.narrative();
            gameState.setStoryHistory(newHistory);
            gameState.setLastUpdatedAt(LocalDateTime.now());

            gameStateRepository.save(gameState);

            return response.narrative();

        } catch (Exception e) {
            e.printStackTrace();
            return "The Dungeon Master seems confused by your action. Please try something else.";
        }
    }

    private String buildGamePrompt(GameState gameState, Player player, String playerAction) {
        return String.format(
            """
            You are a Dungeon Master for a text-based RPG. Continue the story based on the player's action.
            STRICTLY follow all rules.

            RULES:
            1. Your entire response MUST be a single, valid JSON object that conforms to this structure: {"narrative": "...", "worldStateSummary": "...", "playerStateChanges": {"health": %d, "inventory": "..."}}.
            2. Do NOT include any text or formatting outside of this JSON object.
            3. The 'narrative' should describe what happens next in the story.
            4. The 'worldStateSummary' should be a concise, one-sentence summary of the current situation.
            5. The 'playerStateChanges' must reflect the player's new health and a comma-separated list of their inventory. If there are no changes, return the original values.

            CONTEXT:
            - World State Summary: %s
            - Player Name: %s
            - Player Class: %s
            - Player Health: %d/%d
            - Player Inventory: %s
            - Recent Story: ...%s

            PLAYER's ACTION:
            > %s
            """,
            player.getMaxHealth(),
            gameState.getWorldStateSummary(),
            player.getName(),
            player.getCharacterClass(),
            player.getHealth(),
            player.getMaxHealth(),
            player.getInventory(),
            gameState.getStoryHistory().substring(Math.max(0, gameState.getStoryHistory().length() - 1000)),
            playerAction
        );
    }

    private String callAi(String prompt) {
        RestTemplate restTemplate = new RestTemplate();
        String apiUrl = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash-latest:generateContent?key=" + apiKey;

        GeminiDto.Part part = new GeminiDto.Part(prompt);
        GeminiDto.Content content = new GeminiDto.Content(List.of(part));
        GeminiDto.GeminiRequest requestPayload = new GeminiDto.GeminiRequest(List.of(content));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<GeminiDto.GeminiRequest> entity = new HttpEntity<>(requestPayload, headers);

        GeminiDto.GeminiResponse geminiResponse = restTemplate.postForObject(apiUrl, entity, GeminiDto.GeminiResponse.class);

        if (geminiResponse != null && !geminiResponse.candidates().isEmpty()) {
            String rawText = geminiResponse.candidates().get(0).content().parts().get(0).text();
            return rawText.replace("```json", "").replace("```", "").trim();
        }

        throw new RuntimeException("Failed to get a valid response from the AI.");
    }
}