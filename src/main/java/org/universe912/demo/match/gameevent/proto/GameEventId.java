package org.universe912.demo.match.gameevent.proto;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable 
public record GameEventId(
    @Column(name = "game_id") long gameId,
    @Column(name = "seq") long seq
) {}
