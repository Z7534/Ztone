package de.Z7534.ztone.clansystem.gui;

import de.Z7534.ztone.Ztone;
import de.Z7534.ztone.clansystem.models.Clan;
import de.Z7534.ztone.clansystem.models.ClanMember;
import de.Z7534.ztone.clansystem.models.ClanWar;
import de.Z7534.ztone.clansystem.models.Permission;
import de.Z7534.ztone.clansystem.utils.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class ClanWarDetailGUI extends AbstractGUI {

    private final Clan clan;
    private final ClanWar war;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM.yyyy HH:mm");

    public ClanWarDetailGUI(Ztone plugin, Player player, Clan clan, ClanWar war) {
        super(plugin, player, "§8⚔ Krieg-Details", 54);
        this.clan = clan;
        this.war = war;
    }

    @Override
    public void setup() {
        fillFancyBorder();

        int ourMainId = war.getMainClanIdForSide(clan.getId());
        if (ourMainId == -1) ourMainId = war.getAttackerClanId();
        int opponentMainId = war.getOpponent(ourMainId);

        Clan ourMain = plugin.getClanManager().getClan(ourMainId);
        Clan opponent = plugin.getClanManager().getClan(opponentMainId);
        String ourMainName = ourMain != null ? ourMain.getName() : "Unbekannt";
        String oppName = opponent != null ? opponent.getName() : "Unbekannt";

        boolean isAttacker = war.isAttacker(ourMainId);
        int ourPoints = isAttacker ? war.getAttackerPoints() : war.getDefenderPoints();
        int theirPoints = isAttacker ? war.getDefenderPoints() : war.getAttackerPoints();

        int ourDead = war.getDeadMainParticipants(ourMainId);
        int ourReq = war.getRequiredDeathsToLose(ourMainId);
        int theirDead = war.getDeadMainParticipants(opponentMainId);
        int theirReq = war.getRequiredDeathsToLose(opponentMainId);

        Set<Integer> ourAllies = war.getAlliesForMainClan(ourMainId);
        Set<Integer> theirAllies = war.getAlliesForMainClan(opponentMainId);

        List<String> centerLore = new ArrayList<>();
        centerLore.add("§7Gestartet: §e" + dateFormat.format(new Date(war.getStartedAt())));
        long durationMillis = (war.isActive() ? System.currentTimeMillis() : war.getEndedAt()) - war.getStartedAt();
        long minutes = (durationMillis / 1000) / 60;
        long hours = minutes / 60;
        minutes = minutes % 60;
        centerLore.add("§7Kampfdauer: §e" + hours + "h " + minutes + "m");
        centerLore.add("");
        centerLore.add("§7Fortschritt (75% Eliminierungen):");
        centerLore.add(" §a" + ourMainName + ": §c" + ourDead + "/" + ourReq + " §7ausgeschieden");
        centerLore.add(" §c" + oppName + ": §a" + theirDead + "/" + theirReq + " §7ausgeschieden");
        centerLore.add("");
        centerLore.add("§6Siegbedingung:");
        centerLore.add("§7Eliminiere §c75% §7der Gegner (1 Leben)!");
        centerLore.add("§7Allianzen zählen nicht zur Siegquote.");
        centerLore.add("");
        centerLore.add("§7Belohnung (bei Sieg aufgeteilt):");
        centerLore.add("§8» §e+400 Clan-Punkte");
        centerLore.add("§8» §a+100.000$ Clankasse");
        centerLore.add("§8» §b+3 Warps §7(mit Ally: §b+1 Warp/Clan§7)");

        setItem(4, new ItemBuilder(Material.NETHERITE_SWORD)
                .name("§c§l⚔ KRIEGS-STATISTIK ⚔")
                .lore(centerLore)
                .glow()
                .hideFlags()
                .build());

        List<String> ourBannerLore = new ArrayList<>();
        ourBannerLore.add("§7Punkte: §e" + ourPoints);
        ourBannerLore.add("§7Rolle: " + (isAttacker ? "§cAngreifer" : "§eVerteidiger"));
        ourBannerLore.add("§7Ausgeschieden: §c" + ourDead + "/" + ourReq);
        if (!ourAllies.isEmpty()) {
            ourBannerLore.add("§7Kriegs-Allies: §b" + formatClanNames(ourAllies));
        }
        setItem(2, new ItemBuilder(Material.CYAN_BANNER)
                .name("§a§l" + ourMainName + " §7(Eure Seite)")
                .lore(ourBannerLore)
                .build());

        List<String> theirBannerLore = new ArrayList<>();
        theirBannerLore.add("§7Punkte: §e" + theirPoints);
        theirBannerLore.add("§7Rolle: " + (!isAttacker ? "§cAngreifer" : "§eVerteidiger"));
        theirBannerLore.add("§7Ausgeschieden: §a" + theirDead + "/" + theirReq);
        if (!theirAllies.isEmpty()) {
            theirBannerLore.add("§7Kriegs-Allies: §b" + formatClanNames(theirAllies));
        }
        setItem(6, new ItemBuilder(Material.RED_BANNER)
                .name("§c§l" + oppName + " §7(Gegner)")
                .lore(theirBannerLore)
                .build());

        int[] dividerSlots = {13, 22, 31, 40};
        for (int ds : dividerSlots) {
            setItem(ds, new ItemBuilder(Material.ORANGE_STAINED_GLASS_PANE).name("§8⚔").build());
        }

        int[] leftSlots = {19, 20, 21, 28, 29, 30, 37, 38, 39};
        fillParticipantColumn(leftSlots, ourMain, "§a");

        int[] rightSlots = {23, 24, 25, 32, 33, 34, 41, 42, 43};
        fillParticipantColumn(rightSlots, opponent, "§c");

        ClanMember viewer = clan.getMember(player.getUniqueId());
        if (war.isActive() && war.involves(clan.getId()) && viewer != null && viewer.hasPermission(Permission.WAR_MANAGE)) {
            int invitableCount = plugin.getWarManager().getInvitableAllies(clan).size();
            setItem(48, new ItemBuilder(Material.LIGHT_BLUE_BANNER)
                    .name("§b§lAllianz zum Krieg einladen")
                    .lore(
                            "§7Lade eine verbündete Allianz",
                            "§7in diesen Clankrieg ein.",
                            "§7Verfügbar: §e" + invitableCount,
                            "",
                            "§e▸ Klicke zum Öffnen"
                    )
                    .build(), () -> new ClanWarAllyInviteGUI(plugin, player, clan, war).open());
        }

        addBackButton(49, () -> new ClanWarsGUI(plugin, player, clan).open());
        fillEmpty(Material.BLACK_STAINED_GLASS_PANE);
    }

    private void fillParticipantColumn(int[] slots, Clan mainClan, String colorPrefix) {
        if (mainClan == null) return;
        int idx = 0;
        Set<UUID> fighters = war.getParticipantsFor(mainClan.getId());
        for (UUID u : fighters) {
            if (idx >= slots.length) break;
            ClanMember m = mainClan.getMember(u);
            if (m == null) continue;
            boolean dead = war.isEliminated(u);
            int kills = war.getKillsForPlayer(u);

            List<String> pLore = new ArrayList<>();
            pLore.add("§7Clan: §e" + mainClan.getName());
            pLore.add("§7Rolle: §e" + m.getDisplayRankName());
            pLore.add("§7Status: " + (dead ? "§4§l☠ AUSGESCHIEDEN" : "§a§l❤ IM KAMPF (1 Leben)"));
            pLore.add("§7Kills im Krieg: §b" + kills);

            setItem(slots[idx++], new ItemBuilder(Material.PLAYER_HEAD)
                    .skullOwner(m.getUuid())
                    .name((dead ? "§8§m" : colorPrefix) + m.getName())
                    .lore(pLore)
                    .build());
        }
        // Auch Kämpfer der beigetretenen Kriegs-Allianzen anzeigen
        for (int allyId : war.getAlliesForMainClan(mainClan.getId())) {
            Clan ally = plugin.getClanManager().getClan(allyId);
            if (ally == null) continue;
            for (UUID u : war.getParticipantsFor(allyId)) {
                if (idx >= slots.length) break;
                ClanMember m = ally.getMember(u);
                if (m == null) continue;
                boolean dead = war.isEliminated(u);
                int kills = war.getKillsForPlayer(u);

                List<String> pLore = new ArrayList<>();
                pLore.add("§7Allianz: §b" + ally.getName() + " §8(zählt nicht zur Quote)");
                pLore.add("§7Rolle: §e" + m.getDisplayRankName());
                pLore.add("§7Status: " + (dead ? "§4§l☠ AUSGESCHIEDEN" : "§b§l❤ ALLIANZ-KÄMPFER (1 Leben)"));
                pLore.add("§7Kills im Krieg: §b" + kills);

                setItem(slots[idx++], new ItemBuilder(Material.PLAYER_HEAD)
                        .skullOwner(m.getUuid())
                        .name((dead ? "§8§m" : "§b") + m.getName())
                        .lore(pLore)
                        .build());
            }
        }
    }

    private String formatClanNames(Set<Integer> ids) {
        List<String> names = new ArrayList<>();
        for (int id : ids) {
            Clan c = plugin.getClanManager().getClan(id);
            if (c != null) names.add(c.getName());
        }
        return String.join(", ", names);
    }
}
