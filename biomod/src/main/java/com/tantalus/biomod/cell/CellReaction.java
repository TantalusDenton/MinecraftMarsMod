package com.tantalus.biomod.cell;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/** One balanced net reaction that a living cell block can run. Definitions live in cellular_reactions.json. */
public record CellReaction(String id, Map<Metabolite, Integer> in, Map<Metabolite, Integer> out, int atp,
                           boolean anaerobic, int light, Map<Metabolite, Integer> onlyBelow,
                           Map<Metabolite, Integer> onlyAbove, int atpFloor, String note) {
    private static final Map<String, CellReaction> ALL = load();

    public static Collection<CellReaction> all() { return ALL.values(); }

    public static CellReaction get(String id) {
        CellReaction r = ALL.get(id);
        if (r == null) throw new IllegalArgumentException("Unknown cell reaction " + id);
        return r;
    }

    public String equation() { return side(in) + " -> " + side(out); }

    private static String side(Map<Metabolite, Integer> m) {
        return m.entrySet().stream().map(e -> (e.getValue() == 1 ? "" : e.getValue() + " ") + e.getKey().formula)
                .collect(Collectors.joining(" + "));
    }

    private static Map<Metabolite, Integer> amounts(JsonObject o, String key) {
        Map<Metabolite, Integer> m = new EnumMap<>(Metabolite.class);
        if (o.has(key)) o.getAsJsonObject(key).entrySet().forEach(e -> m.put(Metabolite.byId(e.getKey()), e.getValue().getAsInt()));
        return m;
    }

    private static Map<String, CellReaction> load() {
        try (var in = CellReaction.class.getResourceAsStream("/data/biomod/chemistry/cellular_reactions.json")) {
            if (in == null) throw new IllegalStateException("Missing cellular reactions");
            JsonArray list = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray();
            Map<String, CellReaction> map = new LinkedHashMap<>();
            for (var element : list) {
                JsonObject o = element.getAsJsonObject();
                var r = new CellReaction(o.get("id").getAsString(), amounts(o, "in"), amounts(o, "out"),
                        o.has("atp") ? o.get("atp").getAsInt() : 0,
                        o.has("anaerobic") && o.get("anaerobic").getAsBoolean(),
                        o.has("light") ? o.get("light").getAsInt() : 0,
                        amounts(o, "only_below"), amounts(o, "only_above"),
                        o.has("atp_floor") ? o.get("atp_floor").getAsInt() : 0,
                        o.get("note").getAsString());
                if (map.put(r.id, r) != null) throw new IllegalArgumentException("Duplicate reaction " + r.id);
            }
            return map;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
