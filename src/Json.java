import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

class Json {
    static String field(String json, String name) {
        try {
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            return root.has(name) && !root.get(name).isJsonNull() ? root.get(name).getAsString() : null;
        } catch (Exception e) { return null; }
    }
}
