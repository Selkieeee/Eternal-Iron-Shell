package data.scripts.console;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.impl.campaign.intel.contacts.ContactIntel;
import com.fs.starfarer.api.impl.campaign.intel.contacts.ContactIntel.ContactState;
import org.lazywizard.console.BaseCommand;
import org.lazywizard.console.CommonStrings;
import org.lazywizard.console.Console;

// EIS_skipcontact <name>: testing shortcut. Makes one of Iron Shell's four contacts (Darren Hartley, Caeda Celeste,
// Charlotte Hex, Ava Nitia) a priority contact at 100 relation, and sets the flags the rules check for that contact,
// the same ones their reward rows set (EISHartleyVanguardReward, EISReward1, Charlotte_hireYesSel, AvaDrink3R).
// Accepts the first or last name, "char" for Charlotte, or "all" for all four. The contact intel is made the way EISAddContact does it.
public class eis_skipcontact implements BaseCommand {

    // person id, then the person-memory flags its reward row sets
    private static final String[][] PEOPLE = {
            {"eisdarren", "$EISHartleyContact"},
            {"eisceleste", "$EISCelesteContact"},
            {"eissneed", "$EISCharlotteContact", "$DidNotAskCharlotte"},
            {"eisava", "$AvaContact"},
    };

    @Override
    public CommandResult runCommand(String args, CommandContext context) {
        if (context != CommandContext.CAMPAIGN_MAP) {
            Console.showMessage(CommonStrings.ERROR_CAMPAIGN_ONLY);
            return CommandResult.WRONG_CONTEXT;
        }
        String name = args == null ? "" : args.trim().toLowerCase();
        if (name.isEmpty()) return CommandResult.BAD_SYNTAX;

        if ("all".equals(name)) {
            int done = 0;
            for (String[] entry : PEOPLE) {
                PersonAPI person = Global.getSector().getImportantPeople().getPerson(entry[0]);
                if (person == null) {
                    Console.showMessage("Skipped " + entry[0] + ": this character does not exist in this save yet.");
                    continue;
                }
                if (makeContact(person, entry) == CommandResult.SUCCESS) done++;
            }
            return done > 0 ? CommandResult.SUCCESS : CommandResult.ERROR;
        }

        for (String[] entry : PEOPLE) {
            PersonAPI person = Global.getSector().getImportantPeople().getPerson(entry[0]);
            if (person == null) continue;
            if (!matches(person, entry[0], name)) continue;
            return makeContact(person, entry);
        }

        Console.showMessage("Error: no Iron Shell contact named \"" + args.trim() + "\". Use one of: " + knownNames()
                + " (or \"char\" for Charlotte, or \"all\").");
        return CommandResult.ERROR;
    }

    private static boolean matches(PersonAPI person, String id, String name) {
        if ("char".equals(name) && "eissneed".equals(id)) return true;
        String first = person.getName().getFirst();
        String last = person.getName().getLast();
        return (first != null && first.equalsIgnoreCase(name)) || (last != null && last.equalsIgnoreCase(name));
    }

    private static CommandResult makeContact(PersonAPI person, String[] entry) {
        MarketAPI market = person.getMarket();
        if (market == null) {
            Console.showMessage("Error: " + person.getNameString() + " has no market yet, so the contact cannot be added.");
            return CommandResult.ERROR;
        }

        ContactIntel intel = ContactIntel.getContactIntel(person);
        if (intel != null && (intel.isEnding() || intel.isEnded())) intel = null;
        boolean alreadyContact = intel != null
                && (intel.getState() == ContactState.NON_PRIORITY || intel.getState() == ContactState.PRIORITY);
        if (!alreadyContact) {
            if (intel == null) {
                intel = new ContactIntel(person, market);
                Global.getSector().getIntelManager().addIntel(intel, true, null);
            }
            intel.develop(null);
            intel.setState(ContactState.PRIORITY);
            intel.sendUpdate(null, null);
        }

        for (int i = 1; i < entry.length; i++) {
            person.getMemoryWithoutUpdate().set(entry[i], true);
        }
        if ("eisava".equals(entry[0])) {
            Global.getSector().getMemoryWithoutUpdate().set("$eisAvaContact", true);
        }
        person.getRelToPlayer().setRel(1f);

        Console.showMessage(person.getNameString() + (alreadyContact ? " was already a contact" : " is now a priority contact")
                + "; relation set to 100.");
        return CommandResult.SUCCESS;
    }

    private static String knownNames() {
        StringBuilder sb = new StringBuilder();
        for (String[] entry : PEOPLE) {
            PersonAPI person = Global.getSector().getImportantPeople().getPerson(entry[0]);
            if (person == null) continue;
            if (sb.length() > 0) sb.append(", ");
            sb.append(person.getNameString());
        }
        return sb.length() == 0 ? "none (the Iron Shell characters do not exist in this save yet)" : sb.toString();
    }
}
