package data.scripts.console;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.SectorEntityToken;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.impl.campaign.ids.People;
import com.fs.starfarer.api.impl.campaign.ids.Tags;
import com.fs.starfarer.api.impl.campaign.missions.askonia.SDSevenSons;
import com.fs.starfarer.api.impl.campaign.intel.events.sd.SDDevastation;
import com.fs.starfarer.api.impl.campaign.intel.events.sd.SDResolution;
import com.fs.starfarer.api.impl.campaign.rulecmd.SDR_CMD;
import org.lazywizard.console.BaseCommand;
import org.lazywizard.console.CommonStrings;
import org.lazywizard.console.Console;

// EIS_startSDcivilwar: testing shortcut. Starts the Askonian civil war (vanilla SDResolution) the way vanilla's
// Supreme Executor rows do when both heirs have claimed, without the conversations:
//   SDSEhectorDeclaredSet / SDSEachillesDeclareSet: the heir-declared flags ($global.sdse_achillesDeclared is what
//       Hell of Our Own Making's war phase and its in-fleet talk key on), and the Sindria relay loses story-critical;
//   SDSEachillesDeclaresEnd: SDResolution.beginStandoffInAskonia, then SDR_CMD doStartUpdate / addVSDCunrest /
//       addARCunrest (called through a subclass, since those methods are protected).
// Hector and Achilles are created first when the save has no Seven Sons yet (vanilla only makes them there).
// Skipped: SDR_CMD doHyderDecision (it only runs inside a dialog) and SDRsendTTrevengeFleet, so Hyder does not
// change sides and no Tri-Tachyon revenge fleet is sent.
public class eis_startsdcivilwar implements BaseCommand {

    @Override
    public CommandResult runCommand(String args, CommandContext context) {
        if (context != CommandContext.CAMPAIGN_MAP) {
            Console.showMessage(CommonStrings.ERROR_CAMPAIGN_ONLY);
            return CommandResult.WRONG_CONTEXT;
        }
        if (SDResolution.isAskoniaStandoffCompleted()) {
            Console.showMessage("Error: the Askonian civil war has already ended in this save.");
            return CommandResult.ERROR;
        }
        if (SDResolution.isAskoniaStandoffInProgress()) {
            Console.showMessage("Error: the Askonian civil war is already under way.");
            return CommandResult.ERROR;
        }
        if (!SDResolution.canBeginStandoffInAskonia()) {
            Console.showMessage("Error: the civil war cannot start: one of the Askonia or Zagan markets is missing or decivilized.");
            return CommandResult.ERROR;
        }

        try {
            // Hector and Achilles only exist once The Seven Sons has been created (SDSevenSons.create calls
            // addLargeSons). The standoff needs Hector for his fleet (AchillesForces.createHectorFleet), so create
            // them here when missing, as vanilla's own SDResolution.getHector() / getAchilles() do. Done before any
            // flag is set, so a failure leaves the save untouched.
            if (People.getPerson(People.HECTOR) == null) SDSevenSons.addLargeSons();
            if (People.getPerson(People.ACHILLES) == null) SDSevenSons.addLargeSons();
            if (People.getPerson(People.HECTOR) == null) {
                Console.showMessage("Error: Hector Andrada could not be created (is Sindria missing?), so the civil war cannot start.");
                return CommandResult.ERROR;
            }

            MemoryAPI global = Global.getSector().getMemoryWithoutUpdate();
            // SDSEhectorDeclaredSet
            global.set("$sdse_hectorDeclaredStageAdvance", true);
            global.set("$sdse_hectorDeclared", true);
            global.set("$sdse_hectorDeclaredDelay", true, 25f);
            global.set("$sdse_hectorDeclaredDelayB", true, 12f);
            // SDSEachillesDeclareSet
            global.set("$sdse_achillesDeclared", true);
            global.set("$sdse_achillesDeclaredStageAdvance", true);
            SectorEntityToken relay = Global.getSector().getEntityById("sindria_relay");
            if (relay != null) relay.removeTag(Tags.STORY_CRITICAL);

            if (!SDResolution.beginStandoffInAskonia(null, true)) {
                Console.showMessage("Error: vanilla refused to start the civil war (beginStandoffInAskonia returned false).");
                return CommandResult.ERROR;
            }
            SDResolution sdr = SDResolution.get();
            SDDevastation sdd = SDDevastation.get();
            if (sdr != null && sdd != null) {
                new StartUpdate().run(sdr, sdd);
            }
        } catch (Throwable t) {
            Global.getLogger(eis_startsdcivilwar.class).error("EIS_startSDcivilwar failed", t);
            Console.showException("Error starting the civil war: ", t);
            return CommandResult.ERROR;
        }

        Console.showMessage("The Askonian civil war has started (both heirs declared). End it with EIS_endSDcivilwar.");
        return CommandResult.SUCCESS;
    }

    // Access to SDR_CMD's protected start-of-war updates without a dialog.
    private static class StartUpdate extends SDR_CMD {
        void run(SDResolution sdr, SDDevastation sdd) {
            doConflictStartUpdate(null, sdr, sdd);
            addVSDCStartUnrest();
            addARCStartUnrest();
        }
    }
}
