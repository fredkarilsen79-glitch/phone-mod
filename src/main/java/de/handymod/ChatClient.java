package de.handymod;

import com.google.gson.*;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;

/** Spricht im Hintergrund mit dem Chat-Server, ohne das Spiel zu blockieren. */
public class ChatClient {
    public record Msg(String from, String to, String text, int photo) {}

    public final List<Msg> messages = new CopyOnWriteArrayList<>();
    public volatile List<String> online = List.of();
    public volatile String status = "Kein Server eingestellt";

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private ScheduledExecutorService exec;
    private String url, name, code, token;
    private long epoch, since;

    public synchronized void start(String url, String name, String code) {
        stop();
        messages.clear();
        online = List.of();
        token = null; epoch = 0; since = 0;
        if (url == null || url.isBlank()) { status = "Kein Server eingestellt"; return; }
        this.url = url.trim().replaceAll("/+$", "");
        this.name = name; this.code = code;
        status = "Verbinde...";
        exec = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "handymod-chat");
            t.setDaemon(true);
            return t;
        });
        exec.scheduleWithFixedDelay(this::poll, 0, 2, TimeUnit.SECONDS);
    }

    public synchronized void stop() {
        if (exec != null) exec.shutdownNow();
        exec = null;
    }

    public synchronized void send(String to, String text) {
        if (exec == null || text.isBlank()) return;
        exec.execute(() -> {
            JsonObject o = new JsonObject();
            o.addProperty("token", token);
            o.addProperty("to", to);
            o.addProperty("text", text);
            try {
                JsonObject r = post("/send", o);
                if (r.has("error")) status = r.get("error").getAsString();
                else poll();
            } catch (Exception e) { status = "Senden fehlgeschlagen"; }
        });
    }

    public synchronized void sendPhoto(String to, byte[] png) {
        if (exec == null) return;
        exec.execute(() -> {
            JsonObject o = new JsonObject();
            o.addProperty("token", token);
            o.addProperty("to", to);
            o.addProperty("data", Base64.getEncoder().encodeToString(png));
            try {
                JsonObject r = post("/photo", o);
                if (r.has("error")) status = r.get("error").getAsString();
                else poll();
            } catch (Exception e) { status = "Foto nicht gesendet"; }
        });
    }

    public synchronized void fetchPhoto(int id, java.util.function.Consumer<byte[]> done) {
        if (exec == null) return;
        exec.execute(() -> {
            JsonObject o = new JsonObject();
            o.addProperty("token", token);
            o.addProperty("id", id);
            try {
                JsonObject r = post("/get", o);
                if (r.has("error")) status = r.get("error").getAsString();
                else done.accept(Base64.getDecoder().decode(r.get("data").getAsString()));
            } catch (Exception e) { status = "Foto nicht geladen"; }
        });
    }

    private void poll() {
        try {
            if (token == null) {
                JsonObject o = new JsonObject();
                o.addProperty("name", name);
                o.addProperty("code", code);
                JsonObject r = post("/login", o);
                if (r.has("error")) { status = r.get("error").getAsString(); return; }
                token = r.get("token").getAsString();
            }
            JsonObject o = new JsonObject();
            o.addProperty("token", token);
            o.addProperty("epoch", epoch);
            o.addProperty("since", since);
            JsonObject r = post("/poll", o);
            if (r.has("error")) { token = null; status = r.get("error").getAsString(); return; }
            epoch = r.get("epoch").getAsLong();
            since = r.get("last").getAsLong();
            for (JsonElement el : r.getAsJsonArray("messages")) {
                JsonObject m = el.getAsJsonObject();
                messages.add(new Msg(m.get("from").getAsString(), m.get("to").getAsString(), m.get("text").getAsString(),
                        m.has("photo") ? m.get("photo").getAsInt() : 0));
            }
            while (messages.size() > 200) messages.remove(0);
            List<String> on = new ArrayList<>();
            for (JsonElement el : r.getAsJsonArray("online")) on.add(el.getAsString());
            online = on;
            status = "Online: " + on.size();
        } catch (Exception e) {
            status = "Server nicht erreichbar";
        }
    }

    private JsonObject post(String path, JsonObject body) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create(url + path))
                .timeout(Duration.ofSeconds(8))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                .build();
        return JsonParser.parseString(http.send(req, HttpResponse.BodyHandlers.ofString()).body()).getAsJsonObject();
    }
}
