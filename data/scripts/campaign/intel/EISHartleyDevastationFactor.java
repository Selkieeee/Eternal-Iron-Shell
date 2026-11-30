package data.scripts.campaign.intel;

import com.fs.starfarer.api.impl.campaign.intel.events.BaseEventFactor;
import com.fs.starfarer.api.impl.campaign.intel.events.BaseEventIntel;
import com.fs.starfarer.api.impl.campaign.intel.events.BaseFactorTooltip;
import com.fs.starfarer.api.impl.campaign.rulecmd.EISHellOfOurOwnMaking;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI.TooltipCreator;
import com.fs.starfarer.api.util.Misc;

/**
 * Monthly devastation in the Askonian civil war (vanilla SDDevastation) while Hartley serves in the player's fleet:
 * recruited in Hell of Our Own Making and not left (EISHellOfOurOwnMaking.isHartleyServing). Same size as vanilla's
 * "Orcus Rao's secret war" (SDDPoints.RAO_EFFECT, 8).
 *
 * Added once to the devastation event by EISHartleyDevastationFactorAdder and kept there; the value is checked live
 * each month, so it counts from the month Hartley joins and stops if he leaves. The row only shows while it is not 0
 * (BaseEventFactor.shouldShow).
 */
public class EISHartleyDevastationFactor extends BaseEventFactor {

    public static final int HARTLEY_EFFECT = 8;

    @Override
    public int getProgress(BaseEventIntel intel) {
        return EISHellOfOurOwnMaking.isHartleyServing() ? HARTLEY_EFFECT : 0;
    }

    @Override
    public String getDesc(BaseEventIntel intel) {
        return "Commissioner Hartley's support";
    }

    @Override
    public TooltipCreator getMainRowTooltip(BaseEventIntel intel) {
        return new BaseFactorTooltip() {
            @Override
            public void createTooltip(TooltipMakerAPI tooltip, boolean expanded, Object tooltipParam) {
                // the name highlighted like the names in vanilla's factor tooltips (SDDRaoBacksAntisFactor)
                tooltip.addPara("Darren Hartley has activated several cells of his agents within the Askonia system, "
                        + "causing chaos in Sindrian industry. Rumors of his presence within your fleet have also "
                        + "demoralized crews of its defenders, causing several defections.",
                        0f, Misc.getHighlightColor(), "Darren Hartley");
            }
        };
    }
}
