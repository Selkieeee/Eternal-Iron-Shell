package data.scripts.patches;

import java.awt.Color;

import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.impl.campaign.missions.askonia.SDSevenSons;
import com.fs.starfarer.api.impl.campaign.missions.hub.BaseHubMission;
import com.fs.starfarer.api.impl.campaign.rulecmd.EISSevenSonsCeleste;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import patchlib.api.context.AfterContext;
import patchlib.api.match.ClassMatch;
import patchlib.api.match.MethodMatch;
import patchlib.api.patch.After;
import patchlib.api.patch.Patch;

/**
 * Intel text for the Iron Shell decryption route in vanilla The Seven Sons (EISSevenSonsCeleste): while the player is
 * taking the ANDRADA files to Caeda Celeste, the mission intel says so and where she is, the way vanilla does for
 * Orcus Rao ("Take the files to Orcus Rao." plus his market).
 *
 * The route parks the mission at a stage vanilla never uses (see EISSevenSonsCeleste), for which SDSevenSons writes no
 * description and no next step, so these hooks only add text where vanilla adds none. Additive @After hooks; nothing
 * is replaced except addNextStepText's return value, set to true once the hook has written a step (vanilla returns
 * false for that stage). Both hooks do nothing unless $global.eis_sd7s_decryptViaCeleste is set and the route stage
 * is current.
 *
 * Targets: SDSevenSons (API package), addDescriptionForNonEndStage(TooltipMakerAPI, float, float) and
 * addNextStepText(TooltipMakerAPI, Color, float), both declared on it (0.98.5a). Stable names.
 */
@Patch(target = @ClassMatch(type = SDSevenSons.class))
public class EISSevenSonsCelesteIntelPatch {

    @After(target = @MethodMatch(methodName = "addDescriptionForNonEndStage", parameterCount = 3))
    public static void afterDescription(AfterContext context) {
        if (!(context.getSelf() instanceof SDSevenSons)) return;
        if (!EISSevenSonsCeleste.isRouteActive((SDSevenSons) context.getSelf())) return;
        if (!(context.getArg(0) instanceof TooltipMakerAPI)) return;
        TooltipMakerAPI info = (TooltipMakerAPI) context.getArg(0);
        float opad = 10f;

        info.addPara("Take the files to Caeda Celeste.", opad);
        addLocation(info, null, opad);
    }

    @After(target = @MethodMatch(methodName = "addNextStepText", parameterCount = 3))
    public static void afterNextStep(AfterContext context) {
        if (!(context.getSelf() instanceof SDSevenSons)) return;
        if (!EISSevenSonsCeleste.isRouteActive((SDSevenSons) context.getSelf())) return;
        if (!(context.getArg(0) instanceof TooltipMakerAPI)) return;
        TooltipMakerAPI info = (TooltipMakerAPI) context.getArg(0);
        Color tc = context.getArg(1) instanceof Color ? (Color) context.getArg(1) : null;
        float pad = context.getArg(2) instanceof Float ? (Float) context.getArg(2) : 3f;

        info.addPara("Take the files to Caeda Celeste.", tc, pad);
        addLocation(info, tc, pad);
        context.setReturnValue(true);
    }

    private static void addLocation(TooltipMakerAPI info, Color tc, float pad) {
        PersonAPI celeste = EISSevenSonsCeleste.getCeleste();
        MarketAPI market = EISSevenSonsCeleste.getCelesteMarket();
        if (celeste == null || market == null) return;
        // e.g. "Head Researcher Celeste is on Chitagupta in the Naraka system, ..." as vanilla words Rao's
        BaseHubMission.addStandardMarketDesc(celeste.getRank() + " " + celeste.getName().getLast() + " is "
                + market.getOnOrAt(), tc, market, info, pad);
    }
}
