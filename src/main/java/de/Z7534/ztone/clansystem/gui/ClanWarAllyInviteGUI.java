package de.Z7534.ztone.clansystem.gui;

import de.Z7534.ztone.Ztone;
import de.Z7534.ztone.clansystem.models.Clan;
import de.Z7534.ztone.clansystem.models.ClanWar;
import de.Z7534.ztone.clansystem.utils.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class ClanWarAllyInviteGUI extends AbstractGUI {

    private final Clan clan;
    private final ClanWar war;

    public ClanWarAllyInviteGUI(Ztone plugin, Player player, Clan clan, ClanWar war) {
        super(plugin, player, "§8⚔ Allianz zum Krieg einladen", 54);
        this.clan = clan;
        this.war = war;
    }

    @Override
    public void setup() {
        fillFancyBorder();

        List<Clan> invitable = plugin.getWarManager().getInvitableAllies(clan);

        if (invitable.isEmpty()) {
            setItem(22, new ItemBuilder(Material.BARRIER)
                    .name("§cKeine einladbaren Allianzen")
                    .lore(
                            "§7Alle eure Allianzen sind entweder bereits",
                            "§7im Krieg, mit beiden Parteien verbündet",
                            "§7oder haben keine PvP-berechtigten Mitglieder."
                    )
                    .build());
        } else {
            int[] slots = {
                    10, 11, 12, 13, 14, 15, 16,
                    19, 20, 21, 22, 23, 24, 25,
                    28, 29, 30, 31, 32, 33, 34
            };
            int idx = 0;
            for (Clan ally : invitable) {
                if (idx >= slots.length) break;
                List<String> lore = new ArrayList<>();
                lore.add("§7Mitglieder: §e" + ally.getMemberCount());
                lore.add("§7Level: §e" + ally.getLevel());
                lore.add("");
                lore.add("§7Hinweis: Die Allianz muss die");
                lore.add("§7Einladung im Chat annehmen.");
                lore.add("§7Belohnung wird bei Sieg aufgeteilt.");
                lore.add("");
                lore.add("§a▸ Klicke zum Einladen");

                setItem(slots[idx++], new ItemBuilder(Material.LIGHT_BLUE_BANNER)
                        .name("§b§l" + ally.getName())
                        .lore(lore)
                        .build(), () -> {
                    plugin.getWarManager().inviteAllyToWar(clan, ally, player);
                    player.closeInventory();
                });
            }
        }

        addBackButton(49, () -> new ClanWarDetailGUI(plugin, player, clan, war).open());
        fillEmpty(Material.BLACK_STAINED_GLASS_PANE);
    }
}
