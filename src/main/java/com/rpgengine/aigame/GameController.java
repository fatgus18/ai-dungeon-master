package com.rpgengine.aigame;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;


@RestController
@RequestMapping("/api/game")

public class GameController{

    @Autowired
    private GameService gameService;

    @PostMapping("/start")
    public ResponseEntity<GameResponse> startGame(@RequestBody NewGameRequest request){

        GameState newGame = gameService.startNewGame(request.playerName(), request.characterClass());
        return ResponseEntity.ok(new GameResponse(newGame.getId(), "Game started successfully. What do you do first?"));
    }

    @PostMapping("/{gameId}/action")
    public ResponseEntity<GameResponse> takeAction(
        @PathVariable Long gameId,
        @RequestBody PlayerActionRequest request){

            String response = gameService.processPlayerAction(gameId, request.action());
            return ResponseEntity.ok(new GameResponse(gameId, response));
        }
}

//Data transfer objects

record NewGameRequest(String playerName, String characterClass){} //expected JSON for game start
record PlayerActionRequest(String action) {} //expected JSON for player action
record GameResponse(Long gameId, String narrative) {} //expected JSON game state response
