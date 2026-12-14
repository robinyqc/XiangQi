package org.universe912.demo.match.gameevent;

import org.universe912.demo.board.Board;
import org.universe912.demo.board.Piece;
import org.universe912.demo.board.PieceType;
import org.universe912.demo.board.Position;
import org.universe912.demo.board.Side;
import org.universe912.demo.match.Game;
import org.universe912.demo.match.gameevent.content.GameStartedEventContent;
import org.universe912.demo.match.gameevent.proto.GameEvent;
import org.universe912.demo.match.gameevent.proto.GameEventType;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity 
@DiscriminatorValue("0")
public class GameStartedEvent extends GameEvent {
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "content", columnDefinition = "TEXT", nullable = false)
    private GameStartedEventContent content;

    @Override
    public boolean isBlocking() {
        return true;
    }

    @Override 
    public GameEventType eventType() {
        return GameEventType.GAME_STARTED;
    }

    @Override
    public void run(Board board) {
        board.copyFrom(initialBoard());
    }

    @Override
    public void revert(Board board) {
        board.copyFrom(new Board());
    }

    @Override
    public GameStartedEventContent content() {
        return content;
    }

    public static Board initialBoard() {
        Board board = new Board();
        setupSide(board, Side.BLACK, 0, 2, 3);
        setupSide(board, Side.RED, 9, 7, 6);
        return board;
    }

    private static void setupSide(Board board, Side side, int backRow, int cannonRow, int soldierRow) {
        PieceType[] lastRow = {
            PieceType.CHARIOT,
            PieceType.HORSE,
            PieceType.ELEPHANT,
            PieceType.ADVISOR,
            PieceType.GENERAL,
            PieceType.ADVISOR,
            PieceType.ELEPHANT,
            PieceType.HORSE,
            PieceType.CHARIOT
        };

        for (int column = 0; column < lastRow.length; column++) {
            board.setPieceAt(Position.of(backRow, column), Piece.of(lastRow[column], side));
        }

        board.setPieceAt(Position.of(cannonRow, 1), Piece.of(PieceType.CANNON, side));
        board.setPieceAt(Position.of(cannonRow, 7), Piece.of(PieceType.CANNON, side));

        for (int column = 0; column < 9; column += 2) {
            board.setPieceAt(Position.of(soldierRow, column), Piece.of(PieceType.SOLDIER, side));
        }
    }

    protected GameStartedEvent() {}

    public GameStartedEvent(Game game, long seq) {
        super(game, seq);
        this.content = new GameStartedEventContent();
    }
}

