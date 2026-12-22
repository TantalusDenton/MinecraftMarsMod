package com.tantalus.biomod.tool;

import com.tantalus.biomod.Biomod;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

import java.util.Locale;

/** Each mining tool is an enzyme (or acid) that only breaks its own substrate, listed in tags/blocks/substrate. */
public enum Enzyme {
    AMYLASE(250, 6), LIPASE(250, 6), TRYPSIN(300, 6), PEPSIN(300, 8), CELLULASE(250, 6),
    COLLAGENASE(250, 6), NUCLEASE(200, 6), LYSOZYME(200, 8), ACID_APPLICATOR(150, 8);

    public final int uses;
    public final float speed;
    public final TagKey<Block> substrate;

    Enzyme(int uses, float speed) {
        this.uses = uses;
        this.speed = speed;
        this.substrate = TagKey.create(Registries.BLOCK, Biomod.id("substrate/" + id()));
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }

    /** Real enzymes denature in heat; the acid applicator is a mineral acid and does not. */
    public boolean isProtein() { return this != ACID_APPLICATOR; }
}
