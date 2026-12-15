package edu.hitsz.infrastructure.network;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import edu.hitsz.domain.gameplay.GameDifficulty;
import edu.hitsz.domain.record.Record;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/** 云排行榜只使用 HTTP，不会触发联机匹配。回调均在 OkHttp 工作线程执行。 */
public final class RankApiClient {
    private static final Gson GSON = new Gson();
    private static final OkHttpClient CLIENT = new OkHttpClient.Builder()
            .callTimeout(8, TimeUnit.SECONDS)
            .followRedirects(false)
            .build();
    private final HttpUrl url;

    public RankApiClient(String host) {
        url = new HttpUrl.Builder().scheme("http").host(host).port(8080)
                .addPathSegments("api/ranks").build();
    }

    public interface Result<T> {
        void complete(T value, String error);
    }

    private interface Decoder<T> {
        T decode(String json);
    }

    private static class Entry {
        String name;
        Integer score;
        Long createdAt;
    }

    public Call upload(String name, int score, GameDifficulty difficulty, Result<Boolean> result) {
        JsonObject data = new JsonObject();
        data.addProperty("name", name);
        data.addProperty("score", score);
        data.addProperty("difficulty", difficulty.name());
        RequestBody body = RequestBody.create(GSON.toJson(data), MediaType.get("application/json; charset=utf-8"));
        Request request = new Request.Builder().url(url).post(body).build();
        return send(request, json -> GSON.fromJson(json, JsonObject.class).get("updated").getAsBoolean(), result);
    }

    public Call query(GameDifficulty difficulty, String mode, Result<List<Record>> result) {
        HttpUrl target = url.newBuilder().addQueryParameter("difficulty", difficulty.name()).build();
        Request request = new Request.Builder().url(target).get().build();
        return send(request, json -> {
            SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA);
            List<Record> records = new ArrayList<>();
            for (Entry row : GSON.fromJson(json, Entry[].class)) {
                if (row.name == null || row.score == null || row.score < 0 || row.createdAt == null) {
                    throw new IllegalArgumentException();
                }
                records.add(new Record(row.name, row.score, format.format(new Date(row.createdAt)), mode));
            }
            return records;
        }, result);
    }

    private <T> Call send(Request request, Decoder<T> decoder, Result<T> result) {
        Call call = CLIENT.newCall(request);
        call.enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException exception) {
                // 超时也会触发取消，过期查询由 ViewModel 按请求序号过滤。
                result.complete(null, "请检查服务器地址和 8080 端口");
            }

            @Override public void onResponse(Call call, Response response) {
                try (response) {
                    if (!response.isSuccessful() || response.body() == null) {
                        result.complete(null, response.code() == 400 ? "请检查昵称和分数" : "服务异常，HTTP " + response.code());
                        return;
                    }
                    result.complete(decoder.decode(response.body().string()), null);
                } catch (IOException | RuntimeException exception) {
                    result.complete(null, "无法读取排行榜响应");
                }
            }
        });
        return call;
    }
}
