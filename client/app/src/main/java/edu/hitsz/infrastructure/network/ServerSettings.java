package edu.hitsz.infrastructure.network;

import android.content.Context;

/** 对战和排行榜共用主机地址，端口相互独立。 */
public final class ServerSettings {
    public static final String PREFS = "online_battle_preferences";
    public static final String HOST = "server_host";

    private ServerSettings() {}

    public static String host(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(HOST, "10.0.2.2");
    }

    public static void saveHost(Context context, String host) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(HOST, host).apply();
    }
}
