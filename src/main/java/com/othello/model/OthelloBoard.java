package com.othello.model;

import java.util.ArrayList;
import java.util.List;

public class OthelloBoard {
    public static final int BOARD_SIZE = 8;
    public static final int EMPTY = 0;
    public static final int BLACK = 1;
    public static final int WHITE = 2;
    
    private int[][] board;
    private int currentPlayer;
    private int blackCount;
    private int whiteCount;
    
    public OthelloBoard() {
        initializeBoard();
    }
    
    private void initializeBoard() {
        board = new int[BOARD_SIZE][BOARD_SIZE];
        // 초기 위치에 돌 배치
        board[3][3] = WHITE;
        board[3][4] = BLACK;
        board[4][3] = BLACK;
        board[4][4] = WHITE;
        currentPlayer = BLACK;
        updateCounts();
    }
    
    public boolean makeMove(int row, int col) {
        if (!isValidMove(row, col, currentPlayer)) {
            return false;
        }
        
        board[row][col] = currentPlayer;
        flipPieces(row, col, currentPlayer);
        currentPlayer = (currentPlayer == BLACK) ? WHITE : BLACK;
        
        // 다음 플레이어가 둘 수 있는 수가 없으면 패스
        if (!hasValidMoves(currentPlayer)) {
            currentPlayer = (currentPlayer == BLACK) ? WHITE : BLACK;
            if (!hasValidMoves(currentPlayer)) {
                // 게임 종료
                currentPlayer = 0;
            }
        }
        
        updateCounts();
        return true;
    }
    
    public boolean isValidMove(int row, int col, int player) {
        if (row < 0 || row >= BOARD_SIZE || col < 0 || col >= BOARD_SIZE) {
            return false;
        }
        if (board[row][col] != EMPTY) {
            return false;
        }
        
        // 8방향 확인
        int[][] directions = {{-1,-1}, {-1,0}, {-1,1}, {0,-1}, {0,1}, {1,-1}, {1,0}, {1,1}};
        
        for (int[] dir : directions) {
            if (canFlipInDirection(row, col, dir[0], dir[1], player)) {
                return true;
            }
        }
        return false;
    }
    
    private boolean canFlipInDirection(int row, int col, int dRow, int dCol, int player) {
        int opponent = (player == BLACK) ? WHITE : BLACK;
        int r = row + dRow;
        int c = col + dCol;
        boolean foundOpponent = false;
        
        while (r >= 0 && r < BOARD_SIZE && c >= 0 && c < BOARD_SIZE) {
            if (board[r][c] == EMPTY) {
                return false;
            }
            if (board[r][c] == opponent) {
                foundOpponent = true;
            } else if (board[r][c] == player && foundOpponent) {
                return true;
            } else {
                return false;
            }
            r += dRow;
            c += dCol;
        }
        return false;
    }
    
    private void flipPieces(int row, int col, int player) {
        int[][] directions = {{-1,-1}, {-1,0}, {-1,1}, {0,-1}, {0,1}, {1,-1}, {1,0}, {1,1}};
        
        for (int[] dir : directions) {
            if (canFlipInDirection(row, col, dir[0], dir[1], player)) {
                flipInDirection(row, col, dir[0], dir[1], player);
            }
        }
    }
    
    private void flipInDirection(int row, int col, int dRow, int dCol, int player) {
        int r = row + dRow;
        int c = col + dCol;
        
        while (r >= 0 && r < BOARD_SIZE && c >= 0 && c < BOARD_SIZE && board[r][c] != player) {
            board[r][c] = player;
            r += dRow;
            c += dCol;
        }
    }
    
    public boolean hasValidMoves(int player) {
        for (int i = 0; i < BOARD_SIZE; i++) {
            for (int j = 0; j < BOARD_SIZE; j++) {
                if (isValidMove(i, j, player)) {
                    return true;
                }
            }
        }
        return false;
    }
    
    public List<Move> getValidMoves() {
        List<Move> validMoves = new ArrayList<>();
        for (int i = 0; i < BOARD_SIZE; i++) {
            for (int j = 0; j < BOARD_SIZE; j++) {
                if (isValidMove(i, j, currentPlayer)) {
                    validMoves.add(new Move(i, j));
                }
            }
        }
        return validMoves;
    }
    
    private void updateCounts() {
        blackCount = 0;
        whiteCount = 0;
        for (int i = 0; i < BOARD_SIZE; i++) {
            for (int j = 0; j < BOARD_SIZE; j++) {
                if (board[i][j] == BLACK) blackCount++;
                else if (board[i][j] == WHITE) whiteCount++;
            }
        }
    }
    
    public int[][] getBoard() { return board; }
    public int getCurrentPlayer() { return currentPlayer; }
    public int getBlackCount() { return blackCount; }
    public int getWhiteCount() { return whiteCount; }
    public boolean isGameOver() { return currentPlayer == 0; }
    
    public static class Move {
        public final int row;
        public final int col;
        
        public Move(int row, int col) {
            this.row = row;
            this.col = col;
        }
    }
}