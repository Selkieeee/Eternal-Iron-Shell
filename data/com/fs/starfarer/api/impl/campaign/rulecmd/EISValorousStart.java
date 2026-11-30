package com.fs.starfarer.api.impl.campaign.rulecmd;

import java.util.List;
import java.util.Map;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.Script;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.CargoAPI;
import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.rules.MemKeys;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.characters.CharacterCreationData;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.impl.campaign.ids.Commodities;
import com.fs.starfarer.api.impl.campaign.ids.HullMods;
import com.fs.starfarer.api.loading.VariantSource;
import com.fs.starfarer.api.util.Misc;
import com.fs.starfarer.api.util.Misc.Token;

/**
 * EISValorousStart
 *
 * Survival mode start "An Iron Shell pilot, awakening from emergency cryosleep in a derelict Valorous-class frigate"
 * (rules.csv EISNgcValorousSel). A copy of vanilla's Hyperion start (ngcRandomExt3, NGCAddStandardStartingScript
 * genRandomStartExt and its ext3 branches), with:
 * - the eis_valorous_survival variant instead of hyperion_Starting, added by NGCAddShipSilent in the same row;
 * - the same fixed 7 d-mods as the Hyperion, with Compromised Armor in place of Faulty Automated Systems;
 * - 1 crew;
 * - a fixed 20000 credits (the Hyperion gets 10000-15000).
 * Run in the row right after NGCAddStandardStartingScript: CharacterCreationData runs its scripts in the order they
 * were added, so this one runs after vanilla's standard start script and corrects what it set up for a start it
 * doesn't know (cargo, crew, credits). Like the Hyperion: no officer, 10 heavy machinery, 15 supplies, full fuel.
 */
public class EISValorousStart extends BaseCommandPlugin {

    public static final String HULL_ID = "eis_valorous";
    // the Hyperion start's fixed d-mods (NGCAddStandardStartingScript.genRandomStartExt, ext3), except Compromised
    // Armor in place of Faulty Automated Systems (the Valorous' minimum and maximum crew are the same)
    public static final String[] DMODS = {
            HullMods.COMP_HULL, HullMods.FAULTY_GRID, HullMods.COMP_ARMOR, HullMods.DEGRADED_SHIELDS,
            HullMods.DEGRADED_ENGINES, HullMods.GLITCHED_SENSORS, HullMods.FRAGILE_SUBSYSTEMS,
    };
    public static final int CREW = 1;
    public static final int CREDITS = 20000;
    // Hyperion start: the standard script's 10 heavy machinery (the skip-tutorial extra is skipped for it), supplies set to 15
    public static final int MACHINERY = 10;
    public static final int SUPPLIES = 15;

    @Override
    public boolean execute(String ruleId, InteractionDialogAPI dialog, List<Token> params, Map<String, MemoryAPI> memoryMap) {
        if (dialog == null) return false;
        final CharacterCreationData data = (CharacterCreationData) memoryMap.get(MemKeys.LOCAL).get("$characterData");
        if (data == null) return false;
        data.addScript(new Script() {
            public void run() {
                CampaignFleetAPI fleet = Global.getSector().getPlayerFleet();
                for (FleetMemberAPI member : fleet.getFleetData().getMembersListCopy()) {
                    if (!HULL_ID.equals(member.getHullId())) continue;
                    ShipVariantAPI v = member.getVariant().clone();
                    v.setSource(VariantSource.REFIT);
                    v.setHullVariantId(Misc.genUID());
                    member.setVariant(v, false, false);
                    for (String dmod : DMODS) v.addPermaMod(dmod);
                    member.setCaptain(Global.getSector().getCharacterData().getPerson());
                }
                fleet.getFleetData().setSyncNeeded();
                fleet.getFleetData().syncIfNeeded();
                for (FleetMemberAPI member : fleet.getFleetData().getMembersListCopy()) {
                    member.getRepairTracker().setCR(member.getRepairTracker().getMaxCR());
                }

                CargoAPI cargo = fleet.getCargo();
                cargo.removeCommodity(Commodities.HEAVY_MACHINERY, cargo.getCommodityQuantity(Commodities.HEAVY_MACHINERY));
                cargo.addCommodity(Commodities.HEAVY_MACHINERY, Math.min(MACHINERY, cargo.getSpaceLeft()));
                cargo.removeSupplies(cargo.getSupplies());
                cargo.addSupplies(Math.min(SUPPLIES, cargo.getSpaceLeft()));
                cargo.addFuel(cargo.getFreeFuelSpace());
                cargo.removeCrew(cargo.getCrew());
                cargo.addCrew(CREW);
                cargo.getCredits().set(CREDITS);
                cargo.sort();
            }
        });
        return true;
    }
}
