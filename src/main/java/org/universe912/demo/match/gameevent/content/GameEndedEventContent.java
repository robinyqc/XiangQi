package org.universe912.demo.match.gameevent.content;

import org.universe912.demo.board.Side;

public record GameEndedEventContent(
    Side winSide
) {}
