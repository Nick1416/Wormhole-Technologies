package com.nick1416.wormholetech.mode;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.util.JsonUtils;
import net.minecraftforge.common.crafting.IConditionFactory;
import net.minecraftforge.common.crafting.JsonContext;
import net.minecraftforge.oredict.OreDictionary;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * JSON condition {@code {"type": "wormholetech:ore_exists", "ore": "ingotCopper"}}
 * (or {@code "ores": ["ingotAluminum", "ingotAluminium"]}): true when at least one listed
 * OreDictionary name has registered items.
 */
public class OreExistsConditionFactory implements IConditionFactory {
    @Override
    public BooleanSupplier parse(JsonContext context, JsonObject json) {
        final List<String> names = new ArrayList<String>();
        if (json.has("ores")) {
            JsonArray arr = JsonUtils.getJsonArray(json, "ores");
            for (JsonElement el : arr) names.add(el.getAsString());
        } else {
            names.add(JsonUtils.getString(json, "ore"));
        }
        return () -> {
            for (String n : names) {
                if (!OreDictionary.getOres(n, false).isEmpty()) return true;
            }
            return false;
        };
    }
}
