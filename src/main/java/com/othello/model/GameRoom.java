package com.othello.model;

import java.util.UUID;

public class GameRoom {
    private String roomId;
    private String roomName;
    private Player player1;
    private Player player2;
    private OthelloBoard board;
    private GameStatus status;
    private long lastActivity;
    
    public enum GameStatus {
        WAITING, IN_PROGRESS, FINISHED
    }
    
    public GameRoom(String roomName) {
        this.roomId = UUID.randomUUID().toString();
        this.roomName = roomName;
        this.board = new OthelloBoard();
        this.status = GameStatus.WAITING;
        this.lastActivity = System.currentTimeMillis();
    }
    
    public boolean addPlayer(Player player) {
        if (player1 == null) {
            player1 = player;
            player.setColor(OthelloBoard.BLACK);
            return true;
        } else if (player2 == null) {
            player2 = player;
            player.setColor(OthelloBoard.WHITE);
            status = GameStatus.IN_PROGRESS;
            return true;
        }
        return false;
    }
    
    public void removePlayer(String playerId) {
        if (player1 != null && player1.getId().equals(playerId)) {
            player1 = null;
        } else if (player2 != null && player2.getId().equals(playerId)) {
            player2 = null;
        }
        
        if (player1 == null && player2 == null) {
            status = GameStatus.FINISHED;
        } else {
            status = GameStatus.WAITING;
        }
    }
    
    public boolean isFull() {
        return player1 != null && player2 != null;
    }
    
    public Player getCurrentPlayer() {
        if (board.getCurrentPlayer() == OthelloBoard.BLACK) {
            return player1;
        } else if (board.getCurrentPlayer() == OthelloBoard.WHITE) {
            return player2;
        }
        return null;
    }
    
    public void updateActivity() {
        this.lastActivity = System.currentTimeMillis();
    }
    
    // Getters
    public String getRoomId() { return roomId; }
    public String getRoomName() { return roomName; }
    public Player getPlayer1() { return player1; }
    public Player getPlayer2() { return player2; }
    public OthelloBoard getBoard() { return board; }
    public GameStatus getStatus() { return status; }
    public long getLastActivity() { return lastActivity; }
    public void setStatus(GameStatus status) { this.status = status; }
}