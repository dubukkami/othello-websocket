package com.othello.model;

public class Player {
    private String id;
    private String name;
    private int color;
    private boolean ready;
    
    public Player(String id, String name) {
        this.id = id;
        this.name = name;
        this.ready = false;
    }
    
    public String getId() { return id; }
    public String getName() { return name; }
    public int getColor() { return color; }
    public void setColor(int color) { this.color = color; }
    public boolean isReady() { return ready; }
    public void setReady(boolean ready) { this.ready = ready; }
}