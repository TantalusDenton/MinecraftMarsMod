package com.tantalus.marsmodterra.matter;
import java.util.*;
import com.ptmaterials.material.MaterialRegistry;
public final class IsotopeCatalog {
    private static final Map<String,IsotopeDefinition> DATA=load();
    private static Map<String,IsotopeDefinition> load() {
        try(var stream=IsotopeCatalog.class.getResourceAsStream("/data/marsmodterra/matter/isotopes.json")) {
            if(stream==null) throw new IllegalStateException("Missing isotopes");
            var values=new com.google.gson.Gson().fromJson(new java.io.InputStreamReader(stream,
                java.nio.charset.StandardCharsets.UTF_8),IsotopeDefinition[].class);
            Map<String,IsotopeDefinition> result=new LinkedHashMap<>();
            for(var d:values) if(result.putIfAbsent(d.id(),d)!=null) throw new IllegalArgumentException("Duplicate isotope");
            return Collections.unmodifiableMap(result);
        } catch(java.io.IOException e) { throw new IllegalStateException(e); }
    }
    public static Collection<IsotopeDefinition> all() { return DATA.values(); }
    public static IsotopeDefinition get(String id) {
        var d=DATA.get(id); if(d==null) throw new IllegalArgumentException("Unknown isotope "+id); return d;
    }
    public static void validate() {
        for(var d:DATA.values()) {
            var element=MaterialRegistry.get(d.element());
            if(element==null || element.atomicNumber()!=d.protons()) throw new IllegalStateException("Element mismatch "+d.id());
        }
    }
    private IsotopeCatalog() {}
}
