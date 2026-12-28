package data.scripts;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.fleet.FleetMemberType;
import com.fs.starfarer.api.impl.campaign.rulecmd.EISValorousStart;
import com.fs.starfarer.api.impl.campaign.rulecmd.newgame.survival.SurvivalStartFleetPanelHandlerImpl;
import com.fs.starfarer.api.util.Pair;
import exerelin.campaign.ExerelinSetupData;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Nexerelin's "Survival..." start fleet panel for Iron Shell starts: Nexerelin's own options, then the derelict Valorous
 * (the same ship and d-mods as the survival mode start, EISValorousStart). Crew, supplies and credits are Nexerelin's.
 *
 * Loaded by name through survivalStartPanelHandlerClass in exerelinFactionConfig/ironshell.json (Nexerelin 0.12.3c+;
 * older versions ignore the key). Never reference it from code that runs without Nexerelin.
 */
public class eis_NexSurvivalStart extends SurvivalStartFleetPanelHandlerImpl {

    public static final String VARIANT_ID = "eis_valorous_survival";

    /** Placed after Nexerelin's options, however many there are. */
    protected int getValorousIndex() {
        return super.getNumTypes();
    }

    @Override
    public int getNumTypes() {
        return super.getNumTypes() + 1;
    }

    @Override
    protected String getOptionName(int index) {
        if (index == getValorousIndex()) return Global.getSettings().getString("eis_ironshell", "EISNexSurvivalName");
        return super.getOptionName(index);
    }

    @Override
    protected String getOptionDesc(int index) {
        if (index == getValorousIndex()) return Global.getSettings().getString("eis_ironshell", "EISNexSurvivalDesc");
        return super.getOptionDesc(index);
    }

    @Override
    protected List<FleetMemberAPI> getShipsToPreview(int index) {
        if (index != getValorousIndex()) return super.getShipsToPreview(index);
        List<FleetMemberAPI> ships = new ArrayList<>();
        ships.add(Global.getFactory().createFleetMember(FleetMemberType.SHIP, VARIANT_ID));
        return ships;
    }

    @Override
    public void confirm() {
        super.confirm(); // adds nothing for our option, but resets the starting officers and the d-mod data
        if (fleetType != getValorousIndex()) return;

        delegate.getVariantIds().add(VARIANT_ID);

        // the d-mods have to be listed here: with an empty list Nexerelin adds random ones
        Pair<String, List<String>> dmods = new Pair<>();
        dmods.one = VARIANT_ID;
        dmods.two = new ArrayList<>(Arrays.asList(EISValorousStart.DMODS));
        SurvivalNGInflateData data = new SurvivalNGInflateData();
        data.dModsByVariant.add(dmods);
        ExerelinSetupData.getInstance().data.put(ExerelinSetupData.SetupDataConstants.DATA_KEY_SURVIVAL_INFLATE, data);
    }
}
