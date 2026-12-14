package edu.hitsz.domain.online;

/**
 * 一场联机对局中的玩家成绩。
 */
public record PlayerResult(
        String playerId,
        String name,
        int score
) {
}
