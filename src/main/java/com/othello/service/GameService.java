package com.othello.service;

import com.othello.model.GameRoom;
import com.othello.model.Player;
import org.springframework.stereotype.Service;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class GameService {
    private final Map<String, GameRoom> gameRooms = new ConcurrentHashMap<>();
    private final Map<String, Player> players = new ConcurrentHashMap<>();
    private final Map<String, String> playerRoomMap = new ConcurrentHashMap<>();
    private GameRoom waitingRoom = null;
    
    public Player createPlayer(String sessionId, String name) {
        Player player = new Player(sessionId, name);
        players.put(sessionId, player);
        return player;
    }
    
    public GameRoom joinWaitingRoom(String playerId) {
        Player player = players.get(playerId);
        if (player == null) {
            System.out.println("플레이어를 찾을 수 없음: " + playerId);
            return null;
        }
        
        System.out.println("플레이어 " + player.getName() + " 대기방 참가 시도");
        
        // 대기방이 없으면 새로 생성
        if (waitingRoom == null) {
            System.out.println("새 대기방 생성");
            waitingRoom = new GameRoom("대기방");
            gameRooms.put(waitingRoom.getRoomId(), waitingRoom);
        }
        
        System.out.println("대기방 상태 - Player1: " + (waitingRoom.getPlayer1() != null) + 
                          ", Player2: " + (waitingRoom.getPlayer2() != null));
        
        // 플레이어를 대기방에 추가 시도
        if (waitingRoom.addPlayer(player)) {
            playerRoomMap.put(playerId, waitingRoom.getRoomId());
            System.out.println("플레이어 추가 성공. 현재 인원: " + 
                (waitingRoom.getPlayer1() != null ? 1 : 0) + 
                (waitingRoom.getPlayer2() != null ? 1 : 0));
            
            // 2명이 모이면 게임 시작
            if (waitingRoom.isFull()) {
                System.out.println("🎮 2명 모임! 게임 시작 준비");
                GameRoom currentGame = waitingRoom;
                currentGame.setStatus(GameRoom.GameStatus.IN_PROGRESS);
                waitingRoom = null; // 새로운 대기방을 위해 초기화
                return currentGame;
            } else {
                System.out.println("⏳ 첫 번째 플레이어 대기 중...");
                return waitingRoom;
            }
        } else {
            // 대기방이 가득 찬 경우
            System.out.println("❌ 대기방이 가득 참 - 접속 거부");
            return null;
        }
    }
    
    public void removePlayer(String sessionId) {
        String roomId = playerRoomMap.get(sessionId);
        if (roomId != null) {
            GameRoom room = gameRooms.get(roomId);
            if (room != null) {
                room.removePlayer(sessionId);
                
                // 방이 비었으면 완전히 제거
                if (room.getPlayer1() == null && room.getPlayer2() == null) {
                    gameRooms.remove(roomId);
                    System.out.println("빈 방 제거: " + roomId);
                }
            }
        }
        
        // 대기방에서도 제거
        if (waitingRoom != null) {
            waitingRoom.removePlayer(sessionId);
            if (waitingRoom.getPlayer1() == null && waitingRoom.getPlayer2() == null) {
                waitingRoom = null;
                System.out.println("대기방 초기화");
            }
        }
        
        players.remove(sessionId);
        playerRoomMap.remove(sessionId);
        System.out.println("플레이어 제거 완료: " + sessionId);
    }
    
    
    public GameRoom getRoom(String roomId) {
        return gameRooms.get(roomId);
    }
    
    
    public boolean makeMove(String roomId, String playerId, int row, int col) {
        GameRoom room = gameRooms.get(roomId);
        if (room == null) return false;
        
        Player currentPlayer = room.getCurrentPlayer();
        if (currentPlayer == null || !currentPlayer.getId().equals(playerId)) {
            return false;
        }
        
        room.updateActivity();
        return room.getBoard().makeMove(row, col);
    }
    
    public String getPlayerRoom(String playerId) {
        return playerRoomMap.get(playerId);
    }
    
}