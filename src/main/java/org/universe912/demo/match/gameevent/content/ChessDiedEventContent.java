package org.universe912.demo.match.gameevent.content;

import org.universe912.demo.board.PieceType;
import org.universe912.demo.board.Position;
import org.universe912.demo.board.Side;

public record ChessDiedEventContent(
    Position position,
    PieceType pieceType,
    Side side
) {}
