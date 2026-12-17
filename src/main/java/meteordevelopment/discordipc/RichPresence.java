package meteordevelopment.discordipc;

import com.google.gson.JsonObject;

/** Mutable Meteor DiscordIPC 1.1 activity. No IPC resources belong to this object. */
public class RichPresence {
    private String details;
    private String state;
    private final JsonObject assets = new JsonObject();
    private final JsonObject timestamps = new JsonObject();

    public void setDetails(String value) { details = value; }
    public void setState(String value) { state = value; }

    public void setLargeImage(String key, String text) { image("large", key, text); }
    public void setSmallImage(String key, String text) { image("small", key, text); }

    private void image(String size, String key, String text) {
        field(assets, size + "_image", key);
        field(assets, size + "_text", text);
    }

    private static void field(JsonObject target, String key, String value) {
        if (value == null) target.remove(key);
        else target.addProperty(key, value);
    }

    public void setStart(long seconds) { timestamps.addProperty("start", seconds); }
    public void setEnd(long seconds) { timestamps.addProperty("end", seconds); }

    public JsonObject toJson() {
        var json = new JsonObject();
        field(json, "details", details);
        field(json, "state", state);
        if (!assets.isEmpty()) json.add("assets", assets.deepCopy());
        if (!timestamps.isEmpty()) json.add("timestamps", timestamps.deepCopy());
        return json;
    }

    public void clearText() { state = details = null; }

    String details() { return details; }
    String state() { return state; }
}
