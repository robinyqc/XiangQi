package org.universe912.demo.match.gameevent.content;

import org.universe912.demo.board.Displacement;

public record ChessMovedEventContent(
    Displacement displacement
) {}
