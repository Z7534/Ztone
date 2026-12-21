package de.Z7534.ztone.clansystem.gui;

import de.Z7534.ztone.Ztone;
import de.Z7534.ztone.clansystem.models.Clan;
import de.Z7534.ztone.clansystem.models.ClanMember;
import de.Z7534.ztone.clansystem.models.ClanWar;
import de.Z7534.ztone.clansystem.utils.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class ClanWarsGUI extends AbstractGUI {

    private final Clan clan;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM.yyyy HH:mm");

    public ClanWarsGUI(Ztone plugin, Player player, Clan clan) {
        super(plugin, player, plugin.getMessageManager().getRaw("gui.wars"), 54);
        this.clan = clan;
    }

    @Override
    public void setup() {
        fillFancyBorder();

        List<ClanWar> activeWars = plugin.getWarManager().getActiveWarsForClan(clan.getId());

        setItem(4, new ItemBuilder(Material.IRON_SWORD)
                .name("&cKriege")
                .lore(
                        "&7Aktive Kriege: &e" + activeWars.size(),
                        "",
                        "&7Siegbedingung: &c75% &7Eliminierungen (1 Leben)",
                        "&7Belohnung: &e+400 Punkte&7, &a+100.000$"
                )
                .hideFlags()
                .build());

        int slot = 10;
        for (ClanWar war : activeWars) {
            while (slot % 9 == 0 || slot % 9 == 8) {
                slot++;
            }
            if (slot >= 26) break;

            int ourMainId = war.getMainClanIdForSide(clan.getId());
            if (ourMainId == -1) continue;
            int opponentId = war.getOpponent(ourMainId);

            Clan ourMain = plugin.getClanManager().getClan(ourMainId);
            Clan opponent = plugin.getClanManager().getClan(opponentId);
            if (opponent == null) continue;

            boolean isAlly = war.isAllyInWar(clan.getId());
            boolean isAttacker = war.isAttacker(ourMainId);
            int ourPoints = isAttacker ? war.getAttackerPoints() : war.getDefenderPoints();
            int theirPoints = isAttacker ? war.getDefenderPoints() : war.getAttackerPoints();

            int ourDead = war.getDeadMainParticipants(ourMainId);
            int ourReq = war.getRequiredDeathsToLose(ourMainId);
            int theirDead = war.getDeadMainParticipants(opponentId);
            int theirReq = war.getRequiredDeathsToLose(opponentId);

            String ourMainName = ourMain != null ? ourMain.getName() : clan.getName();

            List<String> lore = new ArrayList<>();
            lore.add("&7Rolle: " + (isAlly ? "&bKriegs-Allianz (" + ourMainName + ")" : (isAttacker ? "&cAngreifer" : "&eVerteidiger")));
            lore.add("&7Gestartet: &e" + dateFormat.format(new Date(war.getStartedAt())));
            lore.add("");
            lore.add("&7Punkte:");
            lore.add(" &a" + ourMainName + ": &e" + ourPoints);
            lore.add(" &c" + opponent.getName() + ": &e" + theirPoints);
            lore.add("");
            lore.add("&6Fortschritt &8(75% Eliminierungen, 1 Leben):");
            lore.add("&a" + ourMainName + " &8(" + ourDead + "/" + ourReq + " ausgeschieden):");
            addParticipantsLore(lore, ourMain, war);
            lore.add("&c" + opponent.getName() + " &8(" + theirDead + "/" + theirReq + " ausgeschieden):");
            addParticipantsLore(lore, opponent, war);

            lore.add("");
            lore.add("&e▶ Klicke für detaillierte Kriegs-Statistiken");

            final ClanWar finalWar = war;
            setItem(slot, new ItemBuilder(Material.IRON_SWORD)
                    .name((isAlly ? "&b⚔ " : "&c⚔ ") + opponent.getName() + (isAlly ? " &8(&bAllianz&8)" : ""))
                    .lore(lore)
                    .glow()
                    .hideFlags()
                    .build(), () -> new ClanWarDetailGUI(plugin, player, clan, finalWar).open());

            slot++;
        }

        for (int i = 27; i < 36; i++) {
            setItem(i, new ItemBuilder(Material.YELLOW_STAINED_GLASS_PANE).name(" ").build());
        }

        setItem(31, new ItemBuilder(Material.BOOK)
                .name("&eKriegshistorie")
                .lore("&7Zeigt vergangene Kriege an.")
                .build());

        List<ClanWar> history = plugin.getWarManager().getWarHistory(clan.getId());
        slot = 37;

        for (ClanWar war : history) {
            if (!war.isActive()) {
                while (slot % 9 == 0 || slot % 9 == 8) {
                    slot++;
                }
                if (slot >= 44) break;

                int opponentId = war.getOpponent(clan.getId());
                Clan opponent = plugin.getClanManager().getClan(opponentId);
                String opponentName = opponent != null ? opponent.getName() : "Gelöscht";

                boolean won = war.getWinnerClanId() != null && war.getWinnerClanId() == clan.getId();
                Material material = won ? Material.LIME_WOOL : Material.RED_WOOL;

                setItem(slot, new ItemBuilder(material)
                        .name((won ? "&a" : "&c") + opponentName)
                        .lore(
                                "&7Status: " + (won ? "&aSieg" : "&cNiederlage"),
                                "&7Datum: &e" + dateFormat.format(new Date(war.getEndedAt()))
                        )
                        .build());

                slot++;
            }
        }

        addBackButton(49, () -> new ClanMainGUI(plugin, player, clan).open());
        fillEmpty(Material.BLACK_STAINED_GLASS_PANE);
    }

    private void addParticipantsLore(List<String> lore, Clan mainClan, ClanWar war) {
        if (mainClan == null) return;
        Set<UUID> fighters = war.getParticipantsFor(mainClan.getId());
        int shown = 0;
        for (UUID u : fighters) {
            if (shown >= 5) {
                lore.add(" &8... und " + (fighters.size() - shown) + " weitere");
                break;
            }
            ClanMember m = mainClan.getMember(u);
            String name = m != null ? m.getName() : u.toString();
            boolean dead = war.isEliminated(u);
            lore.add(" &8- &e" + name + ": " + (dead ? "&4☠ Ausgeschieden" : "&a❤ Aktiv"));
            shown++;
        }
        Set<Integer> allies = war.getAlliesForMainClan(mainClan.getId());
        if (!allies.isEmpty()) {
            List<String> names = new ArrayList<>();
            for (int allyId : allies) {
                Clan ally = plugin.getClanManager().getClan(allyId);
                if (ally != null) names.add(ally.getName());
            }
            if (!names.isEmpty()) {
                lore.add(" &8+ &bAllianz: " + String.join(", ", names));
            }
        }
    }
}
