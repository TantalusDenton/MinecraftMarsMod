package com.tantalus.biomod.cell;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Every living block, the reactions its enzymes allow, and whether it can still divide. */
public enum CellKind {
    // No nucleus and no mitochondria: red cells live on glycolysis alone.
    RED_BLOOD_CELL(false, "lactic_fermentation"),
    NEUTROPHIL(false, "aerobic_respiration", "anaerobic_glycolysis", "respiratory_burst", "myeloperoxidase", "catalase"),
    MACROPHAGE(false, "aerobic_respiration", "anaerobic_glycolysis", "respiratory_burst", "catalase"),
    HELPER_T_CELL(true, "aerobic_respiration", "anaerobic_glycolysis"),
    B_CELL(true, "aerobic_respiration", "anaerobic_glycolysis"),
    PLATELET(false, "aerobic_respiration", "anaerobic_glycolysis"),
    ENDOTHELIAL_CELL(true, "aerobic_respiration", "anaerobic_glycolysis"),
    ENTEROCYTE(true, "starch_digestion", "protein_hydrolysis", "fat_hydrolysis", "aerobic_respiration", "anaerobic_glycolysis"),
    GASTRIC_PARIETAL_CELL(false, "aerobic_respiration", "anaerobic_glycolysis", "acid_secretion"),
    HEPATOCYTE(true, "catalase", "urea_cycle", "amino_acid_oxidation", "aerobic_respiration", "beta_oxidation",
            "gluconeogenesis", "glycogen_synthesis", "glycogen_breakdown"),
    MUSCLE_FIBER(false, "glycogen_breakdown", "aerobic_respiration", "beta_oxidation", "anaerobic_glycolysis", "glycogen_synthesis"),
    NEURON(false, "aerobic_respiration"),
    ADIPOCYTE(false, "lipolysis", "aerobic_respiration", "anaerobic_glycolysis"),
    STEM_CELL(true, "anaerobic_glycolysis", "aerobic_respiration"),
    PLANT_CELL(true, "photosynthesis", "aerobic_respiration", "glycogen_synthesis", "glycogen_breakdown"),
    YEAST_CELL(true, "aerobic_respiration", "alcoholic_fermentation"),
    BACTERIUM(false, "aerobic_respiration", "anaerobic_glycolysis"), // divides by itself, see ImmuneBehavior
    MITOCHONDRION(false, "pyruvate_oxidation", "beta_oxidation"),
    CHLOROPLAST(false, "photosynthesis"),
    LYSOSOME(false, "starch_digestion", "protein_hydrolysis", "fat_hydrolysis");

    /** Keeps the ability to enter mitosis. Terminally differentiated cells do not. */
    public final boolean divides;
    private final String[] reactionIds;
    private List<CellReaction> reactions;

    CellKind(boolean divides, String... reactionIds) {
        this.divides = divides;
        this.reactionIds = reactionIds;
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }

    public List<CellReaction> reactions() {
        if (reactions == null) reactions = Arrays.stream(reactionIds).map(CellReaction::get).toList();
        return reactions;
    }

    public boolean immune() {
        return this == NEUTROPHIL || this == MACROPHAGE || this == HELPER_T_CELL || this == B_CELL;
    }

    public boolean organelle() { return this == MITOCHONDRION || this == CHLOROPLAST || this == LYSOSOME; }
}
