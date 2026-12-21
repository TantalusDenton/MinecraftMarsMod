package com.tantalus.marsmodterra.matter;
import java.util.Map;
import java.util.Objects;
/** SI reference properties; gameplay scales are deliberately separate. */
public record MatterDefinition(String id, String category, Map<String,Integer> composition,
    String state, Map<String,Double> si, String opticalBehavior, String crystalStructure,
    Evidence evidence, String provenance) {
    public enum Evidence { EXPERIMENTALLY_ESTABLISHED, THEORETICALLY_SUPPORTED, SPECULATIVE }
    public MatterDefinition {
        Objects.requireNonNull(id); Objects.requireNonNull(evidence); Objects.requireNonNull(provenance);
        if (!id.matches("[a-z0-9_]+") || composition == null || composition.isEmpty()
                || composition.values().stream().anyMatch(n -> n <= 0))
            throw new IllegalArgumentException("Invalid matter identity: " + id);
        composition = Map.copyOf(composition);
        si = java.util.Collections.unmodifiableMap(new java.util.LinkedHashMap<>(si));
        si.forEach((key,value) -> {
            if (value != null && (!Double.isFinite(value) || value < 0))
                throw new IllegalArgumentException("Invalid SI reference: " + key);
        });
    }
}
