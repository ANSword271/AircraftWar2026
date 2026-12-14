package edu.hitsz.presentation.online;

import edu.hitsz.application.game.GameDifficulty;

/**
 * 联网大厅经过校验的输入参数。
 */
public final class OnlineLobbyInput {

    private static final int MAX_NAME_LENGTH = 16;

    private final String playerName;
    private final String serverHost;
    private final int serverPort;
    private final GameDifficulty difficulty;

    private OnlineLobbyInput(
            String playerName,
            String serverHost,
            int serverPort,
            GameDifficulty difficulty
    ) {
        this.playerName = playerName;
        this.serverHost = serverHost;
        this.serverPort = serverPort;
        this.difficulty = difficulty;
    }

    /**
     * 联网大厅参数统一接口，进行合法性校验后再创建对象
     */
    public static OnlineLobbyInput parse(
            String playerName,
            String serverHost,
            String serverPort,
            GameDifficulty difficulty
    ) {
        String normalizedName = playerName == null ? "" : playerName.trim();
        if (normalizedName.isEmpty()) {
            throw new IllegalArgumentException("请输入玩家昵称");
        }
        if (normalizedName.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("昵称不能超过 16 个字符");
        }

        String normalizedHost = serverHost == null ? "" : serverHost.trim();
        if (normalizedHost.isEmpty()) {
            throw new IllegalArgumentException("请输入服务器地址");
        }
        if (normalizedHost.contains(" ")) {
            throw new IllegalArgumentException("服务器地址不能包含空格");
        }

        final int parsedPort;
        try {
            parsedPort = Integer.parseInt(serverPort == null ? "" : serverPort.trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("端口必须是 1 到 65535 之间的整数");
        }
        if (parsedPort < 1 || parsedPort > 65_535) {
            throw new IllegalArgumentException("端口必须是 1 到 65535 之间的整数");
        }
        if (difficulty == null) {
            throw new IllegalArgumentException("请选择对战难度");
        }

        return new OnlineLobbyInput(
                normalizedName,
                normalizedHost,
                parsedPort,
                difficulty
        );
    }

    public String getPlayerName() {
        return playerName;
    }

    public String getServerHost() {
        return serverHost;
    }

    public int getServerPort() {
        return serverPort;
    }

    public GameDifficulty getDifficulty() {
        return difficulty;
    }
}
