package org.universe912.demo.board;

public enum PieceType {
    CHARIOT(0), 
    HORSE(1), 
    CANNON(2), 
    SOLDIER(3), 
    ADVISOR(4), 
    ELEPHANT(5), 
    GENERAL(6);
    private final int id;
    PieceType(int id) {
        this.id = id;
    }
    public int id() { return id; }
    public PieceType of(int id) {
        return switch(id) {
            case 0->CHARIOT;
            case 1->HORSE;
            case 2->CANNON;
            case 3->SOLDIER;
            case 4->ADVISOR;
            case 5->ELEPHANT;
            default->GENERAL;
        };
    }
}
