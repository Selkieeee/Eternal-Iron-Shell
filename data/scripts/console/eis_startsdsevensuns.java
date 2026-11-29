package data.scripts.console;

import java.util.Random;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.impl.campaign.missions.askonia.TheUsurpers;
import com.fs.starfarer.api.impl.campaign.missions.hub.HubMission;
import com.fs.starfarer.api.loading.PersonMissionSpec;
import org.lazywizard.console.BaseCommand;
import org.lazywizard.console.CommonStrings;
import org.lazywizard.console.Console;

// EIS_startSDsevensuns: testing shortcut, in two steps.
// 1. Marks vanilla The Usurpers (TheUsurpers, "sdtu") as completed, so Hell of Our Own Making's pre-war ending
//    (handing Hartley the ANDRADA files) is reachable: if the mission is running it is moved to its COMPLETED stage,
//    which runs vanilla's own completion trigger; either way $global.sdtu_completed (the stage flag) and
//    $global.sdtu_missionCompleted (what vanilla rules and EISHellOfOurOwnMakingIntel check) are set.
// 2. Starts vanilla The Seven Sons (mission "sd7s", SDSevenSons) at its first stage, CRACK_FILES, the way the vanilla
//    rules do (BeginMission sd7s in SD7SstartNeedToKnow0), without the opening scene at a Diktat market. The
//    decryption choices (including Caeda Celeste's) open from the mission intel's "Review the ANDRADA workspace"
//    button (vanilla SDSevenSons shows it during CRACK_FILES).
public class eis_startsdsevensuns implements BaseCommand {

    @Override
    public CommandResult runCommand(String args, CommandContext context) {
        if (context != CommandContext.CAMPAIGN_MAP) {
            Console.showMessage(CommonStrings.ERROR_CAMPAIGN_ONLY);
            return CommandResult.WRONG_CONTEXT;
        }
        MemoryAPI global = Global.getSector().getMemoryWithoutUpdate();

        try {
            completeUsurpers(global);
        } catch (Throwable t) {
            Global.getLogger(eis_startsdsevensuns.class).error("EIS_startSDsevensuns: completing The Usurpers failed", t);
            Console.showException("Error completing The Usurpers: ", t);
            return CommandResult.ERROR;
        }

        if (global.getBoolean("$sd7s_missionCompleted")) {
            Console.showMessage("The Seven Sons is already completed in this save; nothing else to start.");
            return CommandResult.SUCCESS;
        }
        if (global.contains("$sd7s_ref") || global.getBoolean("$sd7s_inProgress")) {
            Console.showMessage("The Seven Sons is already in progress; nothing else to start.");
            return CommandResult.SUCCESS;
        }

        try {
            PersonMissionSpec spec = Global.getSettings().getMissionSpec("sd7s");
            if (spec == null) {
                Console.showMessage("Error: mission sd7s (The Seven Sons) was not found.");
                return CommandResult.ERROR;
            }
            HubMission mission = spec.createMission();
            mission.setGenRandom(new Random());
            MarketAPI sindria = Global.getSector().getEconomy().getMarket("sindria");
            mission.createAndAbortIfFailed(sindria, false);
            if (mission.isMissionCreationAborted()) {
                Console.showMessage("Error: vanilla refused to create The Seven Sons (it needs Gargoyle, Orcus Rao and Faro Inesis to exist).");
                return CommandResult.ERROR;
            }
            mission.accept(null, null);
        } catch (Throwable t) {
            Global.getLogger(eis_startsdsevensuns.class).error("EIS_startSDsevensuns failed", t);
            Console.showException("Error starting The Seven Sons: ", t);
            return CommandResult.ERROR;
        }

        Console.showMessage("The Seven Sons started at the decryption stage. Open its intel and press"
                + " \"Review the ANDRADA workspace\" to choose how to decrypt the files.");
        return CommandResult.SUCCESS;
    }

    private static void completeUsurpers(MemoryAPI global) {
        if (global.getBoolean("$sdtu_missionCompleted")) {
            Console.showMessage("The Usurpers was already completed.");
            return;
        }
        Object ref = global.get("$sdtu_ref");
        if (ref instanceof TheUsurpers) {
            // runs vanilla's COMPLETED trigger ($global.sdtu_missionCompleted, markets no longer story-critical)
            ((TheUsurpers) ref).setCurrentStage(TheUsurpers.Stage.COMPLETED, null, null);
        }
        global.set("$sdtu_completed", true);
        global.set("$sdtu_missionCompleted", true);
        Console.showMessage("The Usurpers marked as completed.");
    }
}
