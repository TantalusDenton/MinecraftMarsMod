package com.tantalus.biomod.reactor;

import com.google.gson.JsonObject;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.crafting.CraftingHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * One batch in the bioreactor. This is an ordinary datapack recipe type (biomod:bioreaction), so packs can add
 * reactions without code. Water and protons come from the aqueous medium and are only listed in the equation.
 */
public record BioreactionRecipe(ResourceLocation id, String title, String equation, boolean schematic, List<Feed> feeds,
                                Ingredient catalyst, int atp, int ticks, boolean light, boolean aerated,
                                List<ItemStack> results, String note) implements Recipe<Container> {
    public record Feed(Ingredient ingredient, int count) {}

    public static final int INPUTS = 6, OUTPUTS = 4;

    public BioreactionRecipe {
        if (feeds.isEmpty() || feeds.size() > INPUTS || results.isEmpty() || results.size() > OUTPUTS)
            throw new IllegalArgumentException("Bioreaction " + id + " needs 1-6 ingredients and 1-4 results");
        if (ticks < 1 || Math.abs(atp) > BioreactorBlockEntity.ATP_MAX) throw new IllegalArgumentException("Bad ticks or atp in " + id);
    }

    @Override public boolean matches(Container container, Level level) { return false; } // selected in the reactor's own menu
    @Override public ItemStack assemble(Container container, RegistryAccess access) { return results.get(0).copy(); }
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(RegistryAccess access) { return results.get(0); }
    @Override public ResourceLocation getId() { return id; }
    @Override public RecipeSerializer<?> getSerializer() { return ReactorContent.SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return ReactorContent.RECIPE_TYPE.get(); }
    @Override public boolean isSpecial() { return true; } // keeps it out of the vanilla recipe book

    public static final class Serializer implements RecipeSerializer<BioreactionRecipe> {
        @Override public BioreactionRecipe fromJson(ResourceLocation id, JsonObject json) {
            List<Feed> feeds = new ArrayList<>();
            for (var e : GsonHelper.getAsJsonArray(json, "ingredients")) {
                JsonObject o = e.getAsJsonObject();
                feeds.add(new Feed(Ingredient.fromJson(o.has("any") ? o.get("any") : o), GsonHelper.getAsInt(o, "count", 1)));
            }
            List<ItemStack> results = new ArrayList<>();
            for (var e : GsonHelper.getAsJsonArray(json, "results")) results.add(CraftingHelper.getItemStack(e.getAsJsonObject(), true));
            return new BioreactionRecipe(id, GsonHelper.getAsString(json, "title", id.getPath()), GsonHelper.getAsString(json, "equation"),
                    GsonHelper.getAsBoolean(json, "schematic", false), feeds,
                    json.has("catalyst") ? Ingredient.fromJson(json.get("catalyst")) : Ingredient.EMPTY,
                    GsonHelper.getAsInt(json, "atp", 0), GsonHelper.getAsInt(json, "ticks", 100),
                    GsonHelper.getAsBoolean(json, "light", false), GsonHelper.getAsBoolean(json, "aerated", false),
                    results, GsonHelper.getAsString(json, "note", ""));
        }

        @Override public BioreactionRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf b) {
            String title = b.readUtf(), equation = b.readUtf();
            boolean schematic = b.readBoolean();
            List<Feed> feeds = b.readList(x -> new Feed(Ingredient.fromNetwork(x), x.readVarInt()));
            Ingredient catalyst = Ingredient.fromNetwork(b);
            return new BioreactionRecipe(id, title, equation, schematic, feeds, catalyst, b.readInt(), b.readVarInt(),
                    b.readBoolean(), b.readBoolean(), b.readList(FriendlyByteBuf::readItem), b.readUtf());
        }

        @Override public void toNetwork(FriendlyByteBuf b, BioreactionRecipe r) {
            b.writeUtf(r.title);
            b.writeUtf(r.equation);
            b.writeBoolean(r.schematic);
            b.writeCollection(r.feeds, (x, f) -> { f.ingredient.toNetwork(x); x.writeVarInt(f.count); });
            r.catalyst.toNetwork(b);
            b.writeInt(r.atp);
            b.writeVarInt(r.ticks);
            b.writeBoolean(r.light);
            b.writeBoolean(r.aerated);
            b.writeCollection(r.results, FriendlyByteBuf::writeItem);
            b.writeUtf(r.note);
        }
    }

    @Override public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.create();
        feeds.forEach(f -> list.add(f.ingredient));
        return list;
    }
}
