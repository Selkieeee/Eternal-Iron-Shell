package com.fs.starfarer.api.impl.campaign.rulecmd;

import java.util.List;
import java.util.Map;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.impl.campaign.missions.askonia.SDSevenSons;
import com.fs.starfarer.api.util.Misc;

/**
 * Iron Shell route for decrypting the ANDRADA files in vanilla The Seven Sons (SDSevenSons): the player takes the files
 * to Caeda Celeste (eisceleste) instead of Gargoyle, Orcus Rao, Siyavong, Inesis or their own AI core.
 *
 * EISSevenSonsCeleste choose      from the Hegemony decryption menu ("Take the files to Caeda Celeste..."): sets
 *                                 $global.eis_sd7s_decryptViaCeleste, marks Celeste important with $eis_sd7s_decrypt
 *                                 (her "I need your help decrypting an intel package." option) and moves the mission
 *                                 to the route stage, which sends the intel update
 * EISSevenSonsCeleste openFiles   right before the vanilla archive opens (sd7s_readFilesFirstTime); sets
 *                                 $global.eis_sd7s_celesteDidDecryption
 *
 * The route stage: vanilla's own routes each move the mission to a TALK_* stage, and the archive only sets
 * $global.sd7s_decryptedAndradaFiles (SD7SreadCheck) outside CRACK_FILES / FIND_THEM / COMPLETED. The mission has no
 * stage of ours, so the route uses TALK_HORUS_YARIBAY: declared in SDSevenSons.Stage (0.98.5a) but marked "REMOVE" there
 * and used by nothing (no flag moves the mission there, its intel text is commented out). EISSevenSonsCelesteIntelPatch
 * writes the intel text for it. The stage is looked up by name; if a later game version drops it, the route stays at
 * CRACK_FILES and openFiles sets $global.sd7s_decryptedAndradaFiles itself, as vanilla's own-AI route does (the archive
 * then has no "extract the essential details" shortcut).
 */
public class EISSevenSonsCeleste extends BaseCommandPlugin {

    public static final String CELESTE_ID = "eisceleste";
    public static final String CELESTE_MARKET_ID = "eis_chitagupta";
    public static final String MISSION_REF_KEY = "$sd7s_ref";
    public static final String ROUTE_STAGE = "TALK_HORUS_YARIBAY";
    public static final String CRACK_FILES_STAGE = "CRACK_FILES";

    /** Global: the player chose Celeste in the decryption menu. */
    public static final String ROUTE_FLAG = "$eis_sd7s_decryptViaCeleste";
    /** On Celeste's memory while the route stage is current (set and cleared by the mission's importance data). */
    public static final String CELESTE_FLAG = "$eis_sd7s_decrypt";
    /** Global: Celeste decrypted the files. */
    public static final String DID_DECRYPTION_FLAG = "$eis_sd7s_celesteDidDecryption";
    public static final String DECRYPTED_KEY = "$sd7s_decryptedAndradaFiles";

    @Override
    public boolean execute(String ruleId, InteractionDialogAPI dialog, List<Misc.Token> params, Map<String, MemoryAPI> memoryMap) {
        if (params.isEmpty()) return false;
        String action = params.get(0).getString(memoryMap);

        if ("choose".equals(action)) {
            return choose(dialog, memoryMap);
        }
        if ("openFiles".equals(action)) {
            MemoryAPI global = Global.getSector().getMemoryWithoutUpdate();
            global.set(DID_DECRYPTION_FLAG, true);
            SDSevenSons mission = getMission();
            if (mission != null && isStage(mission, CRACK_FILES_STAGE)) {
                // fallback when the route stage is missing: decrypted at handover, like vanilla's own-AI route
                global.set(DECRYPTED_KEY, true);
            }
            return true;
        }
        return false;
    }

    protected boolean choose(InteractionDialogAPI dialog, Map<String, MemoryAPI> memoryMap) {
        SDSevenSons mission = getMission();
        PersonAPI celeste = getCeleste();
        if (mission == null || celeste == null) return false;
        if (!isStage(mission, CRACK_FILES_STAGE)) return false;

        Global.getSector().getMemoryWithoutUpdate().set(ROUTE_FLAG, true);
        SDSevenSons.Stage route = getRouteStage();
        if (route != null) {
            mission.makeImportant(celeste, CELESTE_FLAG, route);
            mission.setCurrentStage(route, dialog, memoryMap);
        } else {
            mission.makeImportant(celeste, CELESTE_FLAG, SDSevenSons.Stage.CRACK_FILES);
        }
        return true;
    }

    public static SDSevenSons getMission() {
        Object ref = Global.getSector().getMemoryWithoutUpdate().get(MISSION_REF_KEY);
        if (ref instanceof SDSevenSons) return (SDSevenSons) ref;
        return null;
    }

    public static PersonAPI getCeleste() {
        return Global.getSector().getImportantPeople().getPerson(CELESTE_ID);
    }

    /** Where Celeste is: her market, else Chitagupta. Null if neither exists. */
    public static MarketAPI getCelesteMarket() {
        PersonAPI celeste = getCeleste();
        if (celeste != null && celeste.getMarket() != null) return celeste.getMarket();
        return Global.getSector().getEconomy().getMarket(CELESTE_MARKET_ID);
    }

    /** The route stage, or null if this game version no longer declares it. */
    public static SDSevenSons.Stage getRouteStage() {
        for (SDSevenSons.Stage stage : SDSevenSons.Stage.values()) {
            if (ROUTE_STAGE.equals(stage.name())) return stage;
        }
        return null;
    }

    public static boolean isStage(SDSevenSons mission, String stageName) {
        Object current = mission.getCurrentStage();
        return current instanceof Enum && stageName.equals(((Enum<?>) current).name());
    }

    /** True while the mission waits for the player to bring the files to Celeste. */
    public static boolean isRouteActive(SDSevenSons mission) {
        if (mission == null) return false;
        if (!Global.getSector().getMemoryWithoutUpdate().getBoolean(ROUTE_FLAG)) return false;
        if (isStage(mission, ROUTE_STAGE)) return true;
        return getRouteStage() == null && isStage(mission, CRACK_FILES_STAGE);
    }
}
