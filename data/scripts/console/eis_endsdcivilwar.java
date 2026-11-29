package data.scripts.console;

import com.fs.starfarer.api.impl.campaign.intel.events.sd.SDDevastation;
import com.fs.starfarer.api.impl.campaign.intel.events.sd.SDResolution;
import org.lazywizard.console.BaseCommand;
import org.lazywizard.console.CommonStrings;
import org.lazywizard.console.Console;

// EIS_endSDcivilwar achilles|hector|neutral [achilles|hector]: testing shortcut. Ends the Askonian civil war by moving
// vanilla's war bar (SDResolution) to one heir's win, as vanilla's own test hooks do (SDR_CMD testAchilles100 /
// testHector100 add a one-time factor that does the same). SDResolution ends the war on its next update, so the
// ending plays once the game is unpaused.
//   achilles  Achilles wins ($global.sdse_achillesWon).
//   hector    Hector wins ($global.sdse_hectorWon).
//   neutral   the Sindrian Diktat collapses ($global.sindrianDiktatCollapsed): devastation (SDDevastation) is set to its
//             final level first, which vanilla turns into the collapse when the war ends. Vanilla still names a
//             winner; give it as the second word, otherwise the heir the war bar currently leans toward wins.
public class eis_endsdcivilwar implements BaseCommand {

    @Override
    public CommandResult runCommand(String args, CommandContext context) {
        if (context != CommandContext.CAMPAIGN_MAP) {
            Console.showMessage(CommonStrings.ERROR_CAMPAIGN_ONLY);
            return CommandResult.WRONG_CONTEXT;
        }
        String[] words = args == null ? new String[0] : args.trim().toLowerCase().split("\\s+");
        if (words.length == 0 || words[0].isEmpty()) return CommandResult.BAD_SYNTAX;
        String ending = words[0];

        SDResolution sdr = SDResolution.get();
        if (sdr == null) {
            Console.showMessage(SDResolution.isAskoniaStandoffCompleted()
                    ? "Error: the Askonian civil war has already ended."
                    : "Error: the Askonian civil war is not under way. Start it with EIS_startSDcivilwar.");
            return CommandResult.ERROR;
        }

        boolean achillesWins;
        String result;
        if ("achilles".equals(ending)) {
            achillesWins = true;
            result = "Achilles wins";
        } else if ("hector".equals(ending)) {
            achillesWins = false;
            result = "Hector wins";
        } else if ("neutral".equals(ending)) {
            SDDevastation sdd = SDDevastation.get();
            if (sdd == null) {
                Console.showMessage("Error: the war's devastation intel is missing, so the collapse cannot be set.");
                return CommandResult.ERROR;
            }
            if (words.length > 1 && "achilles".equals(words[1])) {
                achillesWins = true;
            } else if (words.length > 1 && "hector".equals(words[1])) {
                achillesWins = false;
            } else if (words.length > 1) {
                return CommandResult.BAD_SYNTAX;
            } else {
                achillesWins = sdr.getProgress() >= SDResolution.ACHILLES / 2;
            }
            sdd.setProgress(SDDevastation.PROGRESS_MAX);
            result = "the Sindrian Diktat collapses (" + (achillesWins ? "Achilles" : "Hector") + " named winner)";
        } else {
            return CommandResult.BAD_SYNTAX;
        }

        sdr.setProgress(achillesWins ? SDResolution.ACHILLES : SDResolution.HECTOR);
        Console.showMessage("Civil war set to end: " + result + ". Unpause the game for the ending to play.");
        return CommandResult.SUCCESS;
    }
}
