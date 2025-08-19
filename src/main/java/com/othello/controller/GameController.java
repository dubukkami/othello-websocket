package com.othello.controller;

import com.othello.model.GameRoom;
import com.othello.model.OthelloBoard;
import com.othello.model.Player;
import com.othello.service.GameService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.stereotype.Controller;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;
import java.util.HashMap;
import java.util.Map;

@Controller
public class GameController {
    
    @Autowired
    private GameService gameService;
    
    @Autowired
    private SimpMessagingTemplate messagingTemplate;
    
    // 플레이어 연결
    @MessageMapping("/connect")
    @SendToUser("/topic/connected")
    public Map<String, Object> connect(@Header("simpSessionId") String sessionId, 
                                       @Payload Map<String, String> payload) {
        String playerName = payload.get("name");
        System.out.println("=== 플레이어 연결 요청 ===");
        System.out.println("세션 ID: " + sessionId);
        System.out.println("플레이어 이름: " + playerName);
        
        Player player = gameService.createPlayer(sessionId, playerName);
        System.out.println("플레이어 생성 완료: " + player.getId());
        
        // 자동으로 대기방에 추가
        GameRoom room = gameService.joinWaitingRoom(sessionId);
        System.out.println("대기방 참가 결과: " + (room != null ? "성공" : "실패"));
        
        Map<String, Object> response = new HashMap<>();
        
        if (room == null) {
            // 게임이 진행 중이어서 접속 불가
            response.put("status", "rejected");
            response.put("message", "현재 게임이 진행 중입니다. 잠시 후 다시 시도해주세요.");
            gameService.removePlayer(sessionId); // 플레이어 정보 삭제
            System.out.println("❌ 플레이어 접속 거부: " + playerName);
        } else {
            response.put("playerId", player.getId());
            response.put("playerName", player.getName());
            response.put("status", "connected");
            
            System.out.println("📋 방 상태 확인: 가득참=" + room.isFull() + 
                              ", Player1=" + (room.getPlayer1() != null ? room.getPlayer1().getName() : "null") +
                              ", Player2=" + (room.getPlayer2() != null ? room.getPlayer2().getName() : "null"));
            
            if (room.isFull()) {
                // 2명이 모였으므로 게임 시작
                System.out.println("🎮 게임 시작! 방 ID: " + room.getRoomId());
                System.out.println("👤 플레이어1: " + room.getPlayer1().getName() + " (ID: " + room.getPlayer1().getId() + ")");
                System.out.println("👤 플레이어2: " + room.getPlayer2().getName() + " (ID: " + room.getPlayer2().getId() + ")");
                
                // 두 번째 플레이어의 연결 응답에서는 waiting을 false로 설정
                response.put("waiting", false);
                response.put("message", "게임이 시작됩니다!");
                
                // 게임 시작
                startGameDelayed(room);
            } else {
                // 대기 중
                response.put("waiting", true);
                response.put("message", "다른 플레이어를 기다리는 중...");
                System.out.println("⏳ 플레이어 " + playerName + " 대기 중...");
            }
        }
        
        return response;
    }
    
    private void startGameDelayed(GameRoom room) {
        new Thread(() -> {
            try {
                Thread.sleep(500); // 0.5초 대기 후 게임 시작
                startGame(room);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }).start();
    }
    
    private void startGame(GameRoom room) {
        System.out.println("=== 게임 시작 ===");
        System.out.println("방 ID: " + room.getRoomId());
        System.out.println("플레이어1: " + room.getPlayer1().getName() + " (ID: " + room.getPlayer1().getId() + ")");
        System.out.println("플레이어2: " + room.getPlayer2().getName() + " (ID: " + room.getPlayer2().getId() + ")");
        
        Map<String, Object> gameStartMessage = createGameStartMessage(room);
        
        System.out.println("브로드캐스트 전송: " + gameStartMessage);
        messagingTemplate.convertAndSend("/topic/game-events", gameStartMessage);
        System.out.println("게임 시작 메시지 전송 완료");
    }
    
    private Map<String, Object> createGameStartMessage(GameRoom room) {
        Map<String, Object> message = new HashMap<>();
        message.put("type", "GAME_START");
        message.put("roomId", room.getRoomId());
        message.put("board", room.getBoard().getBoard());
        message.put("currentPlayer", room.getBoard().getCurrentPlayer());
        message.put("validMoves", room.getBoard().getValidMoves());
        message.put("player1Id", room.getPlayer1().getId());
        message.put("player2Id", room.getPlayer2().getId());
        message.put("player1Name", room.getPlayer1().getName());
        message.put("player2Name", room.getPlayer2().getName());
        return message;
    }
    
    
    // 게임 이동
    @MessageMapping("/game/move")
    public void makeMove(@Header("simpSessionId") String sessionId,
                        @Payload Map<String, Object> payload) {
        String roomId = gameService.getPlayerRoom(sessionId);
        if (roomId == null) return;
        
        int row = (int) payload.get("row");
        int col = (int) payload.get("col");
        
        if (gameService.makeMove(roomId, sessionId, row, col)) {
            GameRoom room = gameService.getRoom(roomId);
            OthelloBoard board = room.getBoard();
            
            Map<String, Object> update = new HashMap<>();
            update.put("type", "GAME_UPDATE");
            update.put("roomId", roomId);
            update.put("board", board.getBoard());
            update.put("currentPlayer", board.getCurrentPlayer());
            update.put("blackCount", board.getBlackCount());
            update.put("whiteCount", board.getWhiteCount());
            update.put("lastMove", Map.of("row", row, "col", col));
            update.put("validMoves", board.getValidMoves());
            
            if (board.isGameOver()) {
                update.put("gameOver", true);
                update.put("winner", board.getBlackCount() > board.getWhiteCount() ? "BLACK" : 
                                     board.getBlackCount() < board.getWhiteCount() ? "WHITE" : "DRAW");
                room.setStatus(GameRoom.GameStatus.FINISHED);
            }
            
            // 모든 클라이언트에게 업데이트 브로드캐스트
            messagingTemplate.convertAndSend("/topic/game-events", update);
        } else {
            messagingTemplate.convertAndSendToUser(
                sessionId, "/topic/error",
                Map.of("message", "Invalid move"));
        }
    }
    
    @EventListener
    public void handleWebSocketDisconnectListener(SessionDisconnectEvent event) {
        String sessionId = event.getSessionId();
        System.out.println("플레이어 연결 해제: " + sessionId);
        
        String roomId = gameService.getPlayerRoom(sessionId);
        if (roomId != null) {
            handlePlayerDisconnectionInGame(sessionId, roomId);
        } else {
            // 대기 중이던 플레이어 정리
            gameService.removePlayer(sessionId);
        }
    }
    
    private void handlePlayerDisconnectionInGame(String sessionId, String roomId) {
        GameRoom room = gameService.getRoom(roomId);
        if (room == null) return;
        
        Player opponent = findOpponent(room, sessionId);
        if (opponent != null) {
            notifyOpponentDisconnection(opponent.getName(), roomId);
        }
        
        // 방 정리
        gameService.removePlayer(sessionId);
        System.out.println("방 정리 완료");
    }
    
    private Player findOpponent(GameRoom room, String sessionId) {
        if (room.getPlayer1() != null && room.getPlayer1().getId().equals(sessionId)) {
            return room.getPlayer2();
        } else if (room.getPlayer2() != null && room.getPlayer2().getId().equals(sessionId)) {
            return room.getPlayer1();
        }
        return null;
    }
    
    private void notifyOpponentDisconnection(String opponentName, String roomId) {
        Map<String, Object> disconnectMessage = new HashMap<>();
        disconnectMessage.put("type", "OPPONENT_DISCONNECTED");
        disconnectMessage.put("message", "상대방이 게임을 떠났습니다. 연결을 종료합니다.");
        disconnectMessage.put("roomId", roomId);
        disconnectMessage.put("forceDisconnect", true);
        
        System.out.println("연결 해제 알림 전송: " + disconnectMessage);
        messagingTemplate.convertAndSend("/topic/game-events", disconnectMessage);
        System.out.println("상대방(" + opponentName + ")에게 연결 해제 알림 및 강제 종료 신호 전송 완료");
    }
    
}