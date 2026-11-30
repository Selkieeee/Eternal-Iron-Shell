package data.scripts.patches;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.impl.campaign.intel.events.sd.SDResolution;
import com.fs.starfarer.api.impl.campaign.rulecmd.EISHellOfOurOwnMaking;
import patchlib.api.context.MethodCallContext;
import patchlib.api.match.ClassMatch;
import patchlib.api.match.MethodMatch;
import patchlib.api.patch.Patch;
import patchlib.api.patch.RedirectMethodCall;

/**
 * One extra point of Hegemony influence in the Askonia crisis resolution while Hartley serves in the player's fleet
 * (recruited in Hell of Our Own Making and has not left).
 *
 * SDResolution.endStandoffInAskonia counts Hegemony influence in a local int (_hegInfluence: chair of the resolution at
 * more than 5, Umbra and Nortia at high devastation), which a patch cannot reach directly. The point goes through the
 * first of four vanilla checks that only add one Hegemony influence and that still read false, in the order the method
 * reads them:
 *   1. $player.sd7s_tookLeonidasToOrcus
 *   2. $global.sd7s_gaveHerculesOrcusEscape (only if $global.sd7s_gaveHerculesHegemonyEscape is also false: the two
 *      count as one point)
 *   3. $global.sdse_offeredToAskRaoForHyderDefection
 *   4. $global.sdse_uploadedAskoniaCommsHackRao
 * Each read decides on its own from the earlier flags, so no state is kept between calls. Memory is never changed;
 * only the value this method sees. If all four are already true the point is lost (there is no free check left).
 * $sd7s_toldRaoAboutFortunaAchilles and $sd7s_affirmedSupportingRaoAgainstAchilles are not used: they also lower
 * League influence. The Iron Shell commission point is EISAskoniaResolutionCommissionPatch.
 * Targets are API names (stable).
 */
@Patch(target = @ClassMatch(type = SDResolution.class))
public class EISAskoniaResolutionHartleyPatch {

    public static final String LEONIDAS = "$sd7s_tookLeonidasToOrcus";
    public static final String HERCULES_ORCUS = "$sd7s_gaveHerculesOrcusEscape";
    public static final String HERCULES_HEGEMONY = "$sd7s_gaveHerculesHegemonyEscape";
    public static final String HYDER = "$sdse_offeredToAskRaoForHyderDefection";
    public static final String COMMS_HACK = "$sdse_uploadedAskoniaCommsHackRao";

    @RedirectMethodCall(
            target = @MethodMatch(methodName = "endStandoffInAskonia", parameterCount = 1),
            call = @MethodMatch(methodName = "getBoolean", parameterCount = 1),
            owner = @ClassMatch(subtype = MemoryAPI.class))
    public static void redirectHegemonyCheck(MethodCallContext context) {
        Object value = context.call();
        context.setResult(value);
        if (Boolean.TRUE.equals(value)) return;

        Object key = context.getCallArg(0);
        boolean free;
        if (LEONIDAS.equals(key)) {
            free = true;
        } else if (HERCULES_ORCUS.equals(key)) {
            free = leonidas() && !global(HERCULES_HEGEMONY);
        } else if (HYDER.equals(key)) {
            free = leonidas() && hercules();
        } else if (COMMS_HACK.equals(key)) {
            free = leonidas() && hercules() && global(HYDER);
        } else {
            return;
        }
        if (free && EISHellOfOurOwnMaking.isHartleyServing()) context.setResult(Boolean.TRUE);
    }

    protected static boolean global(String key) {
        return Global.getSector().getMemoryWithoutUpdate().getBoolean(key);
    }

    protected static boolean leonidas() {
        return Global.getSector().getPlayerMemoryWithoutUpdate().getBoolean(LEONIDAS);
    }

    protected static boolean hercules() {
        return global(HERCULES_ORCUS) || global(HERCULES_HEGEMONY);
    }
}
