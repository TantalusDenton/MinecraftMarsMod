package com.tantalus.marsmodterra.matter;
import com.google.gson.Gson;
import com.ptmaterials.material.MaterialRegistry;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.LinkedHashMap;
public final class MatterCatalog {
    private static final Map<String,MatterDefinition> DEFINITIONS = load();
    private static Map<String,MatterDefinition> load() {
        try (var stream = MatterCatalog.class.getResourceAsStream("/data/marsmodterra/matter/water.json")) {
            if (stream == null) throw new IllegalStateException("Missing matter definitions");
            var definitions = new Gson().fromJson(new InputStreamReader(stream,StandardCharsets.UTF_8),
                    MatterDefinition[].class);
            var result = new LinkedHashMap<String,MatterDefinition>();
            for (var d : definitions)
                if (result.putIfAbsent(d.id(),d) != null) throw new IllegalArgumentException("Duplicate matter "+d.id());
            return Map.copyOf(result);
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
    }
    public static MatterDefinition get(String id) {
        var d = DEFINITIONS.get(id);
        if (d == null) throw new IllegalArgumentException("Unknown matter "+id);
        return d;
    }
    public static java.util.Set<String> ids() { return DEFINITIONS.keySet(); }
    public static void validateChemistry() {
        for (var d : DEFINITIONS.values()) for (var element : d.composition().keySet())
            if (MaterialRegistry.get(element) == null) throw new IllegalStateException("Missing Elementarium element "+element);
    }
    private MatterCatalog() {}
}
