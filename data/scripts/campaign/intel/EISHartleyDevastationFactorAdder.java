package data.scripts.campaign.intel;

import com.fs.starfarer.api.EveryFrameScript;
import com.fs.starfarer.api.impl.campaign.intel.events.sd.SDDevastation;
import com.fs.starfarer.api.util.IntervalUtil;

/**
 * Adds EISHartleyDevastationFactor to the Askonian civil war's devastation event (vanilla SDDevastation, created when
 * the war starts) if it isn't there yet. Transient: added in eis_modPlugin.onGameLoad, so existing saves and wars that
 * started before this was added pick it up. Never creates the event itself. Checks about once a day; the factor's
 * value is only read at the monthly tick, so the delay costs nothing.
 */
public class EISHartleyDevastationFactorAdder implements EveryFrameScript {

    protected final IntervalUtil interval = new IntervalUtil(0.5f, 1f);

    @Override
    public boolean isDone() {
        return false;
    }

    @Override
    public boolean runWhilePaused() {
        return false;
    }

    @Override
    public void advance(float amount) {
        interval.advance(com.fs.starfarer.api.Global.getSector().getClock().convertToDays(amount));
        if (!interval.intervalElapsed()) return;
        addIfMissing();
    }

    public static void addIfMissing() {
        SDDevastation sdd = SDDevastation.get();
        if (sdd == null || sdd.isEnding() || sdd.isEnded()) return;
        if (sdd.getFactorOfClass(EISHartleyDevastationFactor.class) != null) return;
        sdd.addFactor(new EISHartleyDevastationFactor());
    }
}
