package com.fs.starfarer.api.impl.campaign.rulecmd;

import java.util.List;
import java.util.Map;

import org.json.JSONArray;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.util.Misc;
import com.fs.starfarer.api.util.Misc.Token;

/**
 * EISSurvivalStoryCost <option id> <FRIGATE|DESTROYER|CRUISER|CAPITAL_SHIP> <bonus XP id>
 *
 * In survival (extended) mode only: turns the option into a story point option costing the story point cost of
 * recovering a ship of that size that wasn't yours (settings ext_recoveryNonOwnSPCost, [frigate, destroyer, cruiser,
 * capital], vanilla [1,1,2,4]), at least 1. Outside survival mode, or if the option isn't on the menu, it does nothing.
 * Same cost rule as EISHellOfOurOwnMaking acheronCosts uses for the Acheron (capital). Run it from the Script of the
 * row that adds the option (a row's options exist before its Script runs). The bonus XP id is an entry of the bonusXP
 * block in data/config/settings.json.
 */
public class EISSurvivalStoryCost extends BaseCommandPlugin {

    public static final String EXT_RECOVERY_SP_COST_KEY = "ext_recoveryNonOwnSPCost";
    public static final int[] DEFAULT_COSTS = {1, 1, 2, 4};

    @Override
    public boolean execute(String ruleId, InteractionDialogAPI dialog, List<Token> params, Map<String, MemoryAPI> memoryMap) {
        if (dialog == null || params.size() < 3) return false;
        if (!Misc.isExtended()) return true;
        String optionId = params.get(0).getString(memoryMap);
        int index = getSizeIndex(params.get(1).getString(memoryMap));
        String bonusXP = params.get(2).getString(memoryMap);
        if (index < 0 || !dialog.getOptionPanel().hasOption(optionId)) return true;
        SetStoryOption.set(dialog, Math.max(1, getRecoverySPCost(index)), optionId, bonusXP, "general", null);
        return true;
    }

    protected static int getSizeIndex(String size) {
        if ("FRIGATE".equals(size)) return 0;
        if ("DESTROYER".equals(size)) return 1;
        if ("CRUISER".equals(size)) return 2;
        if ("CAPITAL_SHIP".equals(size) || "CAPITAL".equals(size)) return 3;
        return -1;
    }

    public static int getRecoverySPCost(int index) {
        try {
            JSONArray costs = Global.getSettings().getJSONArray(EXT_RECOVERY_SP_COST_KEY);
            if (costs != null && costs.length() > index) return costs.getInt(index);
        } catch (Exception e) {
            // missing or malformed setting: fall back to vanilla's values
        }
        return DEFAULT_COSTS[index];
    }
}
