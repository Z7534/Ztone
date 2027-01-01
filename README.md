# 🛡️ Ztone – All-in-One Server-System

Willkommen in der offiziellen Dokumentation für **Ztone** (Version 1.16.0).  
Ztone ist eine hochgradig optimierte, modulare All-in-One-Lösung für Minecraft Paper-, Purpur- und Leaf-Server (kompatibel mit Java 21 & Java 25).

---

## 📑 Inhaltsverzeichnis
1. [Übersicht & Module](#-übersicht--module)
2. [Clan-System & Clankasse](#1-clan-system--clankasse)
3. [Claims-System (Grundstücksverwaltung)](#2-claims-system-grundstücksverwaltung)
4. [PvPManager & Combat-System](#3-pvpmanager--combat-system)
5. [StoneAttack (Leaderboards, PlayerLimit, Performance)](#4-stoneattack-leaderboards-playerlimit-performance)
6. [DeathChest (Todeskisten)](#5-deathchest-todeskisten)
7. [ClearLag (Item-Bereinigung)](#6-clearlag-item-bereinigung)
8. [PlayRewards (Spielzeit & Streak-Belohnungen)](#7-playrewards-spielzeit--streak-belohnungen)
9. [StoneVoice (VoiceChat-Admin-Tools)](#8-stonevoice-voicechat-admin-tools)
10. [Stonemute (Eigenständiges Plugin)](#9-stonemute-eigenständiges-plugin)
11. [MapControl (Minimap- & Radar-Steuerung)](#10-mapcontrol-minimap--radar-steuerung)
12. [Stonelog & Hauptverwaltung](#11-stonelog--hauptverwaltung)
13. [StoneSit (Sitzen, Hinlegen & Spielerstapeln)](#12-stonesit-sitzen-hinlegen--spielerstapeln)
14. [Globale Konfiguration, Auto-Updater & Datenbank](#13-globale-konfiguration-auto-updater--datenbank)
15. [PlaceholderAPI Gesamtübersicht](#14-placeholderapi-gesamtübersicht)
16. [Kompilierung & Entwicklung](#15-kompilierung--entwicklung)
17. [Changelog v1.1.0](#16-changelog-v110)
18. [Changelog v1.1.2](#17-changelog-v112)
19. [Changelog v1.1.3](#18-changelog-v113)
20. [Changelog v1.1.5](#19-changelog-v115)
21. [Changelog v1.1.6](#20-changelog-v116)
22. [Changelog v1.1.8](#21-changelog-v118)
23. [Changelog v1.1.9](#22-changelog-v119)
24. [Changelog v1.1.10](#23-changelog-v1110)
25. [Changelog v1.1.11](#24-changelog-v1111)
26. [Changelog v1.1.12](#25-changelog-v1112)
27. [Changelog v1.1.13](#26-changelog-v1113)
28. [Changelog v1.1.14](#27-changelog-v1114)
29. [Changelog v1.1.15](#28-changelog-v1115)
30. [Changelog v1.1.16](#29-changelog-v1116)
31. [Changelog v1.1.17](#30-changelog-v1117)
32. [Changelog v1.1.18](#31-changelog-v1118)
33. [Changelog v1.1.19](#32-changelog-v1119)
34. [Changelog v1.1.20](#33-changelog-v1120)
35. [Changelog v1.1.21](#34-changelog-v1121)
36. [Changelog v1.2.0](#35-changelog-v120)
37. [Changelog v1.3.0](#36-changelog-v130)
38. [Changelog v1.3.1](#37-changelog-v131)
39. [Changelog v1.3.2](#changelog-v132)
40. [Changelog v1.4.0](#changelog-v140)
41. [Changelog v1.5.0](#changelog-v150)
42. [Changelog v1.5.1](#changelog-v151)
43. [Changelog v1.6.0](#changelog-v160)
44. [Changelog v1.6.1](#changelog-v161)
45. [Changelog v1.6.2](#changelog-v162)
46. [Changelog v1.6.3](#changelog-v163)
47. [Changelog v1.6.4](#changelog-v164)
48. [Changelog v1.6.5](#changelog-v165)
49. [Changelog v1.7.0](#changelog-v170)
50. [Changelog v1.8.0](#changelog-v180)
51. [Changelog v1.9.0](#changelog-v190)
52. [Changelog v1.9.1](#changelog-v191)
53. [Changelog v1.9.2](#changelog-v192)
54. [Changelog v1.9.3](#changelog-v193)
55. [Changelog v1.9.4](#changelog-v194)
56. [Changelog v1.9.5](#changelog-v195)
57. [Changelog v1.10.0](#changelog-v1100)
58. [Changelog v1.10.1](#changelog-v1101)
59. [Changelog v1.11.0](#changelog-v1110)
60. [Changelog v1.12.0](#changelog-v1120)
61. [Changelog v1.12.1](#changelog-v1121)
62. [Changelog v1.12.2](#changelog-v1122)
63. [Changelog v1.13.0](#changelog-v1130)
64. [Changelog v1.13.1](#changelog-v1131)
65. [Changelog v1.13.2](#changelog-v1132)
66. [Changelog v1.14.0](#changelog-v1140)
67. [Changelog v1.14.1](#changelog-v1141)
68. [Changelog v1.15.0](#changelog-v1150)
69. [Changelog v1.16.0](#changelog-v1160)

---

## 🧩 Übersicht & Module

Ztone bündelt alle wichtigen Core-Features für moderne Survival- und SMP-Netzwerke in einem einzigen Plugin:
* **Clansystem:** Eigene Clans, Ränge mit detaillierten Rechten, Clankasse mit automatischem Steuersystem (zyklischer Einzug, Kassenstaffeln, 14 Tage Schonfrist) und Zinsen/Schulden (Schuldensperre bei Minus), Clan-Homes, Clan-Warps, Clankriege (12h Cooldown, Max. 1 Krieg, Settings-Toggle ab Level 7) und Allianzen. Einheitlicher Prefix und Small-Caps.
* **Claims:** Chunk-basiertes Claiming mit interaktiver Karten-GUI, Rechteck-/2-Ecken-Auswahl per Sneak+Klick, automatischem Claim-Merging für aneinandergrenzende Grundstücke, WorldGuard-Flag-Integration (/rg flag <region> claim allow/deny), granularen Schutzflags, Subclaims, Trusted- und Ban-System sowie Anti-Combat-Fluchtsperre.
* **PvPManager:** Umfassender Combat-Tag, Spawn-/Respawn-Schutz, Anti-CombatLog, Anti-Kill-Abuse und strenge PvP-Hierarchie (Wildnis: Dimensions- & Spielerstatus; Claims: standardmäßig deaktiviert, außer bei Clankrieg oder Admin-Override).
* **StoneAttack:** Modulare Dual-Mode-Leaderboards (Custom-Resourcepack-UI + automatischer Fallback) mit pixelgenauem 4-Spalten-Layout, dynamischer Höhenskalierung (3–12 Blöcke), automatischer Namens-Skalierung und Instant-Raycast-Buttons sowie dynamisches PlayerLimit und TPS/MSPT-Serverüberwachung.
* **DeathChest:** Sichere Todeskisten mit Restart-Persistenz, Anti-Rollback, automatischer Hologramm-Bereinigung, Killer-Lock-Bypass, Echtzeit-Chatbenachrichtigung beim Plündern sowie welt-/dimensionsbasierter Deaktivierung (inkl. Multiverse-Core-Welten für Vanilla-Verhalten).
* **ClearLag:** Intelligente Boden-Item-Bereinigung mit Countdown-Warnungen und Actionbar.
* **ItemStacker:** Performance-Modul, das identische Boden-Items (auch 1er- und 16er-Items wie Schwerter, Rüstungen, Tränke oder Enderperlen) unbegrenzt zu **1 Entity** inkl. CustomName-Display zusammenfasst – 100 % dupe-frei für Spieler, Mobs und Hopper sowie voll kompatibel mit ClearLag.
* **PlayRewards:** Tägliche Belohnungen, Playtime-Tracking und Streak-System mit Schutzpunkten.
* **StoneVoice:** SimpleVoiceChat-Gruppenüberwachung für Admins inkl. Beitritts-Alerts (*Hinweis: Stonemute wurde als eigenständiges Plugin nach C:\Stonemute ausgelagert*).
* **MapControl:** Erzwingen von Fairplay-Regeln für Client-Minimaps (Xaero, JourneyMap, VoxelMap).
* **Stonelog:** Hochperformantes Discord-Audit-Logging mit automatischem Multi-Embed-Batching (bis zu 10 Embeds/Request), parallelen URL-Queues und Exempt-Berechtigung.
* **StoneSit:** *Wurde ab Version 1.2.0 als eigenständiges Plugin (`Stonesit`) ausgelagert (volle Claims- & PvP-Integration bleibt über optionale Hooks erhalten).*
* **DragonEgg:** Schutz-, Quest- und PvP-System für das gesicherte Drachenei (permanentes Leuchten des Trägers, erzwungenes PvP, uneingeschränkter Claim-Zutritt, volle Container-Sperre, wöchentliche `/dragonquest`-Quest inkl. 7-Tage-Offline-/Ablauf-Einzug in den Admin-Vault `/dragonegg vault` mit Original-ItemStack).
* **Auto-Config-Sync:** Automatisches Ergänzen neuer Funktionen und Konfigurationsoptionen bei Versionsupdates direkt in bestehende `.yml`-Dateien.

---

## 1. Clan-System & Clankasse

### 🔹 Spieler-Befehle (`/clan`)
*Erfordert standardmäßig die Berechtigung:* `clansystem.use`

| Befehl | Beschreibung | Benötigte Berechtigung |
| :--- | :--- | :--- |
| `/clan` | Öffnet das interaktive Hauptmenü des Clans (oder No-Clan-Menü) | `clansystem.use` |
| `/clan create <Name>` | Erstellt einen neuen Clan | `clansystem.create` |
| `/clan disband` | Löst den eigenen Clan auf (mit Bestätigungs-GUI) | Leader-Recht |
| `/clan leave` | Verlässt den aktuellen Clan | `clansystem.leave` |
| `/clan invite <Spieler>` | Lädt einen Spieler in den Clan ein | `clansystem.invite` |
| `/clan accept` | Nimmt eine ausstehende Clan-Einladung an | `clansystem.join` |
| `/clan apply <Clan>` | Sendet eine Bewerbung an einen offenen Clan | `clansystem.join` |
| `/clan join <Clan>` | Tritt einem öffentlich zugänglichen Clan bei | `clansystem.join` |
| `/clan kick <Spieler>` | Wirft ein Mitglied aus dem Clan | `clansystem.kick` |
| `/clan sethome` | Setzt das Clan-Home an der aktuellen Position | `clansystem.home` |
| `/clan home` | Teleportiert zum Clan-Home (mit Warmup/Cooldown) | `clansystem.home` |
| `/clan delhome` | Löscht das bestehende Clan-Home | `clansystem.home` |
| `/clan warps` | Öffnet die Liste aller Clan-Warps | `clansystem.warp` |
| `/clan setwarp <Name>` | Erstellt einen neuen Clan-Warp | `clansystem.warp` |
| `/clan warp <Name>` | Teleportiert zu einem Clan-Warp | `clansystem.warp` |
| `/clan delwarp <Name>` | Löscht einen Clan-Warp | `clansystem.warp` |
| `/clan chest` | Öffnet die virtuelle Clan-Truhe | `clansystem.chest` |
| `/clan quests` | Öffnet die wöchentlichen Clan-Quests (mit Kassen-, Punkte- & Steuer-Rabatt-Belohnungen) | `clansystem.use` |
| `/clan log` | Öffnet das paginierte Clan-Aktivitäts- & Truhen-Log (mit Kategorie-Filter) | `clansystem.use` |
| `/clan ping [Notiz]` | Markiert deine Position für alle Clan-Mitglieder mit Actionbar-Richtungspfeil & Partikel-Säule | `clansystem.use` |
| `/clan bank` | Öffnet das Clan-Bankkonto (Einzahlen/Auszahlen/Historie) | `clansystem.bank` |
| `/clan bank deposit <Betrag>` | Zahlt Geld auf das Clankonto ein | `clansystem.bank.deposit` |
| `/clan bank withdraw <Betrag>`| Hebt Geld vom Clankonto ab | `clansystem.bank.withdraw` |
| `/clan bank top` | Zeigt die reichsten Clans des Servers | `clansystem.bank.top` |
| `/clan taxes` | Zeigt anstehende Steuern, Schonfrist und nächste Fälligkeit *(Aliase: `/clan bank taxes`, `/clan steuern`)* | `clansystem.bank` |
| `/clan info [Clan]` | Zeigt Informationen über den eigenen oder fremden Clan | `clansystem.info` |
| `/clan list` | Listet alle Clans des Servers sortiert nach Punkten auf | `clansystem.list` |
| `/clan chat <Nachricht>` | Schreibt in den privaten Clan-Chat (Präfix: `#`) | `clansystem.chat` |
| `/clan allychat <Nachricht>`| Schreibt in den Allianz-Chat (Präfix: `##`) | `clansystem.ally` |
| `/clan ally <Clan>` | Sendet/akzeptiert eine Allianz-Anfrage | `clansystem.ally` |
| `/clan enemy <Clan>` | Erklärt einem Clan die Feindschaft | `clansystem.enemy` |
| `/clan war <Clan>` | Startet oder verwaltet einen Clankrieg | `clansystem.war` |
| `/clan surrender` | Kapituliert im laufenden Clankrieg | `clansystem.war` |
| `/clan stats` | Zeigt die Kriegs- und Kampfstatistiken des Clans | `clansystem.stats` |
| `/clan rank create <Name>` | Erstellt einen neuen Rang im Clan | `clansystem.rank` |
| `/clan rank delete <Name>` | Löscht einen Clan-Rang | `clansystem.rank` |
| `/clan rank set <Spieler> <Rang>` | Weist einem Mitglied einen Rang zu | `clansystem.rank` |
| `/clan rank list` | Listet alle Ränge des Clans auf | `clansystem.rank` |
| `/clan rank permissions` | Öffnet das Berechtigungsmenü für Ränge | `clansystem.rank` |

---

### 🔹 Admin-Befehle (`/clanadmin`)
*Hauptberechtigung:* `clansystem.admin`

| Befehl | Beschreibung | Berechtigung |
| :--- | :--- | :--- |
| `/clanadmin reload` | Lädt alle Clan-Konfigurationsdateien neu | `clansystem.admin.reload` |
| `/clanadmin disband <Clan>` | Löst einen beliebigen Clan zwangsweise auf | `clansystem.admin.disband` |
| `/clanadmin setleader <Clan> <Spieler>` | Setzt einen neuen Anführer für einen Clan | `clansystem.admin.setleader` |
| `/clanadmin promote <Spieler> [Clan]` | Befördert einen Spieler im Clan | `clansystem.admin.promote` |
| `/clanadmin demote <Spieler> [Clan]` | Degradiert einen Spieler im Clan | `clansystem.admin.demote` |
| `/clanadmin addpoints <Clan> <Menge>` | Fügt einem Clan Ranglisten-Punkte hinzu | `clansystem.admin.points` |
| `/clanadmin removepoints <Clan> <Menge>`| Zieht einem Clan Punkte ab | `clansystem.admin.points` |
| `/clanadmin info <clan\|player> <Name>` | Zeigt detaillierte Clan-Infos inkl. Clankasse, Allianzen, aktiven Kriegen & Mitgliederliste | `clansystem.admin.info` |
| `/clanadmin bank <set\|take\|give> <Clan> <Betrag>` | Setzt, reduziert oder erhöht den Clankassen-Stand eines Clans (inkl. Kassenbuch-Log & Suffixen wie `k`, `m`, `b`) | `clansystem.admin.bank` |
| `/clanadmin setlevel <Clan> <Level>` | Setzt das Level eines Clans manuell | `clansystem.admin.level` |
| `/clanadmin spy` | Schaltet den Clan- und Allianz-Chat-Spion ein/aus | `clansystem.admin.spy` |
| `/clanadmin reset` | Bereinigt die gesamte Clan-Datenbank (Vorsicht!) | `clansystem.admin.reset` |
| `/clanadmin taxes [run\|info]` | Verwaltet das Steuersystem (Zyklus-Status einsehen oder sofortigen Einzug auslösen) | `clansystem.admin.taxes` |
| `/clanadmin inactivity <exempt\|unexempt\|list\|info\|reset\|cleanup>` | Verwaltet das 40-Tage-Clan-Inaktivitäts-Cleanup inkl. Schutz für abgemeldete Clans | `clansystem.admin.inactivity` |

---

### 🔹 Clan-Steuersystem & Kassenstaffeln
Ztone 1.1.3 führt ein vollautomatisches, konfigurierbares Steuersystem für Clans ein (`clansystem/config.yml`):
* **Zyklischer Steuereinzug:** Steuern werden in festen Abständen (Standard: alle 7 Tage) serverweit direkt aus der Clankasse abgezogen.
* **Persistenter Einzugszeitpunkt:** Der Zeitstempel des letzten Steuereinzugs wird in der SQLite-Datenbank (`metadata`-Tabelle) gespeichert. Server-Restarts oder Downtimes stören den Zyklus nicht.
* **Berechnungsformel:**
  $$\text{Gesamtsteuer} = \text{Level-Basiswert} + (\text{Clankasse} \times \text{Multiplikator}) + \text{Flat-Steuer}$$
* **Staffel-Multiplikatoren (`balance-brackets`):**
  * `0 $` bis `50.000 $`: 0.00 Multiplikator (+ 0 $ Flat)
  * `50.000 $` bis `100.000 $`: 0.01 (1%) Multiplikator (+ 500 $ Flat)
  * `100.000 $` bis `500.000 $`: 0.02 (2%) Multiplikator (+ 1.500 $ Flat)
  * `500.000 $` bis `1.000.000 $`: 0.03 (3%) Multiplikator (+ 5.000 $ Flat)
  * `1.000.000 $`+: 0.05 (5%) Multiplikator (+ 10.000 $ Flat)
* **14 Tage Schonfrist:** Neu gegründete Clans sind in den ersten 14 Tagen (`grace-period-days: 14`) von allen Steuern befreit.
* **Schuldensperre bei Zahlungsunfähigkeit:**
  * Reicht das Guthaben nicht aus, wird die Steuer trotzdem voll abgebucht – der Clan gerät ins **Minus** (Schulden).
  * Solange der Clan im Minus ist, greift die vollständige Clan-Sperre (keine Homes, Warps, Kisten, Kriege etc.), bis der Betrag per `/clan deposit` ausgeglichen ist.
* **Transparenz & GUI:**
  * Jede Steuerabbuchung wird im Transaktionsverlauf (`/clan bank` / Kassenbuch) mit Typ `Steuern` (orangefarbener Farbstoff) dokumentiert.
  * Das Clankassen-Icon (Slot 31) im Clan-Hauptmenü zeigt die nächste voraussichtliche Steuer oder verbleibende Schonfrist-Tage an.
  * Spieler können per `/clan taxes` (oder `/clan bank taxes`) eine detaillierte Kostenaufstellung und den nächsten Fälligkeitszeitpunkt abrufen.

---

### 🔹 Clan-Ränge & Leader-Befugnisse
* **Volle Leader-Freiheit:** Der Clan-Owner (Leader) unterliegt keinen Rang-Prioritätsbeschränkungen mehr. Er kann jedes Mitglied zum höchsten Unterrang (z. B. Co. Owner) befördern, degradieren oder aus dem Clan entfernen.
* **Granulare Rechteverwaltung:** Jeder Rang kann mit individuellen Rechten ausgestattet werden (Bauen im Claim, Clantruhe, Einladungen, Clankasse, Warps, Kriegserklärungen).

---

## 2. Claims-System (Grundstücksverwaltung)

### 🔹 Spieler-Befehle (`/claim`)
*Erfordert standardmäßig die Berechtigung:* `claims.use`

| Befehl | Beschreibung |
| :--- | :--- |
| `/claim` | Öffnet die interaktive Karten-GUI zur visuellen Verwaltung von Chunks |
| `/claim auto` | Claimt den Chunk, auf dem der Spieler gerade steht |
| `/claim unclaim` | Gibt den aktuellen Chunk frei |
| `/claim unclaimall` | Gibt alle Grundstücke des Spielers frei (mit Sicherheitsabfrage) |
| `/claim trust <Spieler>` | Öffnet die Rechte-Verwaltung für einen Spieler auf diesem Claim |
| `/claim untrust <Spieler>` | Entzieht einem Spieler alle Rechte auf dem Claim |
| `/claim ban <Spieler>` | Bannt einen Spieler vom Claim (wird an die Grenze teleportiert) |
| `/claim unban <Spieler>` | Hebt den Bann für einen Spieler auf |
| `/claim list` | Listet alle eigenen Claims mit Koordinaten und Welt auf |
| `/claim pay <Spieler> <Anzahl>` | Überträgt Claim-Blöcke/Slots an einen anderen Spieler |
| `/claim settings` | Öffnet das Einstellungsmenü für Flags (PVP, Explosionen, Mobs etc.) |

#### 📐 Claim-Auswahlmodus (Einzel-Chunks & 2-Ecken-Rechteck)
* **Einzelne Chunks markieren:** Im Claim-Modus (`/claim` → *Claimen*) markiert ein normaler Links- oder Rechtsklick auf einen Block einzelne Chunks zum Claimen bzw. Freigeben (ohne die Ecken-Auswahl zu beeinflussen).
* **2-Ecken-Auswahl (Sneak + Klick):**
  * **1. Sneak + Klick:** Setzt **Ecke 1** (auf der Offhand-Claim-Karte und als Partikelgrenze türkis hervorgehoben).
  * **2. Sneak + Klick:** Setzt **Ecke 2** und markiert automatisch alle freien Chunks im aufgespannten Rechteck.
  * **Unabhängigkeit:** Normale Klicks *ohne* Sneaken davor, zwischen Ecke 1 & Ecke 2 oder danach markieren regulär einzelne Chunks und überschreiben Ecke 1 **nicht**.
  * **Sofort-Prüfung belegter Chunks:** Befinden sich im Rechteck bereits geclaimte Chunks, werden diese übersprungen (nicht markiert), alle übrigen freien Chunks im Bereich werden regulär markiert und der Spieler wird **direkt beim Setzen von Ecke 2** im Chat informiert.

---

### 🔹 Admin-Befehle (`/staffclaim`)
*Hauptberechtigung:* `claims.admin`

| Befehl | Beschreibung | Berechtigung |
| :--- | :--- | :--- |
| `/staffclaim bypass [on\|off] [Spieler]` | Aktiviert den Administrator-Bypass für alle Claims | `claims.admin.bypass` |
| `/staffclaim unclaim` | Löscht den Claim an der aktuellen Position zwangsweise | `claims.admin.unclaim` |
| `/staffclaim info` | Zeigt Besitzer, Erstellungsdatum und Flags des aktuellen Chunks | `claims.admin.info` |
| `/staffclaim reload` | Lädt `config.yml` und `messages.yml` des Claims-Moduls neu | `claims.admin.reload` |
| `/staffclaim inactivity <exempt\|unexempt\|list\|info\|reset\|cleanup>` | Verwaltet das 40-Tage-Inaktivitäts-Cleanup inkl. Abmelde-Schutz (`exempt`) & Vorschau/Cleanup | `claims.admin.inactivity` |
| `/claimspvpoverride [on\|off\|toggle\|player\|list]` | Schaltet PvP auf einem Claim frei *(Aliase: `/pvpclaimbypass`, `/claimpvpbypass`, `/pvpclaim`, `/pvpclaimoverride`)* | `claims.admin.pvpbypass` |

---

### 🔹 Claim-Flags & Schutzrechte
Jeder Claim-Besitzer kann pro Spieler oder global folgende Rechte vergeben:
* `BUILD`: Blöcke abbauen und platzieren.
* `CONTAINERS`: Kisten, Fässer, Chiseled Bookshelves, Shelves (Regale), Braustände, Trichter öffnen.
* `DOORS`: Türen, Falltüren, Zauntore öffnen/schließen.
* `REDSTONE`: Knöpfe, Hebel und Druckplatten betätigen.
* `VEHICLES`: Boote, Loren und Flöße platzieren, fahren oder abbauen.
* `ENTITY_INTERACT`: Rüstungsständer, Bilderrahmen, Glow-Frames, Endkristalle nutzen/abbauen; Enderperlen & Wind Charges werfen (Selbstanwendung wie Wind Charge Boost/Jump in Claims erlaubt).
* `ATTACK_MOBS`: Tiere, Dorfbewohner und passive Mobs schlagen (Monster-Notwehr ist immer erlaubt).
* `BUCKETS`: Wasser-, Lava- und Eimer-Nutzung.
* `SPAWNER`: SmartSpawner GUI öffnen und Mob-Spawner modifizieren/abbauen.
* `FIRE_EXPLOSIONS`: Feuerzeug, TNT-Zündung und Explosionen.
* `PVP`: Nur relevant, wenn ein Claim durch Admins mit `/claimspvpoverride` freigegeben ist.

---

### 🔹 WorldGuard-Integration (Custom-Flag `claim`)
Ztone 1.1.3 ersetzt die alte pauschale Regionenblockade durch ein natives WorldGuard StateFlag:
* **Offizieller WorldGuard-Flag:**
  * Flag-Name: `claim` (Standardwert: `ALLOW`).
  * Erscheint bei `/rg flags <region>` direkt unter den **Third-Party Flags** (mit Klick-Optionen für `Allow` und `Deny`).
* **Granulare Steuerung:**
  * `/rg flag <region> claim deny`: Verbietet das Claimen von Chunks innerhalb dieser Region (z. B. für Spawns oder Server-Events).
  * `/rg flag <region> claim allow`: Erlaubt das Claimen (Standardverhalten aller Regionen).
  * `/rg flag __global__ claim deny`: Verbietet Claiming weltweit, sodass Claims nur in Zonen mit explizitem `claim: allow` gesetzt werden können.
* **Hierarchien & Prioritäten:**
  * Schneidet ein Chunk mehrere Regionen, bestimmt die Region mit der höchsten Priorität das Verhalten. Bei gleicher Priorität sticht `DENY`.

---

### 🔹 Combat-Sperre für Claims (Anti-Combat-Flucht & ~10-Block-Pushback)
> [!IMPORTANT]
> **Claim-Eintrittsverbot & Wegschleudern im Kampf:**  
> Spieler mit aktivem Combat-Tag können fremde oder geschützte Claims **nicht betreten** und bleiben nicht an der Grenze hängen.  
> Jeder Versuch (Laufen, Sprinten, Elytra-Gleiten/Feuerwerk, Boote, Minecarts, Reittiere, Enderperlen, Chorusfrüchte) wird zuverlässig abgewehrt: Der Spieler wird sauber **~10 Blöcke vom Claim weggeschleudert** (konfigurierbar über `Anti Border Hopping.Push Back.Target Blocks` in `pvpmanager/config.yml`), aktives Elytra-Gleiten sowie angeheftete Boost-Feuerwerksraketen werden gestoppt (inkl. kurzer Glide-Sperre über `Glide Lock Millis`), und Fahrzeuge/Reittiere werfen getaggte Insassen vor der Grenze ab.  
> Befindet sich ein Spieler beim Taggen bereits im Claim, wird er automatisch an den nächsten freien Rand befördert und weggeschleudert.  
> **Ausnahmen:**  
> 1. Claims, auf denen Admins PvP per `/claimspvpoverride` freigeschaltet haben.  
> 2. Admins mit aktivem Bypass (`claims.admin.bypass`, `/pvpoverride` oder `/claimspvpoverride player`).

---

## 3. PvPManager & Combat-System

### 🔹 PvP & Combat-Befehle

| Befehl | Aliase | Beschreibung | Berechtigung |
| :--- | :--- | :--- | :--- |
| `/pvp [on\|off]` | `/togglepvp`, `/pvptoggle` | Schaltet den eigenen PvP-Status um | `pvpmanager.command.pvp` |
| `/pvpoverride [Spieler]` | `/pvpo` | Erlaubt Admins, Spieler überall anzugreifen (Bypass) | `pvpmanager.command.override` |
| `/pvpinfo [Spieler]` | - | Zeigt detaillierte PvP- und Combat-Informationen an | `pvpmanager.command.pvpinfo` |
| `/pvpstatus [Spieler]` | - | Zeigt den aktuellen PvP-Status eines Spielers | `pvpmanager.command.pvpstatus` |
| `/pvplist` | `/listpvp` | Listet den PvP-Status aller Online-Spieler auf | `pvpmanager.command.pvplist` |
| `/pvptag [Spieler] [Zeit]` | `/combattag`, `/tag` | Zeigt verbleibende Tag-Zeit oder taggt manuell | `pvpmanager.command.tag` |
| `/untag [Spieler\|*]` | - | Entfernt den Combat-Tag von einem oder allen Spielern | `pvpmanager.command.untag` |
| `/teleportoverride [Spieler]`| - | Erlaubt Teleportation trotz Combat-Tag | `pvpmanager.command.teleportoverride` |
| `/pvpdimensiontoggle <Dim> <on\|off> [--force]` | - | Schaltet PvP für eine Dimension permanent ein/aus | `pvpmanager.command.pvpdimensiontoggle` |
| `/announce <Nachricht>` | - | Sendet einen serverweiten Broadcast | `pvpmanager.command.announce` |
| `/soup` | - | Füllt leere Schüsseln im Inventar mit Pilzsuppe | `pvpmanager.command.soup` |
| `/testrace` | - | Debug-Befehl für Entwickler | `pvpmanager.command.testrace` |

---

### 🔹 Die vollständige PvP-Logik
> [!IMPORTANT]
> **Hierarchie der Kampfbeschränkungen:**
> 1. **Unclaimed Terrain (Wildnis):**  
>    * In nicht-forcierten Welten entscheidet der persönliche Spielerstatus (`/pvp on/off`). Haben beide Spieler `/pvp on`, können sie kämpfen.  
>    * Hat ein Spieler ``/pvp off``, kann er weder andere angreifen noch von ihnen angegriffen werden.  
>    * Bei forcierten Dimensionen (`--force`) greift der globale Dimensions-Status zwingend für alle Spieler ohne Ausnahmerechte.  
> 2. **Claims:**  
>    * PvP ist auf Claims standardmäßig **vollständig deaktiviert**, unabhängig vom `/pvp`-Status der Spieler.  
>    * Ausnahme A: Ein Admin hat mit `/claimspvpoverride` PvP auf diesem Claim aktiviert (verhält sich dann wie Wildnis).  
>    * Ausnahme B: Die Kontrahenten befinden sich in einem aktiven **Clankrieg** (`/clan war`).  
>    * Ausnahme C: Ein Admin besitzt `/pvpoverride` oder den individuellen Admin-Bypass.  
> 3. **Selbstinteraktion & Movement:**  
>    * Wind Charges und Enderperlen auf sich selbst (z. B. Boost-Sprünge) triggern niemals irrtümlich eine PvP-Schadensverweigerung.

* **Combat-Tag:** Bei Schaden oder aggressiven Aktionen (auch feindliche Wind Charges/Enderperlen) wird der Combat-Tag aktiviert. Befehle, Fliegen, Gamemode und Elytren werden temporär blockiert.
* **Anti-CombatLog:** Verlässt ein Spieler den Server im Kampf, wird er getötet, sein Loot gedroppt und Blitze schlagen an seiner Position ein.
* **Respawn-Schutz:** Frisch respawnte Spieler erhalten temporären Schutz vor Schaden und Angriffen.

---

## 4. StoneAttack (Leaderboards, PlayerLimit, Performance)

### 🔹 Leaderboard-Befehle (`/leaderboard`)
Verwaltet interaktive, wandgebundene Ranglisten-Hologramme für Bestenlisten (`playtime`, `kills`, `deaths`, `money`).  
*Design & Technik (v1.1.8):*
* **Dual-Mode-Rendering:** Spieler mit geladenem Resourcepack sehen das maßgeschneiderte **Custom-Leaderboard-UI** (`stoneattack:leaderboard_bg_top` / `_row` / `_filler` / `_footer`), während Spieler ohne Pack automatisch ein sauberes Dark-Grey/Aqua-Fallback-Panel erhalten.
* **Modulare Höhenskalierung (3 bis 12 Blöcke):** Der Hintergrund wird im 256-Pixel-pro-Block-Raster aus Kopfstück, beliebig vielen 42px-Reihen-Modulen, Füller und Fußstück gestapelt. Dadurch sitzt jede Zeile bei jeder Board-Höhe (z. B. Höhe 3 = 10 Plätze, Höhe 4 = 16 Plätze, Höhe 5 = 22 Plätze) unverzerrt und pixelgenau in ihrem Slot.
* **Pixelgenaues 4-Spalten-Layout:** Ränge (`➊`, `➋`, `➌`, `#4`…), Spielernamen, Trennpfeile (`»`) und rechtsbündige Werte/Icons sind in vier exakt vermessenen Spalten ausgerichtet. Überlange Spielernamen werden automatisch kleiner skaliert, statt über den Rand oder in den Pfeil zu ragen.
* **Instant-Raycast-Buttons:** Umschalten zwischen `GLOBAL`, `MONAT`, `WOCHE` sowie Seitenwechsel (`‹` / `›`) reagieren ohne Verzögerung (0 ms / 1-Tick-Animation) per Direktklick oder Blickrichtungs-Raycast auf bis zu 8 Blöcke Distanz.

*Berechtigung:* `leaderboard.admin`

| Befehl | Beschreibung |
| :--- | :--- |
| `/leaderboard place <Typ> [Höhe]` | Platziert ein Leaderboard (`playtime`, `kills`, `deaths`, `money`) an der angeschauten Wand |
| `/leaderboard move <Typ>` | Verschiebt ein bestehendes Leaderboard an die angeschaute Wandposition |
| `/leaderboard height <Typ> <3..12>` | Ändert live die Höhe des Boards in Blöcken (skaliert automatisch die Anzahl der angezeigten Plätze) |
| `/leaderboard remove <Typ>` | Entfernt das Leaderboard eines Typs |
| `/leaderboard tp <Typ>` | Teleportiert direkt vor das jeweilige Leaderboard |
| `/leaderboard reload` | Lädt Konfiguration, Positionen und Leaderboard-Cache neu |
| `/leaderboard removeplayer <Spieler>` | Schließt einen Spieler von allen Leaderboards aus |
| `/leaderboard addplayer <Spieler>` | Fügt einen zuvor ausgeschlossenen Spieler wieder hinzu |
| `/leaderboard excluded` | Zeigt alle ausgeschlossenen Spieler |
| `/leaderboard list` | Listet alle aktiven Leaderboards mit Position, Ausrichtung, Höhe und Platzanzahl auf |

---

## 5. DeathChest (Todeskisten)

Schützt das Inventar verstorbener Spieler in einer gesicherten Kiste:
* **Hologramm-Timer:** Zeigt verbleibende Restzeit und Spielernamen über der Kiste an.
* **Sicherheit:** Kisten können nicht von fremden Spielern geöffnet werden, solange der Schutz aktiv ist.
* **Welt-/Dimensions-Steuerung (inkl. Multiverse-Core):** Todeskisten können pro Welt oder Dimension dauerhaft deaktiviert werden (`disabled-worlds` in `deathchest/config.yml`), sodass in diesen Welten das normale Vanilla-Verhalten gilt.
* **Befehle:** `/deathchest bypass [on|off] [spieler]` (`deathchest.bypass` / `deathchest.bypass.other`), `/deathchest world <welt|dimension|here|*|list> [on|off]` (Aliase: `worlds`, `dimension`, `dim`), `/deathchest clear` und `/deathchest reload` (Berechtigung: `deathchest.admin`).

---

## 6. ClearLag (Item-Bereinigung)

Intelligente Boden-Item-Bereinigung zur Erhaltung hoher TPS:
* Konfigurierbare Countdown-Intervalle mit Chat- und Actionbar-Warnungen.
* Schont gezielt markierte Items, Tiere, Rüstungsständer und Fahrzeuge.
* **Befehl:** `/clearlag [clear|reload]` (Berechtigung: `clearlag.admin`).

---

## 7. PlayRewards (Spielzeit & Streak-Belohnungen)

* **Daily Rewards:** Tägliche Belohnungen mit Belohnungsstufen und Schutzpunkten.
* **Playtime Rewards:** Belohnungen für aktive Spielstunden auf dem Server.
* **Streak-Schutz:** Verhindert den Verlust der täglichen Serie bei Serverabwesenheit.
* **Befehl:** `/rewards` oder `/playrewards` (Berechtigung: `playrewards.use`).

---

## 8. StoneVoice (VoiceChat-Admin-Tools)

Ermöglicht Moderatoren und Admins die diskrete Überwachung von Simple Voice Chat Gruppenräumen:
* `/adminjoinvoice <Gruppe>` (Berechtigung: `adminjoinvoice.use`): Tritt einem Sprachkanal bei.
* Modus-Optionen:
  * `[listen]`: Kann nur zuhören, Mikrofon stumm.
  * `[speak]`: Kann sprechen und hören.
  * `[hidden]`: Ist in der Gruppenliste für andere Spieler unsichtbar.
  * `[FullMuted]`: Weder hören noch sprechen (reines Ghosting).
* **Beitritts-Alerts (`adminjoinvoice.alert`):** Teammitglieder mit dieser Permission (Standard: `op`) im selben Sprachkanal erhalten eine formatierte Benachrichtigung, wenn ein Admin per `/adminjoinvoice` beitritt (inkl. Modus-Angabe).

---

## 9. Stonemute (Eigenständiges Plugin)

> [!NOTE]
> Das Modul **Stonemute** wurde mit Version 1.1.5 vollständig aus dem Ztone-Kern ausgelagert und steht nun als eigenständiges Paper-Plugin unter **[`C:\Stonemute`](file:///C:/Stonemute)** zur Verfügung. Es verknüpft LiteBans direkt mit SimpleVoiceChat, unterstützt netzwerkweite Mutes sowie LuckPerms-Bypass und besitzt ein eigenes Konfigurations- und Reload-System.

---

## 10. MapControl (Minimap- & Radar-Steuerung)

Sendet standardisierte Plugin-Nachrichten an VoxelMap, Xaero's Minimap und JourneyMap, um Cheaten zu verhindern:
* Deaktiviert Höhlen-Minimaps (Höhlenansicht).
* Deaktiviert Spieler- und Entity-Radar.
* Berechtigung:
  * `mapcontrol.admin`: Verwaltung via `/mapcontrol <reload|info|send>`
  * `mapcontrol.bypass`: Erlaubt vertrauenswürdigen Spielern volle Minimap-Features.

---

## 11. Stonelog & Hauptverwaltung

### 🔹 Hauptbefehl (`/ztone`)
*Berechtigung:* `ztone.admin`
* `/ztone reload`: Führt einen vollständigen Reload aller Submodule und Konfigurationen durch.
* `/ztone backup`: Erstellt sofort ein manuelles Hot-Backup aller aktiven Datenbanken.

### 🔹 Logging (`/stonelog`)
*Berechtigung:* `stonelog.admin`
* `/stonelog reload`: Lädt die Audit- und Logging-Konfiguration neu.
* **Hochleistungs-Discord-Dispatcher:**
  * **Multi-Embed-Batching:** Bis zu 10 Embeds (Chat, Befehle, Tode, Joins) werden automatisch in einem einzigen HTTP-POST-Request gebündelt versendet.
  * **Parallele Queues:** Jeder Webhook-URL besitzt eine eigene Queue und einen eigenen Worker im 4-Thread-Pool. Ein Rate-Limit (429) auf einer Webhook-URL blockiert niemals andere Kanäle.
  * **Kein Queue-Überlauf:** Die 5000-Nachrichten-Queue läuft selbst bei extremem Chat- oder Befehls-Spam nicht mehr voll.
* **Exempt-Berechtigung (`stonelog.exempt`):** Spieler mit der Permission `stonelog.exempt` (oder `stonelogs.exempt`, Standard: `op`) werden vollständig aus allen Logs (Chat, Befehle, Joins/Leaves, Tode) ausgeschlossen.

---

## 12. StoneSit (Sitzen, Hinlegen & Spielerstapeln)

Hochperformantes Sit-, Pose- (`/lay` & `/legsup`), Spin- (`/spin`) und PlayerSit-Modul (1:1 nach GSit für Paper 26.2 optimiert, mit flüssiger 360° Rotations-Animation ohne unnötigen Datenbank-Overhead).

### 🔹 Befehle
| Befehl | Aliase | Beschreibung | Berechtigung |
| :--- | :--- | :--- | :--- |
| `/sit` | `/gsit`, `/stonesit` | Setzt dich auf den aktuellen Block (oder steht wieder auf) | `stonesit.sit` |
| `/lay` | `/glay`, `/layback`, `/glayback` | Legt dich auf den aktuellen Block (zählt als Schlafen im Bett, setzt aber **keinen** Respawn-Punkt) | `stonesit.lay` |
| `/legsup` | `/glegsup` | Legt dich mit hochgestreckten Beinen auf den aktuellen Block (zählt ebenfalls als Schlafen ohne Respawn-Punkt) | `stonesit.legsup` |
| `/spin` | `/gspin`, `/stonespin` | Lässt dich kontinuierlich 360° um die eigene Achse drehen (Animation) | `stonesit.spin` |
| `/stonesitreload` | `/gsitreload`, `/gsitrl`, `/stonesitrl`, `/sit reload` | Lädt `plugins/Ztone/stonesit/config.yml` im laufenden Betrieb neu | `stonesit.reload` |

### 🔹 Besondere Features
* **Rechtsklick-Sitzen auf Blöcken:** Mit leerer Haupthand per Rechtsklick auf Treppen (`#stairs`), Stufen (`#slabs`), Teppiche (`#carpets`), Moosteppiche und Schnee setzen (automatisch ausgerichtet nach Treppenform).
* **Schlafen im Bett ohne Respawn-Punkt (`/lay` & `/legsup`):**
  * Setzt den Phantom-Timer (`TIME_SINCE_REST`) auf `0`.
  * Zählt für das Überspringen der Nacht und von Gewittern (gemäß Gamerule `playersSleepingPercentage`) nach 5 Sekunden (`100` Ticks) – sowohl alleine als auch kombiniert mit Spielern in echten Betten –, **ohne** jemals den Respawn-Punkt des Spielers zu verändern.
* **360° Rotations-Animation (`/spin`):**
  * Vollwertiger Posen-Zustand (PoseType.SPIN), exakt wie in GSit: Der Charakter steht auf der Position und führt kontinuierlich die Dreizack-Riptide-Wirbelbewegung (Pose.SPIN_ATTACK / AutoSpinAttack) aus.
  * Startet mit authentischem Dreizack-Riptide-Sound (ITEM_TRIDENT_RIPTIDE).
  * Beendigung per Schleichen (Shift/Sneak), Schaden, Teleportation oder erneute Ausführung von `/spin`.
* **Spieler-Stapeln (PlayerSit) & Admin-Kopfsitz-Schutz:**
  * Spieler können sich per Rechtsklick mit leerer Hand auf den Kopf anderer Spieler setzen.
  * **Admin-Schutz (`stonesit.bypass.sneakeject`):** Sitzt ein Admin mit dieser Permission auf dem Kopf eines Spielers (oder weiter oben im Stapel), kann der untere Spieler ihn **nicht** durch Sneaken (Schleichen) vom Kopf werfen! Befindet sich der Admin im Vanish, wird die Warnmeldung an den Träger lautlos unterdrückt. Der Träger kann sich dennoch jederzeit selbst per `/sit` hinsetzen.
  * **Kopf-Sitzschutz (`stonesit.bypass.onsit`):** Verhindert, dass sich andere Spieler auf deinen Kopf setzen können. Über beliebig stapelbare Ausnahme-Permissions (`stonesit.bypass.onsit.<spielername>`, Groß-/Kleinschreibung egal) können einzelne Spieler gezielt zugelassen werden.

### 🔹 Alle StoneSit-Permissions im Überblick
| Permission | Standard | Beschreibung |
| :--- | :---: | :--- |
| `stonesit.*` | `op` | Vollzugriff auf alle StoneSit-Funktionen, Bypasses und Admin-Rechte |
| `stonesit.admin` | `op` | Admin-Paket: beinhaltet `stonesit.bypass.sneakeject` und `stonesit.reload` |
| `stonesit.sit.*` | `true` | Beinhaltet `stonesit.sit` und `stonesit.sitclick` |
| `stonesit.sit` | `true` | Erlaubt den Befehl `/sit` (`/gsit`, `/stonesit`) |
| `stonesit.sitclick` | `true` | Erlaubt das Hinsetzen per Rechtsklick auf Stufen, Treppen, Teppiche etc. |
| `stonesit.pose.*` | `true` | Beinhaltet `stonesit.lay`, `stonesit.legsup` und `stonesit.spin` |
| `stonesit.lay` | `true` | Erlaubt den Befehl `/lay` (`/glay`, `/layback`, `/glayback`) |
| `stonesit.legsup` | `true` | Erlaubt den Befehl `/legsup` (`/glegsup`) |
| `stonesit.spin` | `true` | Erlaubt den Befehl `/spin` (`/gspin`, `/stonespin`) |
| `stonesit.playersit.*` | `true` | Beinhaltet `stonesit.playersit` |
| `stonesit.playersit` | `true` | Erlaubt das Draufsetzen auf andere Spieler per Rechtsklick (PlayerSit) |
| `stonesit.bypass.sneakeject` | `op` | **Admin-Kopfsitz-Schutz:** Verhindert, dass man durch Sneaken (Schleichen) vom Kopf eines anderen Spielers geworfen werden kann |
| `stonesit.bypass.onsit` | `false` | **Kopf-Sitzschutz:** Verhindert, dass sich andere Spieler auf deinen Kopf setzen können (bewusst nicht automatisch per OP/`*` aktiv) |
| `stonesit.bypass.onsit.<spielername>` | `false` | **Stapelbare Ausnahme für Kopf-Sitzschutz:** Erlaubt dem genannten Spieler trotz `stonesit.bypass.onsit` das Sitzen auf deinem Kopf (mehrfach kombinierbar, Groß-/Kleinschreibung egal) |
| `stonesit.bypass.*` | `op` | Beinhaltet alle Bypass-Permissions (`sneakeject`, `command`, `world`, `region`) |
| `stonesit.bypass.command` | `op` | Umgeht die Command-Blacklist während des Sitzens/Liegens |
| `stonesit.bypass.world` | `op` | Umgeht die World-Blacklist und World-Whitelist |
| `stonesit.bypass.region` | `op` | Umgeht Claim-/Regions-Einschränkungen (`trusted-region-only`) |
| `stonesit.kick.*` | `op` | Beinhaltet `stonesit.kick.sit` und `stonesit.kick.pose` |
| `stonesit.kick.sit` | `op` | Erlaubt das Verdrängen eines bereits sitzenden Spielers vom selben Block (wenn `same-block-rest: false`) |
| `stonesit.kick.pose` | `op` | Erlaubt das Verdrängen eines bereits liegenden Spielers vom selben Block (wenn `same-block-rest: false`) |
| `stonesit.reload` | `op` | Erlaubt das Neuladen der StoneSit-Konfiguration (`/stonesitreload`, `/sit reload`) |

*(Hinweis: Zur Abwärtskompatibilität werden auch die originalen `GSit.*`-Permissions wie `GSit.Sit`, `GSit.Lay`, `GSit.LegsUp`, `GSit.PlayerSit` automatisch erkannt.)*

---

## 13. Globale Konfiguration, Auto-Updater & Datenbank

### 🔄 Automatischer Konfigurations-Updater (Auto-Sync)
Ztone verfügt über ein integriertes **Auto-Sync-System** (`ConfigUtil`):
* Beim Starten oder Neuladen des Plugins gleicht Ztone alle physischen `.yml`-Dateien auf der Festplatte mit den neuesten Standarddateien aus der JAR ab.
* **Kein Verlust bestehender Werte:** Bereits vorhandene Benutzereinstellungen, geänderte Texte oder Zahlen werden niemals überschrieben.
* **Automatische Ergänzung:** Neu hinzugekommene Optionen, Untersektionen und Standard-Kommentare werden automatisch in die Datei auf der Festplatte eingefügt.
* **Gilt für alle Configs:** Hauptkonfiguration (`config.yml`), Clan-System (`clansystem/`), PvPManager (`pvpmanager/`), Claims (`claims/`), DeathChest (`deathchest/`), ClearLag (`clearlag/`), StoneAttack (`stoneattack/`), StoneLog (`stonelog/`), MapControl (`mapcontrol/`), PlayRewards (`playrewards/`) und StoneSit (`stonesit/`).

### ⚙️ Modul-Aktivierung (`plugins/Ztone/config.yml`)
In der zentralen Konfigurationsdatei können alle Submodule einzeln de-/aktiviert werden:

```yaml
modules:
  clansystem: true
  pvpmanager: true
  claims: true
  stoneattack: true
  stonelog: true
  mapcontrol: true
  stonevoice: true
  playrewards: true
  deathchest: true
  clearlag: true
  stonesit: true
  dragonegg: true

database:
  type: "sqlite" # oder "mariadb"
  file: "ztone.db"
  table-prefix: "ztone_"
```

---

## 14. PlaceholderAPI Gesamtübersicht

Alle Platzhalter erfordern das installierte Plugin **PlaceholderAPI**.

### 🏰 Clan-Platzhalter (`%clansystem_...%` oder `%ztone_...%`)
| Placeholder | Rückgabewert |
| :--- | :--- |
| `%clansystem_clan_name%` | Clan-Name mit Farbcodes |
| `%clansystem_clan_name_raw%` | Clan-Name ohne Farbcodes |
| `%clansystem_clan_tag%` | Clan-Suffix mit Farbe |
| `%clansystem_clan_tag_raw%` | Clan-Suffix als Rohtext |
| `%clansystem_clan_rank%` | Name des eigenen Clan-Rangs |
| `%clansystem_clan_level%` | Aktuelles Clan-Level |
| `%clansystem_clan_points%` | Gesamtpunkte des Clans |
| `%clansystem_clan_balance%` | Kontostand der Clankasse |
| `%clansystem_clan_members_count%`| Anzahl der Mitglieder |
| `%clansystem_clan_members_online%`| Anzahl der online Mitglieder |
| `%clansystem_has_clan%` | `true` oder `false` |
| `%clansystem_is_leader%` | `true` oder `false` |

### 🪑 StoneSit-Platzhalter (`%stonesit_...%` oder `%gsit_...%`)
| Placeholder | Rückgabewert |
| :--- | :--- |
| `%stonesit_sitting%` / `%gsit_sitting%` | `true` oder `false` (Block-Sit oder PlayerSit) |
| `%stonesit_blocksitting%` / `%gsit_blocksitting%` | `true` oder `false` (Sitzt auf einem Block) |
| `%stonesit_playersitting%` / `%gsit_playersitting%` | `true` oder `false` (Sitzt im Spieler-Stapel) |
| `%stonesit_spinning%` / `%gsit_spinning%` | `true` oder `false` (Dreht sich per `/spin`) |
| `%stonesit_posing%` / `%gsit_posing%` | `true` oder `false` (Liegt per `/lay` oder `/legsup`) |
| `%stonesit_pose%` / `%gsit_pose%` | `lay`, `legs_up`, `spin` oder `none` |

---

## 15. Kompilierung & Entwicklung

```powershell
# Kompilieren mit Gradle Shadow-Jar
./gradlew shadowJar
```
Die fertige Server-JAR befindet sich im Verzeichnis `build/libs/Ztone-1.1.20.jar`.

---

## 16. Changelog v1.1.0

### 🛠️ Admin & System
* **Versionierung:** Plugin und alle Schnittstellen auf Version `1.1.0` angehoben.
* **Neues Modul `DragonEgg` (`dragonegg/config.yml`, aktivierbar über `modules.dragonegg: true`):**
  * Gilt exklusiv für das gesicherte Drachenei (`egg.secured`) mit Name und Lore (`<player>`, `<date>`).
  * Träger leuchten permanent für alle Spieler (Glow-Paket-Integration in ProtocolLib & Clan/PvP-GlowManager).
  * Einstellbares `permanent-pvp` (Standard: `true`): Forciert PvP in allen Dimensionen, solange das Ei getragen wird. Dimensionen mit `--force` und WorldGuard-Regionen haben Vorrang. Beim Ablegen oder Regionswechsel wird der gespeicherte DB-PvP-Status unverändert wiederhergestellt. `/pvp off` wird während des Tragens blockiert.
  * Einstellbares `allow-claim-entry` (Standard: `false`): Spieler mit Ei dürfen keine Claims betreten.
  * Admin-Befehl `/dragonegg <bypass|give|reload> [on|off] [spieler]` mit Permissions: `dragonegg.admin` (`op`), `dragonegg.bypass` (`op`), `dragonegg.bypass.other` (`op`), `dragonegg.bypass.join` (`false`).
* **Neuer DeathChest Killer-Lock Bypass (`/deathchest bypass [on|off] [spieler]`):**
  * Erlaubt das Öffnen, Einsehen und Plündern von Todeskisten trotz aktiver Killer-Sperre.
  * Permissions: `deathchest.bypass` (`op`), `deathchest.bypass.other` (`op`), `deathchest.bypass.join` (standardmäßig `false`, auch nicht für OPs und kein Child von `admin`).
* **Claim-Schutz Bugfix (Fässer / Barrel):**
  * Fässer (`Material.BARREL`) werden nun vor der `Openable`-Prüfung als Container behandelt und erfordern zwingend `ClaimPermission.CONTAINERS` statt `DOORS`.
* **Clankrieg überschreibt Claims NIEMALS:**
  * Im Claim sind alle Spieler geschützt, auch Kriegsgegner dürfen sich auf Claims unter keinen Umständen bekämpfen.
  * Kills in Claims zählen nicht als Kriegs-Kills.
* **Einheitliche Claim-Eviction & Teleport-Umleitung (`SafeSpotFinder`):**
  * Gilt gleichermaßen für Claim-Bann, Combat Tag und DragonEgg.
  * Teleports in blockierte Claims (Befehle, Warps, Enderperlen, Chorus-Früchte) werden sofort auf einen sicheren Platz außerhalb des Claims umgeleitet.
  * Steht ein Spieler bereits im Claim (bei Join, Respawn, Combat Tag, Ei-Aufnahme oder Bann), wird er sofort per `SafeSpotFinder` herausbefördert.
  * `SafeSpotFinder` optimiert: Nether-kompatibel (scannt unter der Bedrock-Decke) und 1x1-Sicherheitsblock-Fallback.
* **Claim-Bann UX, Tab-Completion & Ban-All:**
  * Übersichtlicher Befehl: `/claim ban <spieler|alle> [hier|alle|#nr|<claimname>]` und `/claim unban ...`.
  * Neue persistente `banAll`-Option (Sperrt Claim für alle Fremden; Besitzer, Manager, Trusts & Clan/Ally dürfen rein).
  * Toggle-Button in `BanGui` und Unterstützung in `/staffclaim ban`.

### 🎮 Spieler
* **Clan-Rangliste mit zweitem Leaderboard für Clankasse (`/clan top`):**
  * `/clan top [punkte|kasse]` und `/clan bank top`: Wechsel zwischen Punkte- und Clankasse-Rangliste per GUI-Buttons (Slots 47 & 51) oder Befehl.
  * Rechtsklick-Shortcuts im Clan-Hauptmenü auf die Clankasse und Rangliste.

---

## 17. Changelog v1.1.2

### ⚙️ System & Administration
* **Automatischer `messages.yml`-Reset beim Serverstart:**
  * Veraltete `messages.yml`-Dateien (`clansystem/messages.yml`, `claims/messages.yml`, `stoneattack/messages.yml`) sowie Sprachdateien (`pvpmanager/locale/messages_de.properties`) werden beim Serverstart automatisch durch die neuesten Versionen aus der JAR ersetzt.
  * Bestehende Dateien werden vorab sicher als `.old` gesichert (z. B. `messages.yml.old`).
* **WorldGuard-Regionssperre für Claims:**
  * Chunks, die sich mit geschützten WorldGuard-Regionen überschneiden (ausgenommen `__global__`), können von Spielern nicht geclaimt werden.
  * Vollständig reflexionsbasiert ohne harte Compile-Time-Abhängigkeit.
* **Erweiterter `/clanadmin info`-Befehl:**
  * Zeigt nun die vollständige Mitgliederliste mit Rangbezeichnung, Rang-Priorität und Online-Status (Grün/Grau) an.
* **Admin Claim-Merge (`/staffclaim merge [all|<Spieler>]`):**
  * Ermöglicht das Zusammenführen aneinandergrenzender Claims für einzelne Spieler oder serverweit.
* **Chat-Prefixe & Small-Caps-Vereinheitlichung:**
  * Alle verbliebenen Legacy-Prefixe (`[Clan]`, `[Krieg]`) wurden restlos entfernt.
  * Konsistente Nutzung des Prefixes `&b&lᴄʟᴀɴꜱʏꜱᴛᴇᴍ &8>> &r` und Small-Caps-Formatierung für alle Clan-Meldungen.

### 🎮 Gameplay & Clan-Features
* **Automatisches Claim-Merging (`/claim merge`):**
  * Aneinandergrenzende Claims desselben Besitzers in der gleichen Welt verschmelzen automatisch zu einem gemeinsamen Groß-Claim (beim Claimen, Übertragen und rückwirkend beim Serverstart).
  * Spieler können ihre Claims per `/claim merge` jederzeit manuell konsolidieren.
* **PvP Combat-Flugschutz:**
  * Im Kampf (`Combat Tag`) wird der Flugmodus (`/fly`) sofort forciert deaktiviert.
  * Flugversuche während des Gefechts werden mit einer Fehlermeldung unterbunden.
* **Clankrieg 12h-Cooldown & Kriegslimit:**
  * Nach Kriegsende (Sieg, Niederlage oder Kapitulation) gilt eine 12-stündige Abklingzeit für beide Clans.
  * Jeder Clan kann maximal 1 aktiven Clankrieg gleichzeitig austragen.
* **Optionale Clankriege in Clan-Einstellungen (ab Level 7):**
  * Freischaltung ab Clan-Level 7 in `clansystem/level.yml` (`wars-toggle-unlocked: true`).
  * Im Einstellungsmenü (Slot 29) de- und aktivierbar. Deaktivierte Clans können weder angegriffen werden noch Kriege erklären.
* **Vollständige Clankassen-Schuldensperre:**
  * Bei Minus auf dem Clankonto sind alle Clan-Interaktionen gesperrt (Homes, Warps, Kiste, Allianzen, Einstellungen, Kriege).
  * Clans mit Schulden können weder einen Krieg erklären noch kann ihnen der Krieg erklärt werden.
* **DeathChest Plünder-Feedback & Schutz:**
  * Entnimmt ein Spieler Items aus einer fremden Todeskiste, erhält das Opfer sofort eine Chat-Benachrichtigung mit Täter, Item und Anzahl.
  * Todeskisten despawnen bei Server-Restarts nicht mehr und behalten ihren Plünder-Status bei (kein Dupe/Rollback).
  * Verwaiste Hologramme werden beim Serverstart und Chunk-Load automatisch bereinigt.

### 🐛 Behobene Fehler
* **Clan-Kiste Dupe-Glitch:** Behebt Duplikationsmöglichkeiten beim Serverneustart bei geöffneter Kiste.
* **DeathChest Loot-Rollback:** Bereits entnommene Beute wird nach einem Reload/Restart nicht mehr zurückgesetzt.
* **Kriegserklärungen gegen verschuldete Clans:** Vollständig unterbunden.

---

## 18. Changelog v1.1.3

### ⚙️ System & Administration
* **Versionierung:**
  * Plugin-Version, Build-Skripte und Modulschnittstellen auf Version `1.1.3` angehoben.
* **WorldGuard Custom-Flag `claim` (Ersatz der alten pauschalen Regionensperre):**
  * Die alte Variante (pauschale Sperre jedes Chunks, der eine beliebige WorldGuard-Region berührt) wurde vollständig entfernt.
  * Neues WorldGuard StateFlag `claim` (Default: `ALLOW`) registriert – sichtbar in `/rg flags <region>` unter Third-Party Flags.
  * Granulare Kontrolle pro Region via `/rg flag <region> claim <allow|deny>` sowie über `__global__`.
  * Volle Unterstützung von WorldGuard-Prioritäten und Regionen-Hierarchien.
  * Startup-Lifecycle (`load: STARTUP`) implementiert, damit Flags vor dem Einfrieren der WorldGuard FlagRegistry in `onLoad()` registriert werden; Welten- und Modulstarts laufen synchron und sicher über `ServerLoadEvent`.
* **Neues Clan-Steuersystem (`ClanTaxManager`):**
  * Automatischer, globaler Steuereinzug in konfigurierbaren Intervallen (Standard: alle 7 Tage) direkt aus der Clankasse (`balance`).
  * Persistente Speicherung des letzten Einzugszeitpunkts in der zentralen SQLite-Datenbank (`metadata`-Tabelle) – kein Reset des Zyklus durch Server-Restarts oder Downtimes.
  * Vollständige Konfiguration in `clansystem/config.yml` unter `taxes:` (`enabled`, `interval-days`, `grace-period-days`, `level-base`, `balance-brackets` mit `min`, `max`, `multiplier`, `flat-tax`).
* **Admin-Befehle für Steuern (`/clanadmin taxes`):**
  * `/clanadmin taxes info`: Zeigt den aktuellen Status, Intervall, Schonfrist, letzten und nächsten Einzugszeitpunkt an.
  * `/clanadmin taxes run`: Löst einen sofortigen manuellen Steuereinzug für alle Clans aus.
  * Tab-Vervollständigung und eigene Permission `clansystem.admin.taxes` (bzw. `clansystem.admin`).

### 🎮 Gameplay & Clan-Features
* **Transparente Steuerformel & Kassenstaffeln:**
  * Formel: $\text{Gesamtsteuer} = \text{Level-Basiswert} + (\text{Clankasse} \times \text{Multiplikator}) + \text{Flat-Steuer}$.
  * Progressive Staffelung je nach Kontostand der Clankasse mit anpassbaren Multiplikatoren und Festbeträgen.
* **14 Tage Schonfrist für neue Clans:**
  * Neu gegründete Clans sind in den ersten zwei Wochen (`grace-period-days: 14`) vollständig von Steuerabzügen ausgenommen.
* **Kopplung an die Clankassen-Schuldensperre:**
  * Reicht das Guthaben der Clankasse nicht aus, fällt der Clan ins Minus.
  * Sämtliche Clan-Funktionen bleiben blockiert, bis die Schulden per Einzahlung (`/clan deposit`) beglichen werden.
* **Transaktionsverlauf & Benachrichtigungen:**
  * Steuerabzüge werden im Kassenbuch (`/clan bank`) mit eigenem Icon (`Steuern`) und detaillierter Lore protokolliert.
  * Bei Fälligkeit werden alle online befindlichen Clanmitglieder mit einer Chat-Nachricht (inkl. Schuldenwarnung bei Minus) informiert.
* **Steuerübersicht & GUI-Vorschau:**
  * Befehl `/clan taxes` (und `/clan bank taxes` / `/clan steuern`) zur Anzeige der detaillierten Kostenaufstellung, Kassenstaffel, Multiplikatoren und des nächsten Fälligkeitsdatums.
  * Das Clankassen-Item in der Haupt-GUI (Slot 31) zeigt die anstehende Steuerlast oder die verbleibende Schonfrist direkt in der Lore an.
* **StoneSit `/spin`-Befehl & 360° Rotations-Animation:**
  * Befehl `/spin` (mit Aliasen `/gspin`, `/stonespin`) nach dem Vorbild von GSit hinzugefügt.
  * Lässt den Spieler kontinuierlich und flüssig 360° um die eigene Achse auf einem unsichtbaren Drehsitz rotieren.
  * Beendigung per Sneaken (Shift), Schaden, Teleportieren oder erneutes Ausführen des Befehls.
  * Voll integriert mit Berechtigungen (`stonesit.spin`), WorldGuard-/Claim-Checks und Platzhaltern (`%stonesit_spinning%`, `%stonesit_pose%`).

### 🐛 Behobene Fehler
* **StoneSit Rüstungs-Anzeigefehler bei `/lay` & `/legsup` behoben:**
  * Es wurde behoben, dass bei Verwendung von `/lay` oder `/legsup` die gesamte Rüstung und gehaltene Gegenstände für andere Spieler unsichtbar wurden.
  * Rüstungspakete werden nun bereits im Spawn-Bundle des Fake-Bett-NPCs mitgesendet und beim Aufstehen zuverlässig vor dem Bereinigen der Viewer-Referenzen wiederhergestellt.
  * Ein ungültiger Reflexionsaufruf auf NMS-Inventarmethoden wurde durch direkte Abfrage der NMS-Ausrüstungsslots ersetzt.

---

## 19. Changelog v1.1.5

### 🛠️ Admin & System
* **Versionierung:**
  * Plugin-Version, Build-System und alle Schnittstellen auf Version `1.1.5` angehoben.
* **Modulare Auslagerung des Stonemute-Moduls:**
  * Das Stonemute-Modul (LiteBans zu SimpleVoiceChat Mute-Synchronisation) wurde vollständig aus dem Ztone-Kern entfernt.
  * Stonemute steht ab sofort als eigenständiges, hochperformantes Paper-Plugin unter `C:\Stonemute` bereit.
  * Sämtliche Abhängigkeiten zu LiteBans (`litebans:api`), Soft-Depends und Permissions wurden aus Ztone entfernt.
  * Spürbare Entlastung des Hauptplugins und schlankere Jar-Dateigröße.

### 🐛 Behobene Fehler
* **DeathChest Endlosschleife / StackOverflowError bei Parallel World Ticking:**
  * Behoben: Auf Server-Cores mit aktivem Parallel World Ticking (Leaf, SparklyPaper) führte das Schließen einer Todeskiste durch Scheduler-Verzögerung (`runTask`) und zirkuläre `closeInventory()`-Aufrufe in `saveActiveChests()` zu einem unmittelbaren `StackOverflowError` und Server-Crash.
  * `saveActiveChests()` schließt im laufenden Serverbetrieb keine Spieler-Inventare mehr zwangsweise (`saveActiveChests(false)`).
  * Schließvorgänge in `DeathChestManager` werden nun über ein `closingPlayers`-Set vor zirkulären Aufrufen geschützt.
  * `DeathChestListener` führt das Speichern und Aufräumen von Kisten beim Schließen nun direkt synchron aus, wodurch Race-Conditions mit weltbezogenen Ticking-Threads ausgeschlossen sind.

---

## 20. Changelog v1.1.6

### 🛠️ Admin & System
* **Versionierung:**
  * Plugin-Version, Build-System und alle Schnittstellen auf Version `1.1.6` angehoben.
* **StoneVoice VC-Beitrittsbenachrichtigung (`adminjoinvoice.alert`):**
  * Teammitglieder mit der Berechtigung `adminjoinvoice.alert` (Standard: `op`), die sich im selben VoiceChat-Gruppenraum befinden, erhalten eine formatierte Chat-Benachrichtigung im Small-Caps-Design mit Modus-Badge (`Normal`, `Muted`, `Hidden`, `FullMuted`), sobald ein Admin den Kanal per `/adminjoinvoice` betritt.
* **Stonelog Exempt-Berechtigung (`stonelog.exempt`):**
  * Neue Berechtigung `stonelog.exempt` (sowie Alias `stonelogs.exempt`, Standard: `op`) implementiert.
  * Spieler mit dieser Berechtigung werden vollständig aus sämtlichen Discord-Audit-Logs (Chat, Befehle, Joins/Leaves, Tode) ausgeschlossen.
* **StoneSit Vanish-Erkennung für Admin-Kopfsitz-Schutz:**
  * Vollständig entkoppelte Vanish-Erkennung über `VanishUtil` (unterstützt Bukkit-Metadaten `vanished`/`vanish` und dynamische Reflection für `StoneSMPCore`'s `VanishManager`).
  * Sitzt ein Admin im Vanish auf dem Kopf eines Spielers, ist er weiterhin vor dem Abwurf durch Schleichen geschützt (`stonesit.bypass.sneakeject`), die Warnung an den Träger wird jedoch lautlos unterdrückt, um den Vanish-Status nicht preiszugeben.

### 🐛 Behobene Fehler
* **Claims Elytra-Sturzflug / Combat- & Bann-Bypass behoben:**
  * Behoben: Spieler im Combat (bei Grundstücken mit `pvp: false`) oder mit aktivem Claim-Bann konnten bei hoher Fluggeschwindigkeit mit der Elytra im Sturzflug von der Seite in geschützte Grundstücke eindringen.
  * Forciertes Beenden des Gleitflugs (`setGliding(false)`) und Zurücksetzen der Bewegungsvektoren (`setVelocity(0,0,0)` bzw. gezielter Rückstoß weg von der Grundstücksgrenze) beim versuchten Betreten gesperrter Claims.
  * Sofortige synchrone Eviction und Flugabbruch selbst dann, wenn der Client-Positionsvektor bereits innerhalb des Grundstücks registriert wurde (`origin == target`).
  * Neues `EntityToggleGlideEvent` verhindert das erneute Zünden/Aktivieren der Elytra innerhalb von gesperrten oder gebannten Claims.
  * Doppelte Absicherung der Bewegungsvektoren und des Gleitstatus in `BanEnforcer.evict()`.
* **PvP/Combat Hunger- & Sättigungs-Bug bei deaktiviertem PvP behoben:**
  * Behoben: Wenn PvP ausgeschaltet war (auf Claims, durch `/pvp off` oder Admin-Force), regenerierte der schlagende Angreifer durch Schläge Hunger/Sättigung und das geschlagene Opfer verlor rasant Hungerkeulen.
  * `CombatListener` fängt Angriffe bei deaktiviertem PvP nun auf `EventPriority.LOWEST` ab, setzt Schaden auf 0 und bricht das Event vor nachgelagerten Plugins und Enchants ab.
  * Ein neuer `FoodLevelChangeEvent`-Listener auf Priorität `HIGHEST` fängt und blockiert unberechtigte Hunger- und Sättigungsänderungen von Angreifer und Opfer im Zeitfenster von abgewehrten Schlägen.

---

## 21. Changelog v1.1.8

### 🏆 StoneAttack Leaderboard-Redesign (Modular & Pixel-Perfect)
* **Modulares Dual-Mode-Hintergrundsystem (Resourcepack + Fallback):**
  * Automatische Erkennung des Client-Resourcepack-Status über `ResourcePackStatusTracker`.
  * **Modus A (Resourcepack):** Statt einer statisch gestreckten Einzeltextur wird der Hintergrund modular im exakten 256-Pixel-pro-Block-Raster aus Kopf (`leaderboard_bg_top`, CMD 1004), variablen Reihen-Segmenten (`leaderboard_bg_row`, CMD 1005), Füller (`leaderboard_bg_filler`, CMD 1006) und Fuß (`leaderboard_bg_footer`, CMD 1007) zusammengesetzt.
  * **Verzerrungsfreie Höhenskalierung (`/leaderboard height <Typ> <3..12>`):** Höhere Boards fügen nahtlos weitere 42px-Slots hinzu (Höhe 3 = 10 Plätze, Höhe 4 = 16 Plätze, Höhe 5 = 22 Plätze), sodass jede Zeile, die `DU`-Leiste, die Seitenanzeige und die Tabs immer exakt in ihren Rahmen sitzen.
  * **1.21.4+ `item_model` & `CustomModelData` Kompatibilität:** Automatische Pfad-Normalisierung (`stoneattack:leaderboard_bg_...`) in Kombination mit klassischer `CustomModelData` verhindert Missing-Texture-Anzeigen auf allen Client-Versionen.
  * **Modus B (Fallback ohne Pack):** Automatisches Umschalten auf ein dezentes Dark-Grey/Aqua-Panel ohne störende Roh-Items.
* **Pixelgenaues 4-Spalten-Layout & Dynamische Namens-Skalierung:**
  * Jede Zeile (sowie die `DU`-Leiste) ist in 4 präzise ausgerichtete Spalten unterteilt: linksbündige Ränge (`➊`, `➋`, `➌`, `#4`…), linksbündige Spielernamen mit festem Abstand zum Rang, zentrierte Trennpfeile (`»`) und rechtsbündige Werte/Icons.
  * Exakte Minecraft-Pixelbreitenberechnung (`FormatUtil`) für Standard-Zeichen, Ziffern (`1` = 6px), Fettschrift (`+1px`) und SmallCaps-Glyphen (`ᴀ–ᴢ` = 6px, `ɪ` = 4px, `ʟ/ᴊ` = 5px).
  * **Automatisches Herunterskalieren langer Namen:** Überschreitet ein Spielername die maximale Spaltenbreite (`NAME_MAX_WIDTH = 0.65` Blöcke), wird seine Schriftgröße automatisch proportional verkleinert und vertikal zentriert, sodass er niemals den `»`-Pfeil berührt oder über den Rand ragt.
* **Instant-Buttons (0 ms Reaktion) & Raycast-Interaktion:**
  * Sofortiges Animations-Update im selben Tick des Klicks, 1-Tick-Interpolation (50 ms) und 20-Hz-Hover-Erkennung (`hover-interval-ticks: 1`).
  * Direkte Raycast-Klick-Erkennung (`tryRaycastClick`) für Links- und Rechtsklicks bis 8 Blöcke Entfernung zusätzlich zu den Interaction-Hitboxen.
  * Keine überlappenden Button-Hintergrundboxen mehr über den eingezeichneten Kapsel- und Tab-Rahmen der Board-Textur.
* **Eigenständiges Leaderboard-Resourcepack (`Stoneattack-Leaderboard-Pack.zip`):**
  * Enthält ausschließlich die Leaderboard-Modelle und -Texturen ohne Beeinflussung von Server-Fonts oder Leerzeichen-Breiten.

### ⚔️ Clansystem & Administration
* **Clankrieg-Vorbereitungszeit (`war.preparation-time-seconds`):**
  * Konfigurierbare Vorbereitungsphase (Standard: 60s) vor Kriegsbeginn mit PvP-Schutz und automatischem Start-Countdown.
* **Neutrales Löschen von Clankriegen (`/clanadmin war <ClanA> <ClanB> delete`):**
  * Beendet aktive oder in Vorbereitung befindliche Kriege neutral ohne Gewinner/Verlierer, Punkte-, Kassen- oder Cooldown-Änderungen (inkl. dynamischer Tab-Completion).
* **Clan-Chest Spieler-Tracking Fix:**
  * Korrekte Zuordnung des handelnden Spielers bei gleichzeitigen Zugriffen mehrerer Clan-Mitglieder auf die Clan-Kiste.
* **Automatisches SQLite-Hot-Backup & Datenbank-Stabilität:**
  * Asynchrones Hot-Backup aller Datenbanken alle 5 Minuten (`VACUUM INTO`, max. 50 rollierende Backups) sowie manueller Befehl `/ztone backup`.
  * Bereinigung alter SQLite-Kompatibilitäts-Views (`DROP VIEW IF EXISTS`) und dauerhafte Persistenz der `pvpmanager_players`-Tabelle.

---

## 22. Changelog v1.1.9

### 🛡️ Claim-Modul (Piston-Schutz)
* **Aushebelung des Claim-Schutzes durch Sticky Pistons behoben:**
  * Behoben: Spieler konnten mit Sticky Pistons unberechtigt Blöcke aus fremden/geschützten Claims herausziehen.
  * Vollständige Verifikation in `ProtectionListener` (`BlockPistonExtendEvent` & `BlockPistonRetractEvent`):
    * Prüfung von Kolbenbasis und ausgefahrenem Kolbenkopf-Bereich verhindert jegliches Eindringen über Claim-Grenzen.
    * Prüfung des direkt vor dem ausgefahrenen Sticky-Kopf anliegenden Blocks.
    * Lückenlose Überprüfung aller bewegten Blöcke (`getBlocks()`, inkl. Schleim- und Honigblock-Verbindungen): Blöcke dürfen weder aus einem Claim herausgezogen noch in einen Claim hineingedrückt werden.
    * Kolben in der Wildnis oder in fremden Claims können keinerlei Blöcke innerhalb geschützter Grundstücke bewegen.

### ⚔️ Clansystem (Faire Clankriege & Offline-Rejoin-Benachrichtigung)
* **Faire Teilnehmeranzahl & Zufallsauswahl (`WAR_ALWAYS_PVP`):**
  * Haben zwei kriegsführende Clans eine unterschiedliche Anzahl an berechtigten Kämpfern (z. B. Clan 1 mit 20 Kämpfern und Clan 2 mit 8 Kämpfern), gleicht das System die Anzahl automatisch auf das Minimum an (`Math.min`, im Beispiel exakt 8 gegen 8).
  * Die teilnehmenden Kämpfer des größeren Clans werden bei Kriegserklärung vollautomatisch zufällig ausgewählt.
  * Nicht ausgewählte Mitglieder nehmen als geschützte Zuschauer am Krieg teil; nur die ausgewählten Kämpfer haben permanentes Kriegs-PvP.
  * Das Ausscheiden eines Clans (3 Tode pro Kämpfer bis zum K.O.) richtet sich ausschließlich nach den ausgewählten Kriegsteilnehmern.
  * Die Teilnehmerliste wird persistent in der neuen Datenbank-Tabelle `ztone_war_participants` gesichert.
* **Rejoin-Benachrichtigung für offline Mitglieder:**
  * Spieler, die bei Kriegsausbruch offline waren oder während eines laufenden Kriegs den Server betreten, werden beim Rejoin automatisch mit Chat-Banner, Bildschirm-Title (`CLANKRIEG AKTIV!`) und Sound gewarnt.
  * Die Benachrichtigung zeigt dem Spieler transparent an, ob er als Kämpfer (inkl. verbleibender Leben) oder als Zuschauer eingeteilt ist.
* **GUI-Anzeige aktualisiert:**
  * Sowohl `ClanWarsGUI` als auch `ClanWarDetailGUI` visualisieren nun exakt die ausgewählten Kriegsteilnehmer beider Clans und deren verbleibende Leben.
---

## 23. Changelog v1.1.10

### 🎁 PlayRewards (Plan-Entfernung & Placeholder-System)
* **Vollständige Entfernung aller Plan-Abhängigkeiten:** Softdepend, `PlanHook` und zugehörige Config-Einträge entfernt.
* **Konfigurierbares Placeholder-System für die Gesamt-Spielzeit:**
  * Frei konfigurierbarer Placeholder (Standard: `%stonesmpcore_playtime_seconds%`) und Zeitformat (`SECONDS`, `MINUTES`, `HOURS`, `DAYS`, `TICKS`, `FORMATTED`, `AUTO`).
* **Tracking für die tägliche Spielzeit („Gespielte Zeit heute“):**
  * Konfigurierbarer Placeholder (Standard: `%stonesmpcore_playtime_today_seconds%`) mit automatischem Fallback auf lokales Tracking.
  * Direkt im Hauptmenü (Slot 4 beim Spielerkopf & Slot 11 bei den täglichen Belohnungen) sowie über neue PlaceholderAPI-Platzhalter (`%playrewards_playtime_today%`, `%playrewards_playtime_today_seconds%`, etc.) abrufbar.

### 🪑 StoneSit (Admin-Kickschutz, Teleport-Mitnahme & Entity-Sit)
* **Absoluter Kick-Schutz für Administratoren (`stonesit.bypass.kick`, `stonesit.bypass.sneakeject`, `stonesit.admin` oder OP):**
  * Admins können unter keinen Umständen gekickt werden (nicht durch Sneaken des Trägers, nicht durch Klick Dritter, nicht durch Schaden).
* **Teleport-Mitnahme bei PlayerSit & EntitySit:**
  * Wenn sich ein Spieler oder ein Entity teleportiert, auf dem ein Admin sitzt, teleportiert sich der Admin automatisch mit und bleibt auf dem Kopf bzw. Reittier sitzen.
* **Teppich- und Sitzblock-Schutz:**
  * Teppiche und Sitzblöcke mit sitzenden Admins können nicht abgebaut oder durch Wasser/Lava weggespült werden.
* **Entity-Sit für alle lebenden Mobs:**
  * Spieler und Admins können sich per Rechtsklick auf beliebige Mobs/Entities setzen (`stonesit.entitysit`).

---

## 24. Changelog v1.1.11

### 🛡️ Claims (Claim-Logging & Staff-Command)
* **Vollständiges Audit-Logging für Claim-Aktionen:**
  * Automatisches Logging in neue Datenbanktabellen (`claims_logs` & `claims_log_chunks`) bei `/claim`, `/claim auto`, `/unclaim`, `/unclaim auto`, `/unclaimall` sowie Staff-Aktionen.
  * Automatischer One-Time-Import existierender Claims bei Erststart, damit bereits vorhandene Claims lückenlos historisiert sind.
* **Neuer Befehl `/staffclaim loginfo`:**
  * `/staffclaim loginfo [seite]`: Zeigt die Claim-Historie des aktuellen Standorts mit Zeitstempel, Spieler, Claim-ID, Typ (`CLAIM`/`UNCLAIM`/etc.) und betroffenen Chunks an.
  * `/staffclaim loginfo <spieler> <claimnr> [seite]`: Zeigt die Historie eines bestimmten Claims eines Spielers an.
  * Interaktives Paging und Hover-Tooltips.

### 🪑 StoneSit (Bugfix für Admin-Switch & verwaiste Sit-Entities)
* **Fehler behoben beim direkten Wechseln von Spieler-Köpfen im Sitzen:**
  * Wenn ein kick-geschützter Admin von einem Spieler direkt auf einen anderen Spieler gewechselt ist, verhinderte der Kick-Schutz im Dismount-Event das Auflösen der alten Sitzverbindung.
  * Der erste Spieler verblieb in einem Deadlock (verwaiste `AreaEffectCloud` auf dem Kopf, blockiertes Sneak-Eject mit „Admin-geschützt“, andere Spieler konnten sich nicht mehr draufsetzen).
* **Umfassender Fix:**
  * `cleanStalePassengerEntities`: Erkennt und entfernt verwaiste Sitz-Entities und inkonsistente Stack-Einträge automatisch bei jeder Interaktion (Rechtsklick, Sneaken, Sitzen).
  * `internalDismounting`-Flag: Verhindert, dass programmgesteuerte Dismounts (z. B. beim Wechseln auf ein anderes Ziel oder Absteigen) fälschlicherweise vom Admin-Kickschutz blockiert werden.
  * Bereinigung vor Neusitz: Vor dem Aufsitzen auf ein neues Ziel (`/sit`, `/lay`, `PlayerSit`) werden alle vorherigen Sitz- und Pose-Zustände des Spielers sauber abgebaut.
  * `/sit` Unterstützung: Spieler in einem Player-Sit-Stack können nun auch via `/sit` aufstehen.
  * **MountGuard & Rekursions-Schutz (Verhinderung von StackOverflow-Crashes):**
    * `canMount`-Prüfung in `PassengerUtil` und `SitManager` blockiert zirkuläre Reitschleifen (`A sitzt auf B sitzt auf A`) vor dem Aufsitzen rigoros.
    * Sämtliche Traversierungs-Methoden (`getEntityPassengerCount`, `getEntityVehicleCount`, `isEntityInPassengerList`, `getTopEntityPassenger`, `getBottomEntityVehicle`) wurden mit Visited-Sets und einem Tiefenlimit (`MAX_STACK_DEPTH = 16`) abgesichert, um `StackOverflowError`s und Server-Crashes in Leafs `MultithreadedTracker` unmöglich zu machen.

---

## 25. Changelog v1.1.12

### 🪑 StoneSit
* **Entity-Sit entfernt:**
  * Rechtsklick auf beliebige Mobs/Entities deaktiviert. Spieler können sich ab sofort ausschließlich auf andere Spieler setzen (`PlayerSit`).
* **Sit-Permission für Claims integriert:**
  * Prüfung vor jeder Sit-/Pose-Aktion (`/sit`, `/lay`, `/legsup`, Block-Klick, Player-Sit) auf das neue Claim-Recht `ClaimPermission.SIT`.
  * Automatischer Abwurf von Spielern aus Player-Sit-Stacks, wenn sie in einen Claim getragen werden, für den sie keine Sit-Rechte besitzen.

### 🛡️ Claims
* **Neue Claim-Permission `SIT`:**
  * Im Rechte-Menü (`/claim` -> Rechte) für Besucher sowie getrustete Spieler individuell konfigurierbar (Icon: Eichentreppe).
  * Schützt Claims vor unberechtigtem Sitzen und Liegen fremder Besucher.

---

## 26. Changelog v1.1.13

### 🛡️ Claims & 🪑 StoneSit
* **Neuer Claim-Bypass: `claims.admin.bypass.sit`:**
  * Erlaubt das Sitzen und Liegen auf fremden Claims (`/sit`, `/lay`, `/legsup`, `/spin`, Block-Klick, Player-Sit).
  * Unabhängig vom globalen `/staffclaim bypass` aktiv.
  * Wenn ein Spieler auf dem Claim gebannt ist, greift der Bypass bewusst nicht (kein Sitzen für gebannte Spieler).

---

## 27. Changelog v1.1.14

### 🛡️ Claims (Spieler-Nametags auf Claims deaktivieren & Container-Drop-Bugfix)
* **Spieler-Nametags auf Claims deaktivieren (`ClaimNametagManager`):**
  * Neuer Admin-Befehl `/claimnametags [off|on|toggle|list|<spieler> <claimnr> [off|on]]` (Aliase: `/claimnametag`, `/claimsnametags`, `/claimsnametag`) sowie `/staffclaim nametags`.
  * Neue Permission `claims.admin.nametags` (`default: op`, in `claims.admin` enthalten).
  * Neue Bypass-Permission `claims.admin.nametags.bypass` (`default: false`): Eigener Nametag bleibt trotz Deaktivierung auf dem Claim sichtbar (gilt ebenso bei aktivem `/staffclaim bypass`).
  * Blendet Nametags über den Köpfen von Spielern auf markierten Claims automatisch aus (über TAB-API `NameTagManager#hideNameTag`/`showNameTag` oder automatisch per Bukkit Scoreboard-Team mit `NAME_TAG_VISIBILITY = NEVER` inkl. Wiederherstellung des vorherigen Rang-Teams).
  * Persistente Speicherung in `plugins/Ztone/claims/nametag_disabled_claims.json`.
* **Bugfix: Item-Verlust beim Droppen aus Containern ohne `ITEMS`-Recht (bei vollem Inventar):**
  * **Behoben:** Hatte ein Spieler auf einem Claim `CONTAINERS`-Rechte, aber keine `ITEMS`-Rechte (Items droppen/aufheben) und versuchte bei vollem Spielerinventar ein Item aus einem Container zu droppen (oder schloss den Container mit einem Item auf dem Cursor), verschwand das Item durch Bukkits `PlayerDropItemEvent`-Cancellation ersatzlos.
  * `InventoryClickEvent` blockiert Drop-Aktionen (`Q`, `Strg+Q`, Cursor-Drop außerhalb des Fensters) ohne `ITEMS`-Rechte nun direkt im Vorfeld, sodass das Item gar nicht erst aus dem Slot/Cursor entfernt wird.
  * Zusätzlich legt ein Fallback im `PlayerDropItemEvent` / `InventoryCloseEvent` nicht mehr ins Spielerinventar passende Items sicher zurück in den geöffneten Container, anstatt sie zu löschen.

### 🎁 PlayRewards (Claim All Rewards im Hauptmenü)
* **„Alle Belohnungen abholen“-Button im Haupt-GUI (`MainRewardMenu`, Slot 13):**
  * Direkt in der Mitte des Hauptmenüs (Slot 13) befindet sich nun ein neuer Button mit eigenem Geschenkpaket-PlayerHead.
  * Zeigt übersichtlich alle aktuell abholbereiten Belohnungen aus den drei Kategorien (Tägliche Belohnungen, Tägliche Streak, Spielzeit-Belohnungen) und leuchtet (Enchantment-Glint), sobald mindestens eine Belohnung abholbereit ist.
  * Mit einem einzigen Klick werden sämtliche verfügbaren Belohnungen aller Kategorien auf einmal eingelöst (inkl. Inventar-Voll-Prüfung).

---

## 28. Changelog v1.1.15

### ⚔️ Clansystem (Admin-Info, Admin-Bank & Direkt-Home im Hauptmenü)
* **Erweitertes `/clanadmin info`:**
  * Zeigt nun zusätzlich den aktuellen **Clankassen-Stand** an (inkl. roter Hervorhebung und `(Schulden)`-Hinweis bei negativem Guthaben).
  * Listet bestehende **Allianzen** direkt mit den farbigen Namen der verbündeten Clans auf.
  * Listet aktive **Kriege** direkt mit den gegnerischen Clans, aktuellem Kill-Stand (`eigen:gegner`) sowie ggf. `[Vorbereitung]`-Status auf.
* **Neuer Befehl `/clanadmin bank <set|take|give> <Clan> <Betrag>`:**
  * Ermöglicht Administratoren die direkte Kontrolle über die Clankasse (inkl. Betrags-Suffixen wie `k`, `m`, `b`, `t` und Tab-Completion).
  * Eigene Berechtigung `clansystem.admin.bank` (`default: op`, als Child unter `clansystem.admin`).
  * Protokolliert jede Admin-Änderung im Clankassen-Transaktionsbuch (`/clan bank`) mit eigenem Typ (`Admin-Gutschrift`, `Admin-Abzug`, `Admin-Set`) und informiert den Clan automatisch bei Schulden-Aufhebung bzw. neu entstandenen Schulden.
* **Clan-Home direkt im Hauptmenü (`ClanMainGUI`, Slot 24):**
  * Die separaten Untermenüs `ClanHomesGUI` und `ClanHomeActionsGUI` wurden entfernt; `/clan homes` öffnet direkt das Hauptmenü.
  * Ist noch kein Clan-Home gesetzt, können berechtigte Mitglieder (`SET_HOME`) es direkt per Klick im Hauptmenü setzen.
  * Ist ein Clan-Home vorhanden, werden Welt & Koordinaten direkt im Hauptmenü angezeigt:
    * **Linksklick:** Zum Clan-Home teleportieren
    * **Rechtsklick** (`SET_HOME`): Position aktualisieren
    * **Shift + Rechtsklick** (`DEL_HOME`): Clan-Home löschen (mit Bestätigungs-GUI)

---

## 29. Changelog v1.1.16

### 🪑 StoneSit (`/sit` mit Kopf-Passagier & Kopf-Sitzschutz)
* **`/sit` auch mit Spieler auf dem Kopf nutzbar:**
  * **Behoben:** Saß ein anderer Spieler (z. B. ein Admin mit `stonesit.bypass.sneakeject`) auf dem Kopf eines Spielers, wurde `/sit` bisher abgebrochen, während `/lay` funktionierte.
  * `SitCommand` und `SitManager` unterscheiden nun sauber zwischen eigenem Sitzen auf einem Spieler (`topToBottomStacks`) und dem Tragen eines Spielers (`bottomToTopStacks`).
  * Beim Aufstehen bleiben Passagiere auf dem Kopf erhalten (`RETAIN_PASSENGERS` inkl. Fallback für geschützte Admins) und es wird kein versehentlicher Sneak-Abwurf ausgelöst.
* **Neuer Kopf-Sitzschutz (`stonesit.bypass.onsit`) mit stapelbarem Exclude-Bypass:**
  * Mit `stonesit.bypass.onsit` (`default: false`, bewusst nicht automatisch über OP oder `*` aktiv) kann sich kein anderer Spieler mehr auf deinen Kopf (oder deinen Stapel) setzen.
  * Mit `stonesit.bypass.onsit.<spielername>` (Groß-/Kleinschreibung egal, beliebig oft mit mehreren Spielernamen stapelbar) dürfen die genannten Spieler trotzdem auf deinem Kopf sitzen, während alle anderen weiterhin blockiert werden.
  * Neue konfigurierbare Nachricht `action-playersit-onsit-blocked` in `stonesit/config.yml` (inkl. Vanish-Schutz und Anti-Spam-Cooldown).

### ⚰️ DeathChest (Welt-/Dimensionsbasierte Deaktivierung inkl. Multiverse-Core)
* **Todeskisten pro Welt/Dimension ein- und ausschaltbar (Vanilla-Modus):**
  * Neuer Admin-Befehl `/deathchest world <welt|dimension|here|*|list> [on|off]` (Aliase: `worlds`, `dimension`, `dim`, Berechtigung: `deathchest.admin`).
  * Persistente Speicherung in `deathchest/config.yml` unter `disabled-worlds` – bleibt über Server-Restarts und Reloads hinweg erhalten.
  * Unterstützt sowohl Standard-Dimensionen (`minecraft:overworld`, `minecraft:the_nether`, `minecraft:the_end`) als auch sämtliche **Multiverse-Core**-Welten (v4 & v5, inkl. entladener Welten & Tab-Completion; `Multiverse-Core` als `softdepend` in `plugin.yml`).
  * In deaktivierten Welten gilt vollständiges Vanilla-Verhalten; auch `PvPManager` (`EntityDeathListener` & `CombatLogPunishmentManager`) fällt dort automatisch auf normale Drops zurück.

---

## 30. Changelog v1.1.17

### ⚡ Performance-Optimierungen (Spark-Analyse)
* **Keine Block-Snapshots mehr bei Inventar-Interaktionen (`getHolder(false)`):**
  * Sämtliche `inventory.getHolder()`-Aufrufe (sowie `DoubleChest#getLeftSide(false)` / `getRightSide(false)` und `Block#getState(false)`) in `GUIListener` (Clansystem), `DeathChestManager` / `DeathChestListener`, `GuiListener` & `ProtectionListener` (Claims), `InventoryClickListener` (PlayRewards) und `ActionBlockListener` (PvPManager) wurden auf die snapshot-freie Paper-API umgestellt.
  * Verhindert teure `CraftBlockEntityState.createSnapshot`-NBT-Kopien von Kisten, Fässern, Shulkerboxen und Brauständen auf dem Main-Thread.
* **Config-Caching im `BorderHoppingManager`:**
  * `BorderHoppingManager.isEnabled()` (sowie die zugehörigen `Vulnerable`- und `Push Back`-Werte) liest nicht mehr bei jedem `PlayerMoveEvent` live aus der `MemorySection`, sondern gibt direkt ein gecachtes Feld (`private boolean enabled;`) zurück.
  * Automatische Aktualisierung des Caches beim Start sowie bei `/pvpmanager reload` und `/ztone reload`.
* **Native WorldGuard-API statt Java-Reflection (`WorldGuardHook`):**
  * `worldguard-bukkit` (`7.0.21`) als `compileOnly`-Dependency eingebunden.
  * `WorldGuardHook.queryPvpState` (PvPManager, u. a. aufgerufen in `CombatListener.onDamageLowest`) sowie `claims.hook.WorldGuardHook` nutzen nun direkte, native WorldGuard-API-Aufrufe ohne `Method.invoke`- und Varargs-Array-Overhead (über eine gekapselte `Bridge`-Klasse weiterhin 100 % `softdepend`-sicher auf Servern ohne WorldGuard).
* **Frühzeitiger Abbruch in allen `PlayerMoveEvent`-Listenern (`hasChangedBlock()`):**
  * Alle `PlayerMoveEvent`-Handler (`BorderHoppingListener`, `TeleportManager`, `ActivityListener`, `AfkDetectionListener` und `SitListener`) prüfen direkt zu Beginn `if (!event.hasChangedBlock()) return;`, sodass reine Maus-/Kopfbewegungen sofort ohne unnötige Zonen-, Claim- oder Map-Abfragen verworfen werden.

### 🏞️ Claims (2-Ecken-Rechteckauswahl per Sneak + Klick)
* **Rechteck-Auswahl im Claim-Modus (`SelectionManager`, `SelectionListener`, `SelectionSession`):**
  * **Sneak + Klick (1. Mal):** Markiert **Ecke 1** des Bereichs (visuell in Türkis durch Partikel im `ParticleManager` sowie auf der Offhand-`ClaimMapRenderer`-Karte hervorgehoben).
  * **Sneak + Klick (2. Mal):** Markiert **Ecke 2** und wählt alle freien, gültigen Chunks innerhalb des Rechtecks zum Claimen aus.
  * **Kein Einfluss auf Einzel-Markierungen:** Normale Klicks ohne Sneaken (vor, zwischen oder nach dem Setzen der Ecken) wählen Chunks weiterhin einzeln aus, ohne eine gesetzte Ecke 1 zurückzusetzen oder zu beeinflussen.
  * **Direkte Meldung bei bereits geclaimten Chunks:** Bereits geclaimte Chunks innerhalb des Rechtecks werden beim Markieren automatisch ausgelassen (weder geclaimt noch zum Unclaimen vorgemerkt) und dem Spieler sofort beim Setzen von Ecke 2 im Chat gemeldet (ebenso geschützte Bereiche oder fehlende Claim-Slots).

### 🧹 Codebase, Build & `plugin.yml` Cleanup
* **Kommentarfreie Codebasis (`src/main/java`, `build.gradle.kts`, `plugin.yml`):**
  * Sämtliche Kommentare aus allen Java-Quellcodedateien, den Gradle-Buildskripten und der `plugin.yml` wurden vollständig entfernt, während alle erklärenden Kommentare in den Konfigurations- und Nachrichtendateien (`config.yml`, `messages.yml` usw.) erhalten bleiben.
* **SnakeYAML-Duplikate & Windows-Gradle-Clean behoben:**
  * Doppelte Command- und Permission-Schlüssel (`claimnametags`, `claims.admin.nametags`, `claims.admin.nametags.bypass`, `claims.admin.bypass.sit`) in der `plugin.yml` bereinigt.
  * Automatisches Entfernen von `dos:readonly`-Attributen auf Build-Verzeichnissen in `build.gradle.kts` verhindert `Unable to delete directory` bei `gradle clean` unter Windows.

---

## 31. Changelog v1.1.18

### ⚔️ PvPManager & Claims (Anti-Border-Hopping ~10-Block-Pushback & Elytra-Schutz)
* **Versionierung:** Plugin, Build-System (`gradle.properties`, `plugin.yml`) und Dokumentation auf Version `1.1.18` angehoben.
* **Zuverlässiges ~10-Blöcke Wegschleudern ohne Hängenbleiben (`BorderHoppingManager`, `BorderHoppingListener`, `ActivityListener`):**
  * Combat-getaggte Spieler, die in geschützte Claims oder WorldGuard-Safezones laufen/fliegen, werden nicht mehr an der Grenze festgehalten, sondern gezielt **~10 Blöcke vom Claim weggeschleudert** (konfigurierbar über `Anti Border Hopping.Push Back.Target Blocks`, Standard: `10.0`).
  * **Next-Tick-Velocity:** Der Abstoß-Impuls wird 1 Tick nach `event.setTo(...)`/Teleport angewendet, damit Paper/Minecraft die Velocity nicht durch das Positions-Reset-Paket schluckt.
  * **Geometrische Auswärts-Richtung:** Ermittelt die horizontale Normale direkt aus den überquerten Chunk-Grenzen und bewertet 16 Kandidatenwinkel, um Spieler weder schräg entlang der Claim-Wand noch in benachbarte Claims oder Ecken zu schleudern.
  * **Situative Physik:** Abgestimmte Impulse für Boden/Sprint-Jump, Wasser und Luft/Elytra inklusive Fallschaden-Reset (`setFallDistance(0)`).
* **Elytra- & Feuerwerks-Handling:**
  * Aktives Gleiten wird beim Grenz-Kontakt sofort beendet und angeheftete Boost-Feuerwerksraketen werden entfernt.
  * Eine kurze, konfigurierbare Glide-Sperre (`Anti Border Hopping.Push Back.Glide Lock Millis`, Standard: `750` ms) verhindert direktes Weiter-Gleiten (`EntityToggleGlideEvent`) sowie Feuerwerks-Boosts (`PlayerElytraBoostEvent`, ohne die Rakete zu verbrauchen).
  * Optionales automatisches Ablegen der Elytra über `Anti Border Hopping.Push Back.Remove Elytra` (`false` als Standard) wird nun aktiv umgesetzt.
* **Anti-Stuck, Fahrzeuge, Reittiere & Teleports:**
  * **Combat-Teleport-Bypass-Fix:** Interne Claim-Evictions (`BorderHoppingManager.safeTeleport`, `BanEnforcer`, `Ztone.evictFromClaimIfRestricted`) umgehen nun sauber die Combat-Teleport-Sperre des `ActionBlockListener`, sodass Spieler beim Taggen im Claim oder im 1-Sekunden-`CombatManager`-Tick nie im Claim hängen bleiben können.
  * **Nearest-Border-Eviction:** Bereits im Claim befindliche getaggte Spieler werden an die nächste freie Stelle außerhalb des Claims (bis 4 Chunks Radius, sonst `SafeSpotFinder`-Fallback) gesetzt und von dort ~10 Blöcke weggeschleudert.
  * **Reittiere & Fahrzeuge:** Reittiere (Pferd, Kamel, Happy Ghast etc. via `EntityMoveEvent`) sowie Boote/Minecarts (`ProtectionListener.onVehicleMove`) werfen getaggte Spieler vor der Claim-Grenze ab und schleudern sie ebenfalls weg.
  * **Priorität & Mobilität:** `enforceCombat` läuft in `ActivityListener` nun vor `enforceBan` (kein Festkleben an `banAll`-Claims im Kampf); Enderperlen und Chorusfrüchte von außen in Claims werden im Kampf direkt abgebrochen.

---

## 32. Changelog v1.1.19

### 🗄️ Datenbank- & Persistenz-Fixes (Claims & Clansystem)
* **Versionierung:** Plugin, Build-System (`gradle.properties`, `plugin.yml`) und Dokumentation auf Version `1.1.19` angehoben.
* **Claims Connection-Leak & Stale-Connection behoben (`claims/database/Database.java`, `ClaimRepository.java`, `PlayerRepository.java`):**
  * Dauerhaft offen gehaltene Einzel-Connection (`connection()`) vollständig entfernt – jede Abfrage und `inTransaction(...)` nutzt nun `try (Connection c = getConnection())` aus dem HikariCP-Pool.
  * `PRAGMA foreign_keys = ON; PRAGMA busy_timeout = 10000;` über `connectionInitSql` für **alle** Pool-Connections gesetzt (verhindert `SQLITE_BUSY`-Schreibfehler bei laufenden Backups).
  * Volle **MariaDB- & SQLite-Dialekt-Kompatibilität** für `claims_claims` (`AUTO_INCREMENT` / `VARCHAR(36)`), `setTrust`, `setBan`, `setManager`, `PlayerRepository.upsert` sowie `clansystem/managers/DatabaseManager.createAlliance`.
* **Claims Merge- & Split-Persistenz behoben (`ClaimManager.java`):**
  * Beim Zusammenführen (`claimChunksInWorld` & `mergeClaimGroup`) werden `banAll`, `clanTrustEnabled`, `allyTrustEnabled` sowie `managers` nun zuverlässig sowohl im RAM als auch in der Datenbank persistiert.
  * Beim Aufteilen nach Unclaim (`unclaimChunks`) werden `managers` nun ebenfalls auf den abgespaltenen Teilclaim übertragen und gespeichert.
  * `claimId` wird vor allen asynchronen DB-Schreib-Lambdas sauber gecaptured.

### 🧹 Command-Vereinheitlichung, Cleanup & SmallCaps
* **Einheitlich englische Commands (Nachrichten bleiben auf Deutsch):** DE/EN-Subcommand-Doppelungen bereinigt (`ClaimCommand`, `ClaimNametagCommand`, `PvPClaimBypassCommand`, `StaffClaimCommand`, `DeathChestCommand`/`Config`, `DragonEggCommand`, `MapControlCommand`, `LeaderboardCommand`, `StoneattackCommand`, `SitCommand`).
* **Dead-Code-Cleanup:** Ungenutzte/doppelte Klassen entfernt (`claims/util/VanishUtil`, `stoneattack/util/SmallCaps`, `pvpmanager/utils/UpdateChecker`, `RoundedShape`), `BypassManager` auf `SessionBypass` gestrafft, 10 ungenutzte `ThirdPartyHook`-Felder aus `HookManager` entfernt und doppeltes `PlayRewards`-`reloadConfig()` behoben.
* **SmallCaps:** Alle rohen `sendMessage("§...")`-Ausgaben in Claims-Commands und `ModuleCommandFilterListener` werden nun konsequent über `SmallCapsUtil.toSmallCaps(...)` ausgegeben.

---

## 33. Changelog v1.1.20

### 🛡️ Clan-Suffix, Datenbank-Hygiene & Architektur
* **Versionierung:** Plugin auf `1.1.20` angehoben und `plugin.yml` auf dynamisches `version: '${version}'` umgestellt.
* **Farbcode-Sperre im Clan-Suffix (`/clan suffix` & `ClanSuffixGUI`):** Eingaben mit `&`-, `§`- oder `<...>`-Formatierungscodes werden ab sofort direkt blockiert (mit deutscher SmallCaps-Fehlermeldung).
* **Doppeltes Backup-System entfernt:** Das alte parallele Backup-System in `clansystem/managers/DatabaseManager.java` wurde entfernt – nur noch der zentrale `DatabaseBackupManager` ist aktiv.
* **Legacy-DB-Schutz (`claims/database/Database.java`):** Das automatische Kopieren alter Legacy-DB-Dateien beim Start ist nun standardmäßig deaktiviert (`database.auto-migrate-legacy-db: false` in `claims/config.yml`).
* **Zentrales `util.Text`:** `claims/util/Text.java` nach `de.Z7534.ztone.util.Text` verschoben und alle 33 Referenzen umgestellt.

---

## 34. Changelog v1.1.21

### 🗺️ Claims-Karte & StoneSit (`/lay`) Bugfixes
* **Versionierung:** Plugin auf Version `1.1.21` (`+0.0.1` Patch) angehoben.
* **Claims-Karte Dot & Blickrichtung (`ClaimMapRenderer.java`):**
  * Kontextuelles Per-Player-Rendering (`super(true)`) aktiviert, sodass sich mehrere Spieler in derselben Welt nicht mehr gegenseitig Karte oder Cursor überschreiben.
  * 180°-Invertierung des Spieler-Pfeils behoben (`yawToCursorDirection` zeigt nun exakt in Blickrichtung).
  * Sub-Chunk-Positionierung ergänzt: Der Dot bewegt sich nun exakt entsprechend der Spielerposition innerhalb des mittleren Chunks statt starr auf `(0, 0)` zu kleben.
* **StoneSit `/lay`-Kopf-Fix (`StoneSitPose.java`):**
  * Fehlerhafte relative/absolute Kopfrotation in `updateDirection()` für Schlaf-/Liegeposen (`LAY`, `LEGS_UP`) entfernt und NPC-Rotation beim Spawn auf `yaw = 0f, pitch = 0f` sowie `ClientboundRotateHeadPacket(0)` fixiert – der Kopf schaut beim Liegen nun immer sauber gerade nach oben ohne wegzubuggen.

---

## 35. Changelog v1.2.0

### 📦 Auslagerung von StoneSit als eigenständiges Plugin (`Stonesit`)
* **Versionierung:** Plugin auf Version `1.2.0` (`+0.1.0` Minor) angehoben.
* **StoneSit extrahiert:** Das StoneSit-Modul wurde vollständig aus Ztone entfernt und als eigenständiges Paper-26.2-Plugin **Stonesit** veröffentlicht (analog zu Stonemute).
* **Nahtlose Integration:** `BanEnforcer` und `BorderHoppingManager` nutzen nun `Ztone.stopExternalStoneSit(Player)`, sodass Claim-Ban-Evictions und PvP-BorderHopping Spieler weiterhin sauber aus dem eigenständigen `Stonesit`-Plugin absetzen.

---

## 36. Changelog v1.3.0

### 🛠️ Admin-Status, GitHub-Update-Checker & JUnit-Tests
* **Versionierung:** Plugin auf Version `1.3.0` (`+0.1.0` Minor) angehoben.
* **Neuer Diagnose-Befehl (`/ztone status`):** Zeigt Admins aktive/inaktive Module, Datenbank-Typ & HikariCP-Pool-Auslastung, letztes Backup (Datum & Größe) sowie erkannte Hooks auf einen Blick.
* **Automatischer GitHub-Update-Checker (`GitHubUpdateChecker`):** Prüft beim Start asynchron auf neue GitHub Releases (`Z7534/Ztone`) und informiert Admins (`ztone.admin`) beim Join mit klickbarem Release-Link.
* **Automatisierte JUnit-5-Tests (`CoreLogicTest`):** Verifizieren vor jedem Build `ClaimMapRenderer`-Richtung & Sub-Chunk-Koordinaten, `SmallCapsUtil` und SemVer-Versionsvergleiche.

---

## 37. Changelog v1.3.1

### 🧹 Memory-Leak- & Task-Cleanup-Fixes
* **Versionierung:** Plugin auf Version `1.3.1` (`+0.0.1` Patch) angehoben.
* **Claims & PvPManager:** Automatisches Pruning für `ProtectionListener.recentMonsterVictims` (> 30s), `CombatManager`-Task wird nun sauber gespeichert & bei `onDisable()` gestoppt (inkl. periodischem `LootProtectionManager.cleanup()` und Bereinigung abgelaufener Offline-Tags).
* **PlayRewards, DeathChest & DragonEgg:** Quit-Eviction für `cachedPlayerData`, `cachedPlaytimeSeconds`, `lastClickTime`, `eggHolders` & `lastClaimWarning`; `activeChestSnapshots`-Leak bei abgelaufener Todeskiste behoben.
* **Shutdown & Hygiene:** `ClanPlaceholders` werden bei `onDisable()` sauber `unregister()`-t, `AbstractGUI.openGuis` auf `ConcurrentHashMap` + `clearAll()`, `GlowManager` räumt stale Offline-Referenzen auf, `Bukkit.getScheduler().cancelTasks(this)` bei `onDisable()`, und `HttpClient` in `GitHubUpdateChecker` schließt via `try-with-resources`.

---

## Changelog v1.3.2

* **Versionierung:** Patch-Update auf `1.3.2`.
* **Build-Fix:** Die Version in der `plugin.yml` wurde nicht neu erzeugt, daher zeigte `/pl` eine alte Version. `processResources` registriert Version und Beschreibung nun als Task-Inputs.

---

## Changelog v1.4.0

### DragonEgg Container-Sperre (v1.4.0)
- Neue konfigurierbare Option lock-containers: true in dragonegg/config.yml (wird per Config-Auto-Sync automatisch ergänzt).
- Blockiert das Ablegen des Dracheneis in **allen** externen Containern (Kisten, Enderchest, Werkbank inkl. 2x2-Grid, Shulkerboxen, Bundles, Backpacks/externe Plugin-GUIs, Hopper, ItemFrames, ArmorStands usw. – umgehbar mit /dragonegg bypass).
- Eigenes Inventar, Platzieren, Droppen, Einsammeln und Deathchest bleiben normal erlaubt.

---

## Changelog v1.5.0

### 🥚 DragonEgg Wöchentliche Quest & Admin-Vault
* **Versionierung:** Plugin auf Version `1.5.0` (`+0.1.0` Minor) angehoben.
* **Wöchentliche Quest (`/dragonquest`, Aliase: `/dq`, `/eggquest`):**
  * Zählt nur solange das Drachenei im eigenen Inventar liegt (Standard: 8h Spielzeit, 1.500 Blöcke abbauen, 150 Mobs besiegen innerhalb von 7 Tagen; konfigurierbar in `dragonegg/config.yml`).
  * Anti-Exploit-Temp-Save pro Spieler in `dragonegg/quest-data.yml`: Droppen/Platzieren und Wiederaufheben setzt Zyklus und Fortschritt nicht zurück.
  * Aufgeräumtes 3×9-Quest-GUI ohne unnötige Lore; Fallback-Nachricht, falls der Spieler kein Drachenei im Inventar hat.
  * `/dragonegg bypass` pausiert Quest- und Offline-Timer; beim Tod landet das Ei weiterhin normal in der Deathchest.
* **7-Tage-Offline-/Ablauf-Einzug & Admin-Vault (`/dragonegg vault`):**
  * Ist der Träger 7 Tage offline oder erfüllt die Wochen-Quest nicht rechtzeitig, wird der **exakte Original-ItemStack** (inkl. Custom-Lore/Name/PDC) in den Admin-Vault verschoben und bei Offline-Spielern beim nächsten Join sofort aus dem Inventar entfernt.
  * Admins (OP / `*` / `dragonegg.admin`) erhalten sofort und bei jedem Join eine klickbare SmallCaps-Benachrichtigung, die direkt `/dragonegg vault` öffnet.
  * Ist der Vault leer, zeigt `/dragonegg vault` eine Fallback-Nachricht (inkl. aktuellem Träger, falls jemand das Ei im Inventar hat).

---

## Changelog v1.5.1

### 🛡️ Claims Entity-Cramming-Limit & PvPManager Fixes
* **Versionierung:** Plugin auf Version `1.5.1` (`+0.0.1` Patch) angehoben.
* **Claims – Entity-Cramming-Limit deaktiviert:** Neue Config-Option `entity-cramming.disable-in-claims: true` in `claims/config.yml` (Standard: `true` → kein Entity-Cramming-Schaden/Limit mehr in Claims).
* **PvPManager – Nachrichten & Auto-Sync gefixt:**
  * Alle fehlenden Keys in `pvpmanager/locale/messages_de.properties` ergänzt (`Container_Blocked_InCombat`, `Egapple_Cooldown`, `Error_Not_Player`, `Error_Player_Not_Found`, `PvP_Usage`, `PvP_DragonEgg_Forced`, `Pet_Protected_Owner`, `Pet_Protected_Attacker`, `pvtg_tagged_manual`, `untag_*`, `teleporoverride_*`) und Tippfehler behoben (`/ᴘᴠᴘᴍ ʀᴇʟᴏᴀᴅ`, `ᴅᴇᴀᴋᴛɪᴠɪᴇʀᴇɴ`, `ᴅᴜ ʜᴀꜱᴛ`).
  * `LocaleManager` synchronisiert fehlende Keys in `messages_de.properties` nun automatisch beim Start/Reload und kollidiert nicht mehr mit unpräfixten Clan-Message-Keys.
  * `MessageDispatcher` unterstützt nun alle `CommandSender` (inkl. Konsole), sodass `{prefix}` und SmallCaps überall sauber ersetzt werden; `/pvptag`-Restzeit-Bug behoben.
* **PvPManager – Bugfixes & Cleanup:**
  * `examplecommand`-Standardeinträge aus `pvpmanager/config.yml` entfernt (kein Konsolen-Spam mehr).
  * `ActionBlockListener` respektiert nun alle Config-Flags (`Open Inventory`, `Teleport`, `Disable On Hit.Fly`, `Commands.Enabled`/`Whitelist`/`Command List`) sowie `EXEMPT`-Permissions.
  * `/pvp <ungültig>` zeigt nun Usage statt PvP auszuschalten; `PvpToggleManager` räumt bei Quit auf und bricht laufende State-Cooldowns bei Kampf-Tag ab.
  * Relikt-Commands `/testrace` und `/soup` entfernt.

---

## Changelog v1.6.0

### ⚔️ Clan-War-Überarbeitung, Klickbare Chat-Buttons & Global-Broadcast-Fix
* **Versionierung:** Plugin auf Version `1.6.0` (`+0.1.0` Minor) angehoben.
* **Clan-War – Keine Teilnehmerbegrenzung & „Nur rein, nicht raus“:**
  * Alle Mitglieder mit Rang-Permission `WAR_ALWAYS_PVP` nehmen automatisch am Krieg teil (kein `min(A, B)`-Limit, keine Zufallsauswahl).
  * Nachträglich berechtigte oder neu beigetretene Mitglieder werden automatisch in den laufenden Krieg aufgenommen; ein späterer Entzug der Permission entfernt sie nicht mehr.
* **Clan-War – 1 Leben & 75 %-Siegquote:**
  * Jeder Teilnehmer hat **1 Leben** – nach dem 1. Tod durch einen Kriegsgegner scheidet der Spieler sofort aus dem Krieg aus.
  * Ein Hauptclan verliert, sobald **75 %** seiner Teilnehmer (gerundet via `Math.round(total * 0.75)`) eliminiert wurden.
* **Clan-War – Allianzen einladen (Command + GUI):**
  * Hauptclans können eigene Allianzen per `/clan war invite <Ally>` oder über das neue `ClanWarAllyInviteGUI` (Button im `ClanWarDetailGUI`) in den Krieg einladen; Allianzen, die mit beiden Hauptclans verbündet sind, sind ausgeschlossen.
  * Eingeladene Allianzen nehmen per `/clan war accept <Clan>` oder klickbarem Chat-Button an (oder lehnen per `/clan war deny <Clan>` ab).
  * Allianz-Kämpfer können Gegner-Hauptclan und gegnerische Kriegs-Allies bekämpfen, scheiden nach 1 Tod aus und zählen **nicht** zur 75 %-Siegquote.
* **Clan-War – Neue Belohnung & Aufteilung:**
  * Gesamtbelohnung auf der Gewinnerseite: **100.000 \$** und **400 Clan-Punkte** (gleichmäßig auf Hauptclan + beteiligte gewinnende Allianzen aufgeteilt).
  * Bonus-Warps: **+3 Warps** bei Alleinsieg, **+1 Warp pro gewinnendem Clan** bei Sieg mit Allianz.
* **Klickbare `[✔ Annehmen]` / `[✖ Ablehnen]` Chat-Buttons:**
  * Eingebaut für Clan-Einladungen (`/clan accept` / `/clan deny`), Clan-Bewerbungen (`/clan applyaccept` / `/clan applydeny`), Allianz-Anfragen (`/clan ally accept` / `/clan ally deny`) und Kriegs-Allianz-Einladungen (`/clan war accept` / `/clan war deny`).
* **Global-Chat-Broadcasts gefixt:**
  * Bug in `ConfigManager.loadBroadcastSettings()` behoben (las `"broadcast"` statt `"broadcasts"`, wodurch alle Broadcast-Flags `false` blieben).
  * `member-joined`, `member-left`, `member-kicked`, `alliance-formed` und `alliance-broken` werden nun wieder sauber global im Chat ausgegeben (alle konfigurierbar unter `broadcasts:` in `clansystem/config.yml`).

---

## Changelog v1.6.1

### 💬 Einheitliche `>>`-Prefixe, SmallCaps- & Ally-Anzeige-Fixes
* **Versionierung:** Plugin auf Version `1.6.1` (`+0.0.1` Patch) angehoben.
* **Keine `[Krieg]`-Prefixe & keine rohen `&`-Farbcodes mehr:** Alle Kriegsmeldungen in `WarManager`, `PlayerListener`, `ClanCommand` und `clansystem/messages.yml` nutzen nun einheitlich `CLANSYSTEM >>` (sauber über `ColorUtils.colorize` + SmallCaps, kein doppeltes `CLANSYSTEM >> [KRIEG]` und kein rohes `&b&l...` mehr).
* **Ally-Einbindung komplett:** `ClanWarDetailGUI` zeigt nun auch alle Kämpfer der beigetretenen Kriegs-Allianzen (inkl. Status `IM KAMPF` / `☠ AUSGESCHIEDEN`); Sieger-Meldung zeigt bei Ally-Sieg auch die beteiligten Allianzen (`+ Ally`); `PlayerListener` meldet beim Join auch für Kriegs-Allianzen sauber den Gegner & 1-Leben-Status; `war.won` nutzt korrekten Singular/Plural (`1 dauerhafter Warp` vs. `3 dauerhafte Warps`).
* **SmallCaps-Fixes:** `DragonEggConfig.getMessage` und `ChatInputManager` formatieren nun alle Nachrichten in SmallCaps; PvPManager `Commands On Kill` nutzt nun `{prefix}`.

---

## Changelog v1.6.2

### ⚔️ War-GUI-Fixes, Doppelte Death-Message & ProtocolLib-Glow-Fixes
* **Versionierung:** Plugin auf Version `1.6.2` (`+0.0.1` Patch) angehoben.
* **War-GUIs aktualisiert (`ClanWarsGUI`, `ClanMainGUI`, `ClanInfoGUI`, `ClanTopGUI`):**
  * `ClanWarsGUI` zeigt nun das neue 1-Leben- / 75 %-System statt altem `0/3 Tode` und zeigt Kriege jetzt auch für beigetretene **Kriegs-Allianzen** an (`getMainClanIdForSide`); `ClanMainGUI` & `ClanInfoGUI` zählen Ally-Kriege mit; `ClanTopGUI` zeigt `+400 Punkte`.
* **Saubere Join-Kriegsbox (`PlayerListener`):** Kein wiederholtes `CLANSYSTEM >>` mehr vor jeder Zeile innerhalb der Trennlinien-Box.
* **Keine doppelte PvP-Death-Message (`EntityDeathListener`):** Unterdrückt die Vanilla-Death-Message (`event.deathMessage(null)`), sobald `Commands On Kill` aktiv ist.
* **ProtocolLib-Glow-Fix (`GlowPacketHook`, `PvpGlowPacketHook`, `pvpmanager.GlowManager`, `DragonEggManager`):**
  * `shallowClone()` vor Paket-Änderungen verhindert Cross-Viewer-Glow-Leaks.
  * `PvpGlowPacketHook.unregister()` entfernt nur noch seinen eigenen Listener statt alle Ztone-Listener (inkl. Clan-Glow).
  * Metadata-Refresh (`setGlowing(false)` → `setGlowing(true)`) beim Ende von Combat- oder DragonEgg-Glow bei aktivem Clan-Glow, sodass Außenstehende den Spieler sofort nicht mehr glowen sehen.

---

## Changelog v1.6.3

### ⌨️ Vollständige `/clan` Tab-Completion
* **Versionierung:** Plugin auf Version `1.6.3` (`+0.0.1` Patch) angehoben.
* **Tab-Completion vervollständigt (`ClanCommand.java`):**
  * `/clan war <declare|surrender|invite|accept|deny>` inkl. kontextbezogener Clan-Vorschläge (`invite` zeigt nur einladbare Allianzen, `accept`/`deny` nur offene Kriegs-Einladungen, `surrender` nur aktive Kriegsgegner).
  * `/clan ally <invite|accept|deny|remove>` inkl. kontextbezogener Vorschläge.
  * `/clan accept` / `/clan deny`, `/clan applyaccept` / `/clan applydeny`, `/clan home` / `/clan delhome` und `/clan rank delete|rename` komplett mit Tab-Completion ausgestattet.

---

## Changelog v1.6.4

### 🛡️ Großes Bugfix-, Exploit- & Stabilitäts-Update (Audit-Release)
* **Versionierung:** Plugin auf Version `1.6.4` (`+0.0.1` Patch) angehoben.
* **Clansystem & GUIs:**
  * `ConfigManager.loadDefaultRanks()` liest `default-ranks` nun korrekt als YAML-Liste (statt immer auf alte Hardcoded-Ränge zurückzufallen); `database-backup.max-backups` wird korrekt ausgewertet.
  * `/clanadmin taxes info` nutzt jetzt den richtigen Message-Key `admin.taxes.taxes-info`; `clansystem.admin.taxes` in `ClanAdminCommand` Tab-Completion ergänzt.
  * `MessageManager.applyPlaceholders()` korrumpiert keine Wörter mehr durch Substring-Ersetzung (`maximal` → `%max%`).
  * `ColorUtils.translateColors()` übersetzt nun auch `&x`-Hex-Codes (fix für kaputte Gradient-Placeholders); `stripColors()` entfernt alle `§`- und Großbuchstaben-Codes.
  * **Exploit-Fixes:** `ClanChestGUI` blockiert `COLLECT_TO_CURSOR` & `SWAP_OFFHAND` für Mitglieder ohne `CHEST_WITHDRAW` + behebt Resize-Dupe; `ClanBankTransactionsGUI` prüft Berechtigungen im Chat-Callback erneut und bucht atomar vor Auszahlung ab (Anti-TOCTOU); `ClanRankEditGUI` verhindert Privilege-Escalation & ungültige Prioritäten/Namen; `ClanSettingsGUI` benennt im `adminView` den Ziel-Clan statt des eigenen; `ClanApplicationActionsGUI` verhindert Doppel-Clan-Beitritt und vorzeitiges Löschen.
  * `ClanTopGUI` (Slot-Überlauf auf Rand & `§`-Codes), `ClanIconGUI` (Slot-Überlauf auf untere Reihe), `ClanInfoGUI` (Ally-War-Glow), `TeleportManager` (Warmup-Abbruch), `EconomyManager` (`ThreadLocal<DecimalFormat>`), `ClanTaxManager` (async + Doppel-`$$`-Fix) und `SqliteDialect` (`busy_timeout=10000` in `connectionInitSql`) gehärtet.
* **DragonEgg & ProtocolLib-Glow:**
  * **Dupe-Fixes:** `DragonEggQuestManager` entfernt Eier beim Einzug nun auch vom Maus-Cursor, sammelt mehrere Eier sauber in den Vault und setzt `currentlyHolding` beim Bypass-Logout zurück.
  * `DragonEggManager`: rekursive `isOrContainsEgg()`-Prüfung (Bundle in Shulkerbox), Metadata-Refresh beim Aufheben/Bypass-Wechsel bei aktivem Clan-Glow, kein Clan-Glow-Flackern bei `/dragonegg bypass on`.
  * `DragonEggListener`: blockiert Mob-Pickup von gedroppten Dracheneiern, MC-26.2-`*_SHELF`-Blöcke, Quest/Vault-GUI-Konflikt & `cannot-store`-Doppelmeldungen; `onEntityDeathQuest` zählt nur noch echte Mobs.
* **Deathchest, ClearLag, PlayRewards & Core:**
  * `DeathChestListener` & `DeathChestManager`: respektiert `keepInventory` & `itemsToKeep`, droppt Überschüsse >54 Slots sicher, blockiert `SWAP_OFFHAND`/`HOTBAR_MOVE_AND_READD`, respektiert `persistence: false`, schützt Nachbar-Hologramme & Bedrock, fix für `?`→`»` im GUI-Titel und Spielernamen in Hologrammen.
  * `PlayRewards`: MariaDB/MySQL-Upsert via `SqlDialect`, `tier_1` (`0.5h`) per `getDouble`, `isStreakClaimedToday` gesetzt (kein Join-Spam), `ConcurrentHashMap.newKeySet()` + `volatile`, MC-26.2-Sound-Keys + Volume/Pitch, `Text.line()` (keine kursiven GUI-Items), Prefix & Streak-Saver-Anzeige gefixt.
  * `ModuleCommandFilterListener`: rohe `&`-Codes gefixt, fehlende Claims-Subcommands ergänzt, Paper-API `Bukkit.getCommandMap()`.
  * `DatabaseBackupManager`: `/ztone reload` blockiert Main-Thread nicht mehr durch synchrones Backup (`cancelTask()`), `-wal`/`-shm`-Cleanup & SQL-Quote-Escaping.
  * `GitHubUpdateChecker`, `ClanCommand` & `plugin.yml`: einheitliche `»`-Prefixe, SmallCaps-Fixes & UTF-8-Mojibake behoben.

---

## Changelog v1.6.5

### ⚰️ DeathChest End-Fix & Audit + ⚔️ PvPManager Random-Combat-Fix
* **Versionierung:** Plugin auf Version `1.6.5` (`+0.0.1` Patch) angehoben.
* **DeathChest (End-Verschwinden & Komplett-Audit):**
  * **End-Void-Platzierung gefixt (`DeathChestManager.findSafePlacement`):** Sucht bei Void-Toden (`y < minHeight`) nun über die gesamte Bauhöhe (`minHeight`–`maxHeight`) inkl. Spiral-Suche im 16-Block-Radius nach der nächsten sicheren Insel-Oberfläche; im offenen End-Void wird auf erreichbarer Höhe (`y = 50`) statt bei `y = 1` tief im Abgrund platziert.
  * **Automatische Block-Integrität (`ensureChestBlocks`):** `tick()`, `onChunkLoad()` und `loadActiveChests()` prüfen nun beide Blöcke (`loc1` & `loc2`) und stellen zerstörte/überschriebene Kistenblöcke (z. B. durch Enderdrache, End-Portal-/Obsidian-Plattform-Regeneration oder Chunk-Reloads) sofort wieder als verbundene Doppelkiste her.
  * **End-Portal-, Plattform- & Container-Schutz:** `isProtectedBlock()` schützt `END_PORTAL`, `END_PORTAL_FRAME`, `END_GATEWAY`, `NETHER_PORTAL`, `DRAGON_EGG`, `BEDROCK`, `SPAWNER`, `LAVA` sowie sämtliche Container (`InventoryHolder`); die Vanilla-End-Spawn-Plattform (`x=98..102, y=48..52, z=-2..2`) wird bei der Platzierung gemieden.
  * **Zusätzlicher Event-Schutz (`DeathChestListener`):** Blockiert `EntityChangeBlockEvent` (Endermen, Wither, fallende Blöcke), `BlockFadeEvent`, `BlockFromToEvent` (Wasser/Lava) und `StructureGrowEvent` auf Deathchest-Blöcken.
  * **Kein Item-Verlust & saubere Persistenz:** Fallback-Drop bei `createDeathChest`-Fehler; beide Chunks (`loc1`/`loc2`) an Chunk-Grenzen geladen; `removeDeathChest()` persistiert sofort nach `chests.yml` (kein Crash-Dupe); `tick()` entfernt leere Kisten nicht während noch ein Spieler im Inventar/am Cursor hantiert; `WorldLoadEvent` + Pending-Queue für Multiverse-/spät geladene Welten (`load: STARTUP`).
  * **Stale Killer-Lock gefixt:** `DeathChestListener` nutzt `CombatManager.getLastAttacker()` nur noch bei aktivem Combat-Tag (`isTagged`).
* **PvPManager (Random-Combat-Fix & Härtung):**
  * **WorldGuard `pvp: allow` überschreibt `/pvp off` nicht mehr (`Pvpmanager.canPvP` & `pvpmanager/config.yml`):** Das alte `WorldGuard Overrides: true`-Relikt konnte in Regionen mit `pvp: allow` (z. B. `__global__`) beide Spieler unabhängig von `/pvp on/off` in den Kampf schicken. Erzwungenes PvP läuft nun eindeutig über das Custom-Flag `force-pvp: allow` (`WorldGuard Overrides` standardmäßig `false`).
  * **Zero-Damage-Hits, NPCs & Creative/Spectator (`CombatListener`, `CombatManager`):** `Other Settings.Ignore No Damage Hits` (`event.getDamage() <= 0`, Schneebälle, Eier, Angelhaken) wird nun ausgewertet; `Combat Tag.Enabled`, NPCs sowie Creative-/Spectator-Spieler werden nicht mehr getaggt.
  * **Potions, AreaEffectClouds & Angelhaken (`CombatListener`):** `onPotionSplash`, `onAreaCloud` und `onFish` prüfen jetzt einheitlich `World Exclusions`, WorldGuard `DENY` (Angreifer & Opfer), Claims, Respawn-Schutz, Clan-/Ally-Friendly-Fire und `intensity > 0`.
  * **Sauberes State-Cleanup (`CombatManager`, `OverrideManager`, `RespawnProtectionManager`):** `untag()` löscht nun auch `lastAttacker`; `/pvpoverride` wird beim Logout automatisch zurückgesetzt; `/pvpdimensiontoggle` speichert jetzt korrekt in `pvpmanager/config.yml`; `RespawnProtectionManager` liest den korrekten Config-Pfad `Player Kills.Anti Kill Abuse.Respawn Protection`.

---

## Changelog v1.7.0

### 🔔 Live GitHub-Release-Update-Benachrichtigung im Chat
* **Versionierung:** Plugin auf Version `1.7.0` (`+0.1.0` Minor) angehoben.
* **Live-Update-Checker (`GitHubUpdateChecker`):**
  * Prüft nun im laufenden Betrieb alle 5 Minuten asynchron mit HTTP-`ETag`/`If-None-Match` (Rate-Limit-schonend, `304 Not Modified` zählt nicht gegen das GitHub-Limit) auf neue GitHub Releases.
  * Sobald ein neues Release erkannt wird, erhalten alle aktuell online befindlichen Admins (OP oder `ztone.admin`) sofort eine klickbare SmallCaps-Chatnachricht inkl. Hover-URL (genau 1× pro neuer Version, kein Spam; Join-Hinweis bleibt zusätzlich aktiv).

---

## Changelog v1.8.0

### 🏰 Clansystem: Wöchentliche Quests, Aktivitäts-Log & Clan-Ping + 🗺️ Claims 40-Tage-Inaktivitäts-Cleanup
* **Versionierung:** Plugin auf Version `1.8.0` (`+0.1.0` Minor) angehoben.
* **Clansystem – Wöchentliche Clan-Quests (`/clan quests`, `ClanQuestManager`, `ClanQuestsGUI`):**
  * 3 gemeinsame Wochen-Ziele pro Clan (Blöcke abbauen, Monster besiegen, gemeinsame Spielzeit, Erze abbauen, Angeln), persistent in `weekly_quests`.
  * Belohnungen: Clan-Punkte, Clankassen-Bonus sowie automatischer **Steuer-Rabatt** (Standard: `-10 %` pro fertiger Quest, max. `-30 %`) beim nächsten Steuereinzug (`ClanTaxManager`).
  * Direkt im `ClanMainGUI` (Slot 11) und per `/clan quests` erreichbar.
* **Clansystem – Aktivitäts- & Truhen-Log (`/clan log`, `ClanActivityLogManager`, `ClanLogGUI`):**
  * Protokolliert exakte Item-Diffs beim Schließen der `/clan chest` (`+64 Diamond`, `-16 Oak Log`), Mitglieder-Beitritte/-Austritte/-Transfers, Bank-Ein-/Auszahlungen und abgeschlossene Quests persistent in `activity_logs`.
  * Paginiertes GUI mit Kategorie-Filter (`Alle → Truhe → Mitglieder → Clankasse → Quests`) im `ClanMainGUI` (Slot 15) und per `/clan log`.
* **Clansystem – Clan-Ping (`/clan ping [Notiz]`, `ClanPingManager`):**
  * Markiert eine Position temporär (Standard: 25 s, 10 s Cooldown) für alle online Clan-Mitglieder mit Live-Actionbar-Richtungspfeil (`⬆ ↗ ➡ ↘ ⬇ ↙ ⬅ ↖`), Distanz in Blöcken, Sound und Partikel-Säule.
* **Claims – 40-Tage-Inaktivitäts-Cleanup & Abmelde-Schutz (`ClaimInactivityManager`, `StaffClaimCommand`):**
  * Entfernt automatisch Claims von Spielern nach konfigurierbaren **40 Tagen** Offline-Zeit (periodischer Check + sichere Initialisierung alter Datensätze).
  * **Login-Reset:** Sobald ein Spieler sich einmal einloggt, wird sein Inaktivitäts-Timer (`last_seen`) sofort zurückgesetzt.
  * **Admin-Abmelde-Schutz:** Mit `/staffclaim inactivity exempt <spieler> [on|off]` (sowie `unexempt`, `list`, `info`, `reset`, `cleanup [tage] [confirm]`) können abgemeldete Spieler dauerhaft vom automatischen Cleanup befreit werden (persistent in `claims_players.inactivity_exempt`).

---

## Changelog v1.9.0

### 🏰 Clansystem: 40-Tage-Inaktivitäts-Cleanup & Admin-Schutz für Clans
* **Versionierung:** Plugin auf Version `1.9.0` (`+0.1.0` Minor) angehoben.
* **Automatisches Clan-Inaktivitäts-Cleanup (`ClanInactivityManager`):**
  * Überwacht die Aktivität jedes Clan-Mitglieds (`members.last_seen`, automatisches Update bei Join & Quit, sichere Initialisierung alter Datensätze).
  * Erst wenn **wirklich ALLE Mitglieder** eines Clans länger als konfigurierbare **40 Tage** offline sind, wird der Clan automatisch aufgelöst (`inactivity-cleanup:` in `clansystem/config.yml`). Sobald sich auch nur ein einziges Mitglied einloggt, wird der Timer sofort zurückgesetzt.
* **Admin-Befehl zum Schützen bestimmter Clans (`/clanadmin inactivity ...`, Permission `clansystem.admin.inactivity`):**
  * `/clanadmin inactivity exempt <clan> [on|off]` & `unexempt <clan>` — schützt abgemeldete Clans dauerhaft vor dem automatischen Cleanup (persistent in `clans.inactivity_exempt`).
  * `/clanadmin inactivity list` — listet alle geschützten Clans.
  * `/clanadmin inactivity info <clan>` — zeigt Online-Status, zuletzt aktives Mitglied, Offline-Tage, Resttage & Schutzstatus.
  * `/clanadmin inactivity reset <clan>` — setzt die Aktivität aller Mitglieder des Clans manuell zurück.
  * `/clanadmin inactivity cleanup [tage] [confirm]` — Vorschau ohne `confirm`, Ausführung mit `confirm`.

---

## Changelog v1.9.1

### 🎨 Clansystem Farb- & Format-Isolation (Kein Ausbluten mehr)
* **Versionierung:** Plugin auf Version `1.9.1` (`+0.0.1` Patch) angehoben.
* **Clan-Name & Suffix sauber zurückgesetzt (`Clan.getColoredName`, `Clan.getColoredSuffix`):** Hängen nun stets `&r` am Ende an, sodass Gradient-Farben, Fett (`&l`) oder Durchgestrichen (`&m`) aus Clan-Namen/Suffixen niemals in nachfolgenden Text, Chat oder PlaceholderAPI-Ausgaben ausbluten.
* **Automatische Farbwiederherstellung (`MessageManager.applyPlaceholders`):** Stellt nach farbigen Platzhaltern (`%clan%`, `%suffix%`, etc.) automatisch die zuvor aktive Textfarbe wieder her, falls direkt dahinter kein neuer Farbcode steht.
* **`/clanadmin forcejoin` & `forceleave`:** Textfarbe (`&a`) nach dem farbigen Clan-Namen explizit wiederhergestellt.

---

## Changelog v1.9.2

### 🛠️ Nachrichten- & Platzhalter-Audit (StoneAttack & PvPManager)
* **Versionierung:** Plugin auf Version `1.9.2` (`+0.0.1` Patch) angehoben.
* **StoneAttack (`LeaderboardCommand` & `stoneattack/messages.yml`):**
  * Fehlende Nachrichten-Keys behoben: `leaderboard.exclude-success` → `leaderboard.excluded-add-success`, `leaderboard.include-success` → `leaderboard.excluded-remove-success`, `leaderboard.player-not-found` → `general.player-not-found`, `leaderboard.tp-not-found` bei `/leaderboard tp` und `leaderboard.invalid-direction` bei ungültiger Richtung.
  * Fehlenden Key `leaderboard.list-empty` in `stoneattack/messages.yml` ergänzt (Auto-Sync über `ConfigUtil`).
  * Fehlenden `%input%`-Platzhalter bei `leaderboard.height-invalid` nachgereicht.
  * `/leaderboard reset`: Tab-Completion & Nutzung auf `<all|week|month>` vereinheitlicht (inkl. `woche`/`monat`-Alias) und nutzt nun `leaderboard.reset-invalid-period`.
* **PvPManager (`pvpmanager/locale/messages_de.properties`):**
  * 10 fehlende Locale-Keys ergänzt (`Respawn_Protection_Started`, `Respawn_Protection_Attacker`, `Respawn_Protection_Victim`, `Respawn_Protection_Cannot_Attack`, `Loot_Protection_Winner_Notice`, `Loot_Protection_Pickup_Denied`, `Exp_Won`, `Exp_Stolen`, `Recycled_Item`, `Kill_Abuse_Warning`), die per `LocaleManager.syncMissingKeys` automatisch in bestehende Dateien nachgetragen werden.
* **Tests:** `CoreLogicTest` um Ressourcen-Key-Prüfung für StoneAttack & PvPManager erweitert.

---

## Changelog v1.9.3

### 🛡️ Claims & Clans Inaktivitäts-Fix + Automatische Claim-Wiederherstellung mit allen Rechten
* **Versionierung:** Plugin auf Version `1.9.3` (`+0.0.1` Patch) angehoben.
* **Ursachen-Fix (`ClaimInactivityManager` & `ClanInactivityManager`):**
  * Nutzt nun stets `Math.max(dbLastSeen, offline.getLastSeen(), offline.getLastPlayed())` inkl. Sekunden/Millisekunden-Normalisierung und Plausibilitätsprüfung (`>= 2020-01-01`), sodass aktive Spieler/Clans niemals wegen veralteter Datenbank-Einträge fälschlich gelöscht werden.
  * `last_seen` wird jetzt zusätzlich alle 60 Sekunden (`ActivityManager`) sowie synchron beim Server-Shutdown (`Claims.onDisable()` / `Ztone.onDisable()`) gespeichert.
  * Der automatische Cleanup-Task startet nicht mehr bereits 60 Sekunden nach Serverstart, sondern erst nach dem regulären Prüf-Intervall (Standard: 60 Minuten).
* **Automatische & manuelle Claim-Wiederherstellung (`ClaimInactivityManager.restoreDeletedByInactivity`, `/staffclaim inactivity restore`):**
  * Prüft beim Serverstart automatisch alle bisherigen `InactivityCleanup`-Löschungen in `claims_logs` (idempotent, 1× pro Log-ID) und stellt die Claims **inklusive aller Rechte** (Trust mit exakten Perm-Masks, Manager, Bans, Visitor-Flags, Clan-/Ally-Trust, Ban-All) aus den SQLite-Backups unter `plugins/Ztone/backups/claims_*.db` wieder her (Fallback auf `claims_logs`/`claims_log_chunks`).
  * **Schutz neuer Claims:** Bereits nach der Löschung neu geclaimte/überschriebene Chunks werden niemals überschrieben – bestehende neue Claims bleiben vollständig erhalten; nur noch freie Chunks werden wiederhergestellt.
  * Verifizierte künftige Auto-Cleanups loggen als `AutoInactivityCleanup`, sodass beim nächsten Neustart keine Endlos-Wiederherstellung entsteht (manuell jederzeit via `/staffclaim inactivity restore` abrufbar).

---

## Changelog v1.9.4

### 🚨 Kritischer Fix: Clan-Tabellen-Präfix (`clan_` vs. `ztone_`) & SQLite-Backup-Rechte-Sync
* **Versionierung:** Plugin auf Version `1.9.4` (`+0.0.1` Patch) angehoben.
* **Clan-DB Präfix-Fix (`DatabaseManager`):**
  * Behoben: Bisher konnte SQLite beim Start auf eine veraltete `ztone_clans`-Kopie umschalten (inkl. kaputter `FOREIGN KEY REFERENCES clan_clans(id)`-Constraints → `SQLITE_CONSTRAINT_FOREIGNKEY`), sobald die aktive `clan_clans`-Tabelle weniger Einträge hatte als die alte Kopie.
  * Jetzt bleibt das konfigurierte Präfix (`clan_`) **immer** aktiv, solange es Einträge enthält; ein Fallback auf ein anderes Präfix erfolgt nur noch, wenn die konfigurierte Tabelle komplett leer ist. Die Erstellung fehlerhafter Gegenstück-Tabellen (`createRealCounterpartTables`) wurde entfernt.
  * Neuer Admin-Befehl `/clanadmin inactivity restore`: stellt fehlende Clans inkl. Rängen, Mitgliedern, Homes, Warps & Clan-Truhe aus `plugins/Ztone/backups/*clans*.db` wieder her, ohne bestehende Clans anzutasten.
* **Claims Backup-Rechte-Fix (`ClaimInactivityManager`, `ClaimRepository`, `/staffclaim inactivity syncrights`):**
  * Nutzt für SQLite-Backups jetzt direkt `new org.sqlite.JDBC().connect(...)` statt `DriverManager.getConnection(...)` (umgeht die Paper/Leaf-Plugin-Classloader-Isolation, die zuvor `0 Trust-Eintraege` verursachte).
  * Führt beim Serverstart automatisch (und manuell via `/staffclaim inactivity syncrights`) einen Rechte-Sync für bereits aus dem Claim-Log wiederhergestellte Claims durch und trägt fehlende Trust-, Manager-, Ban- und Flag-Rechte aus `plugins/Ztone/backups/*claims*.db` nach.

---

## Changelog v1.9.5

### 🛡️ Watchdog-Freeze / Evict-Teleport-Loop Fix & Freier Claim-Zutritt für Drachenei-Träger
* **Versionierung:** Plugin auf Version `1.9.5` (`+0.0.1` Patch) angehoben.
* **DragonEgg ohne Claim-Einschränkungen (`DragonEggManager`, `DragonEggConfig`, `dragonegg/config.yml`):**
  * Drachenei-Träger können Claims nun grundsätzlich normal und ohne Einschränkungen betreten (`allow-claim-entry: true`, `isClaimBlocked()` immer `false`, keine automatische Claim-Eviction mehr für Dracheneier).
* **Watchdog-Freeze & Evict-Loop-Schutz (`BanEnforcer`, `ActivityListener`):**
  * `BanEnforcer.evict(...)` besitzt nun einen Re-Entrancy-Guard (`isEvicting`), einen 1000-ms-Cooldown pro Spieler, eine Endlosschleifen-Erkennung (nach 3 konsekutiven Versuchen Eskalation auf einen verifiziert sicheren Spawn außerhalb aller gesperrten Claims bzw. sauberer Abbruch statt Endlos-Teleport) sowie Caching der geparsten Evict-Nachricht (`Component`).
  * `ActivityListener.onTeleport(...)` ignoriert laufende Evict-Teleports (`isEvicting`), prüft über `findSafeSpotOutside(player, to, claim)` auch angrenzende gesperrte Claims und bricht den Teleport ab, falls kein sicheres Ziel existiert.
  * Cleanup der Spieler-States (`pendingChecks`, `evicting`, `lastEvictMs`, `consecutiveEvicts`) beim `PlayerQuitEvent`.
* **Performance-Optimierung (`DragonEggListener`, `DragonEggManager`):**
  * `DragonEggListener.scheduleCheck(...)` dedupliziert ausstehende Checks per `Set<UUID>` (max. 1 Task pro Spieler), prüft Online- & Evicting-Status und vermeidet unnötige `getItemMeta()`-Aufrufe in `isBundle(...)`.
  * `DragonEggManager.isOrContainsEgg(...)` prüft vor `hasItemMeta()`/`getItemMeta()` erst per `isContainerMaterial(Material)`, ob das Item überhaupt ein Container (Shulkerbox, Bundle, Kiste, Fass, Dispenser, Dropper, Hopper) ist, und verhindert den doppelten Inventar-Scan in `checkHoldsEgg(...)`.

---

## Changelog v1.10.0

### 👑 DragonEgg Admin-Commands & Quest-Urlaub (Befreiung / Verwaltung)
* **Versionierung:** Plugin auf Version `1.10.0` (`+0.1.0` Minor) angehoben.
* **Quest-Urlaub & Befreiung (`/dragonegg quest exempt <spieler> <tage|perm|off>`):**
  * Befreit Spieler persistent (in `dragonegg/quest-data.yml`) für X Tage (1–365) oder dauerhaft (`perm`) von der Wochen-Quest und dem Offline-Einzug – auch für Offline-Spieler nutzbar.
  * Während einer aktiven Befreiung oder aktivem `/dragonegg bypass` werden Wochen-Zyklus- und Offline-Timer automatisch pausiert, sodass keine Restzeit verloren geht.
  * Das `/dragonquest`-GUI zeigt im Status-Slot (Slot 4) nun klar an, wenn ein Spieler per Bypass oder Quest-Urlaub befreit ist (inkl. Restdauer).
* **Weitere neue Admin-Commands (`dragonegg.admin`, vollständige Tab-Completion):**
  * `/dragonegg quest complete <spieler>` – markiert die aktuelle Wochen-Quest sofort als erfüllt.
  * `/dragonegg quest reset <spieler>` – setzt Wochen-Fortschritt & Zyklus-Timer zurück.
  * `/dragonegg quest extend <spieler> <tage>` – verlängert die aktuelle Wochenfrist um X Tage.
  * `/dragonegg info [spieler]` – zeigt Status (Online/Offline, Ei-Besitz, Bypass, Quest-Urlaub, Restzeit & Quest-Fortschritt).
  * `/dragonegg list` – Übersicht über alle erfassten Ei-Träger, aktive Quest-Befreiungen, ausstehende Offline-Entfernungen & Vault-Anzahl (inkl. klickbarem `[Vault öffnen]`).
  * `/dragonegg confiscate <spieler>` – zieht das Drachenei manuell (online sofort oder offline beim nächsten Join) in den Admin-Vault ein.

---

## Changelog v1.10.1

### ⚔️ PvP-Death-Message: Waffen-Anzeigename mit `&`-Farbcodes & `&r`-Reset
* **Versionierung:** Plugin auf Version `1.10.1` (`+0.0.1` Patch) angehoben.
* **Waffenname in Kill-Nachrichten (`EntityDeathListener`):**
  * `{item}` in `Player Kills.Commands On Kill.Commands` nutzt nun den benutzerdefinierten Anzeigenamen (`displayName` / `itemName`) der Waffe in der Haupthand statt des rohen Material-Enums (Fallback: formatierter Materialname wie `Mace` oder `Faust` bei leerer Hand).
  * Adventure-Farben (inkl. Hex-Farben `&#RRGGBB`) sowie direkte `&`-Farbcodes (z. B. vom Amboss) werden vollständig über `LegacyComponentSerializer` + `ColorUtils.colorize(...)` erkannt und gerendert.
  * Am Ende des Waffennamens wird automatisch `&r` angehängt (sofern nicht bereits vorhanden), damit Farben und Formatierungen (z. B. Fett/Kursiv) danach sauber zurückgesetzt werden.

---

## Changelog v1.11.0

### 🥚 DragonEgg: Feste Config-Lore (Platzieren & Abbauen) & Live-Update bei `/dragonegg reload`
* **Versionierung:** Plugin auf Version `1.11.0` (`+0.1.0` Minor) angehoben.
* **Feste Lore & Name aus der Config (`egg.secured.fixed-lore: true`):**
  * Gesicherte Dracheneier erhalten neben dem konfigurierten Namen und der festen Lore aus `dragonegg/config.yml` ein persistentes PDC-Tag (`ztone:secured_dragon_egg` inkl. optionalem `<player>`/`<date>`-Metadaten-Cache).
  * Beim Platzieren und erneuten Abbauen – inklusive Abbau per Hand/Spitzhacke, Fackel/Fallen (`FallingBlock`), Teleport (`BlockFromToEvent`), Kolben oder Explosion – bleibt das Drachenei persistent in `dragonegg/placed-eggs.yml` getrackt (auch über Server-Restarts hinweg) und erhält beim Droppen automatisch wieder exakt die konfigurierte Lore und den Namen.
* **Live-Update bei `/dragonegg reload` & `/ztone reload`:**
  * Ändert sich die Lore oder der Name in `dragonegg/config.yml`, aktualisiert `/dragonegg reload` (bzw. `/ztone reload`) sofort alle Dracheneier in sämtlichen Online-Spielerinventaren (inkl. Cursor & Container), auf dem Boden in geladenen Welten, im Admin-Vault (`/dragonegg vault`) sowie in den Quest-Snapshots.
  * Offline-Spieler erhalten die aktualisierte Lore automatisch beim nächsten Server-Beitritt.

---

## Changelog v1.12.0

### 📦 Neues Performance-Modul: `itemstacker` (Unbegrenztes Boden-Item-Stacking)
* **Versionierung:** Plugin auf Version `1.12.0` (`+0.1.0` Minor) angehoben.
* **Nur Boden-Items, 1 Entity inkl. Display:**
  * Fasst identische Boden-Items (`ItemStack.isSimilar(...)` inkl. Name, Lore, Verzauberungen, Haltbarkeit, Trank-Effekte, Shulker-Inhalt & PDC) zu einem einzigen `Item`-Entity zusammen – inklusive nicht-stackbarer Items (1er-Stacks wie Schwerter, Rüstungen, Tränke) und 16er-Stacks (z. B. Enderperlen, Schneebälle).
  * Unbegrenztes Stack-Limit standardmäßig (`max-stack-size: -1` in `itemstacker/config.yml`, optional begrenzbar).
  * Das schwebende Mengen-Display über dem Item nutzt den nativen CustomName des `Item`-Entities (0 Extra-Entities, automatische Bewegung, keine verwaisten Hologramme bei Despawn oder ClearLag).
  * Respektiert PvPManager-Loot-Owner (`item.getOwner()`), Deko-/Shop-Items (`canPlayerPickup()`), konfigurierbare `disabled-worlds` und `blacklist`.
* **100 % dupe-freie Entnahme & Farm-Kompatibilität:**
  * Spieler-Pickup (`EntityPickupItemEvent`), Trichter/Hopper (`InventoryPickupItemEvent`) sowie Allays/Villager/Mobs entnehmen stets exakt so viele Items wie in das Ziel-Inventar passen und aktualisieren den Rest-Stack am Boden persistent per PDC (`ztone:itemstacker_amount`).
  * Periodischer Spatial-Grid-Sweep (`merge-interval-ticks: 20`) fasst auch nachträglich bewegte Items (z. B. Wasser-/Eisstraßen) in O(n) zusammen.
* **Admin-Command & Modul-Steuerung:**
  * Neuer Befehl `/itemstacker <merge|status|reload>` (Alias `/istack`, Permission `itemstacker.admin`) mit deutscher SmallCaps-Ausgabe und Tab-Completion.
  * Steuerbar über `modules.itemstacker: true` in `config.yml`, eingebunden in `/ztone status`, `/ztone reload` und `ModuleCommandFilterListener`. ClearLag bleibt unverändert erhalten.

---

## Changelog v1.12.1

### 🛡️ Sicherheits-, Bug- & Performance-Fixes
* **Versionierung:** Plugin auf Version `1.12.1` (`+0.0.1` Patch) angehoben.
* **Clankasse Race-Condition / Dupe-Fix (`ClanCommand`, `Clan`):** `handleWithdraw` zieht den Betrag nun zuerst atomar (`synchronized`) per `clan.withdraw(amount)` ab und führt erst danach `eco.depositPlayer(...)` aus; bei einem Vault-Fehler wird der Betrag sofort per `clan.deposit(amount)` zurückgebucht.
* **Non-Blocking Offline-Spieler-Auflösung (`ClanCommand`, `ClanAdminCommand`, `LeaderboardCommand`):** Synchron blockierende `Bukkit.getOfflinePlayer(String)`-Aufrufe im Main-Thread wurden durch direkte Clan-Member-/Bewerbungs-Suche sowie `Bukkit.getOfflinePlayerIfCached(name)` ersetzt.
* **PvPManager `{item}`-Sanitizing & Respawn-Commands (`EntityDeathListener`):**
  * `{item}` wird vor der Einsetzung in Konsolen-Commands bereinigt (Steuerzeichen/Newlines, `<`/`>` gegen MiniMessage-Injection, `@`-Selektoren entfernt, Maximallänge 64 Zeichen).
  * `Commands On Respawn` werden nun erst beim tatsächlichen `PlayerRespawnEvent` ausgeführt (inkl. Cleanup bei `PlayerQuitEvent`).
* **ClearLag Schutz & Performance (`ClearLagManager`):** Nutzt nun `world.getEntitiesByClass(Item.class)` statt `world.getEntities()` und löscht niemals Deko-/Shop-Items (`!canPlayerPickup()` oder `pickupDelay >= 32000`) sowie `DRAGON_EGG`.
* **ItemStacker Fixes (`ItemStackerListener`, `itemstacker/config.yml`):** `DRAGON_EGG` standardmäßig auf der `blacklist`; bei Spieler-Pickup gestackter Items wird nun `Statistic.PICKUP` korrekt hochgezählt.
* **Claims Grief-Schutz (`ProtectionListener`):** Blockiert unberechtigtes Bearbeiten/Rechtsklicken von Schildern (`SignChangeEvent`, `Tag.ALL_SIGNS`), `PlayerBucketEntityEvent` (Axolotl/Fische) sowie fremde Blöcke aus `StructureGrowEvent` und `BlockFertilizeEvent`.
* **Stonelog Webhook-Token-Maskierung (`DiscordWebhookSender`):** Log-Ausgaben maskieren Discord-Webhook-URLs künftig als `.../api/webhooks/<id>/***`.
* **ClanChestGUI Sicherheit & Performance (`ClanChestGUI`, `ClanManager`):** Offene Clan-Truhen werden bei Kick/Entfernen oder Clan-Auflösung automatisch (inkl. Cursor-Rückgabe) geschlossen; DB-Speicherung beim Schließen erfolgt nur noch bei tatsächlicher Inhaltsänderung.
* **StoneVoice Prefix-Hygiene (`AdminVoiceManager`, `AdminJoinVoiceCommand`):** Alte `[StoneVoice]`-Tags durch einheitliches `»`-Prefix in SmallCaps ersetzt.

---

## Changelog v1.12.2

### 🛡️ ZProtect-Kompatibilität (`PvPManager`)
* **Versionierung:** Plugin auf Version `1.12.2` (`+0.0.1` Patch) angehoben.
* **Anti-Cheat-Setbacks im Kampf (`ActionBlockListener`):** Erlaubt `ZProtect`-Setback-Teleports (Metadata `zprotect_setback`) während aktivem Combat-Tag, statt sie als Spieler-Teleport zu blockieren.
* **Border-Pushback Whitelisting (`BorderHoppingManager`):** Setzt vor `event.setTo(...)`-Rücksetzungen kurzzeitig die Metadata `zprotect_exempt_move` (1500 ms), sodass `ZProtect` keinen `Speed`/`Step`-False-Positive auslöst.

---

## Changelog v1.13.0

### 🏛️ Claims 40-Tage-Inaktivität → `HIGHTEAM`-Übernahme & Clan-Auto-Deletion Kassen-Auszahlung
* **Versionierung:** Plugin auf Version `1.13.0` (`+0.1.0` Minor) angehoben.
* **Claims 40-Tage-Inaktivität (`ClaimInactivityManager`, `ClaimManager`, `ClaimRepository`, `StaffClaimCommand`):**
  * Inaktive Claims (>40 Tage offline, sofern nicht per `/staffclaim inactivity exempt` geschützt) werden **nicht mehr gelöscht**, sondern automatisch an den virtuellen System-Besitzer **`HIGHTEAM`** übertragen (`INACTIVITY_TRANSFER` im Claim-Log inkl. ehemaligem Besitzer).
  * Alle bisherigen Spieler-Rechte (Trust, Manager/Truster, Bans, Ban-All, Clan-/Ally-Trust & Visitor-Rechte) werden dabei atomar in einer Transaktion bereinigt, sodass der Claim keinem Spieler mehr gehört, sondern geschützt dem `HIGHTEAM` zugeordnet ist.
  * Benachbarte `HIGHTEAM`-Claims werden bewusst **nicht** automatisch zusammengeführt, damit einzelne übernommene Grundstücke getrennt bleiben.
  * **Strikte Unclaim-Berechtigung:** `HIGHTEAM`-Claims können normal über `/staffclaim unclaim HIGHTEAM <nr>`, `/staffclaim unclaimhere` oder `/staffclaim unclaimhereonly` geunclaimt werden – jedoch **ausschließlich von OP-Spielern oder Spielern mit `*`-Rechten** (sowie Konsole); reguläre Teammitglieder mit `claims.admin.unclaim` werden abgewiesen (`highteam-unclaim-denied`).
  * **Einheitliche Anzeige & Admin-Lookup:** Actionbar (`ActivityManager`), PlaceholderAPI (`%claims_claim%`), `/staffclaim info HIGHTEAM`, `/staffclaim tp HIGHTEAM <nr>`, `/staffclaim loginfo`, `/claimnametags` und `/claimspvpoverride` zeigen durchgehend `HIGHTEAM` an.
* **Clansystem Auto-Deletion Clankassen-Auszahlung (`ClanInactivityManager`, `EconomyManager`, `ClanAdminCommand`):**
  * Wird ein inaktiver Clan nach Ablauf der 40-Tage-Frist (automatisch oder über `/clanadmin inactivity cleanup`) aufgelöst und besitzt positives Guthaben in der Clankasse (`balance > 0`), wird der gesamte Betrag per Vault-Economy automatisch auf das Konto des **zuletzt online gewesenen Clan-Mitglieds** ausgezahlt (bei Gleichstand Priorität für den Leader, Fallback auf Leader-UUID).
  * Atomare Auszahlungsschutz-Logik: Schlägt Vault fehl oder ist keine Economy verfügbar, wird der Kontostand zurückgesetzt und die Clan-Löschung übersprungen, damit niemals Geld verloren geht.
  * `/clanadmin inactivity cleanup` zeigt in der Vorschau und Zusammenfassung den auszuzahlenden Kassenbetrag sowie den Zielspieler an.

---

## Changelog v1.13.1

### 🧹 ClearLag: Config-Option zum Deaktivieren der Auto-Clears (`auto-clear-enabled`)
* **Versionierung:** Plugin auf Version `1.13.1` (`+0.0.1` Patch) angehoben.
* **Auto-Clear abschaltbar (`clearlag/config.yml: auto-clear-enabled: true`):**
  * Mit `auto-clear-enabled: false` werden der automatische ClearLag-Timer sowie die 5m-/1m-Vorwarnungen vollständig deaktiviert – alle Befehle (`/clearlag clear`, `/clearlag time`, `/clearlag reload`) bleiben jedoch uneingeschränkt aktiv und nutzbar.
  * Live umschaltbar via `/clearlag reload` und `/ztone reload` (inkl. `ClearLagModule.reload()` → `manager.syncWithConfig()`).
  * `/clearlag time` und PlaceholderAPI (`%clearlag_countdown_digital%` → `--:--`, `%clearlag_countdown_smallcaps%` → `ᴅᴇᴀᴋᴛɪᴠɪᴇʀᴛ`, neu `%clearlag_auto_enabled%`) spiegeln den deaktivierten Zustand sauber wider.

---

## Changelog v1.13.2

### ⏱️ Claims Inaktivitäts-Cleanup: Dezimalwerte für Tests (Standard bleibt 40 Tage)
* **Versionierung:** Plugin auf Version `1.13.2` (`+0.0.1` Patch) angehoben.
* **Dezimalwerte in `claims/config.yml` (`ConfigManager`, `ClaimInactivityManager`):**
  * `inactivity-cleanup.days` (Standard unverändert **`40`**) und `inactivity-cleanup.check-interval-minutes` (Standard unverändert **`60`**) unterstützen nun Dezimalzahlen wie `0.0001` (≈ 8,64 Sekunden, Minimum `0.00001` Tage / 1 Sekunde bzw. `0.05` Min. / 3 Sekunden) – auch mit Komma als String. Ungültige Werte (`<= 0`, `NaN`, Text) fallen sicher auf den Standard (`40` bzw. `60`) zurück.
  * `/staffclaim inactivity cleanup <tage> [confirm]` (sowie `/staffclaim cleanup`), `/staffclaim inactivity info` und `/staffclaim inactivity list` unterstützen Dezimalwerte und zeigen bei Zeiten unter 1 Tag automatisch Sekunden/Minuten/Stunden statt `0 Tage` an; Claim-Logs nutzen ebenfalls präzise Zeitangaben.
* **Live-Timer-Rescheduling bei Reload (`Claims.scheduleInactivityTask`, `/staffclaim reload`, `/ztone reload`):**
  * Änderungen an `inactivity-cleanup.enabled` oder `check-interval-minutes` werden nun beim `/staffclaim reload` und `/ztone reload` sofort ohne Server-Neustart auf den laufenden Inaktivitäts-Task angewendet.

---

## Changelog v1.14.0

### 🛡️ Clansystem: Leave-Cooldown (Join & Create), `VIEW_LOGS`-Recht, Vollständiges Audit-Log & Clan-/Allianz-PvP
* **Versionierung:** Plugin auf Version `1.14.0` (`+0.1.0` Minor) angehoben.
* **Freiwilliger Leave-Cooldown (`ClanManager`, `ClanCommand`, `NoClanGUI`, `ClanApplicationActionsGUI`, `ClanAdminCommand`):**
  * Verlässt ein Spieler seinen Clan **selbstständig** (`/clan leave` oder GUI-Button, nicht bei Kick/Auflösung/Admin-`forceleave`), erhält er eine persistente Abklingzeit (`clansystem/config.yml: clan.leave-cooldown`, Standard `"24h"` – unterstützt Sekunden wie `3600`/`86400` sowie Einheiten wie `"24h"`, `"12h"`, `"1.5h"`, `"30m"`, `"1d"` oder optional `leave-cooldown-hours`; `0` = deaktiviert).
  * Während des aktiven Cooldowns (sofern kein `clansystem.bypass.cooldown`) sind **Beitritt** (`/clan join`), **Einladungs-Annahme** (`/clan accept`), **Einladen durch andere Clans** (`/clan invite`), **Bewerben** (`/clan apply`), **Bewerbungs-Annahme** (`/clan applyaccept` & GUI) sowie **Clan-Erstellung** (`/clan create` & `NoClanGUI`) atomar über In-Memory-Cache + DB-Persistenz gesperrt.
  * Neuer Admin-Befehl `/clanadmin cooldown <info|clear> <spieler>` zum Prüfen und Zurücksetzen.
* **Clan-Berechtigung `VIEW_LOGS` & vollständiges Aktivitäts-Log (`Permission`, `ClanActivityLog`, `ClanActivityLogManager`, `ClanLogGUI`, `ClanMainGUI`):**
  * Neues Rangrecht **`VIEW_LOGS`** (`Aktivitäts-Log einsehen`, Standard für Leader & `Co. Owner`, nicht für `Member`, frei konfigurierbar in der Rang-Verwaltung). `/clan log` und der Log-Button im `ClanMainGUI` prüfen das Recht strikt; Admins können Logs zusätzlich via `/clanadmin log <clan>` einsehen.
  * **Vollständige Protokollierung** aller Clan-Aktionen inkl. Akteur und Alt→Neu-Werten über 9 filterbare Kategorien (`Truhe`, `Mitglieder`, `Einstellungen`, `Ränge`, `Diplomatie`, `Homes & Warps`, `Clankasse`, `Quests`, `Sonstiges`): Umbenennen, Farbe, Durchgestrichen, Farbverlauf & Start-/Endfarbe, Icon, Suffix, Glow, Beitrittsart, Clankriege, Clan-PvP, Allianz-PvP, Inaktivitäts-Schutz, Rang-Erstellung/-Löschung/-Umbenennung/-Rechte/-Priorität, Befördern/Degradieren/Rang setzen, Einladungen, Bewerbungen (Eingang/Annahme/Ablehnung), getrennte Leave- vs. Kick-Logs (mit Kicker-Name), Leitungs-Übertragung, Homes, Warps & Allianz-Warp-Freigabe, Allianzen, Kriege, Steuern, Admin-Bank-Aktionen, Level-Ups & Pings.
* **Separates Clan-PvP & beidseitiges Allianz-PvP (`Clan`, `DatabaseManager`, `ClanSettingsGUI`, `ClanCommand`, `PvPListener`, `CombatListener`):**
  * Neue persistente Clan-Einstellungen (`clan_pvp_enabled`, `ally_pvp_enabled`, beide standardmäßig aus), umschaltbar im neuen 54-Slot-`ClanSettingsGUI` sowie per `/clan pvp [on|off]` und `/clan allypvp [on|off]` (inkl. Clan-Broadcast & Log-Eintrag).
  * **Clan-PvP** erlaubt Friendly Fire innerhalb des eigenen Clans; **Allianz-PvP** erlaubt PvP zwischen verbündeten Clans **ausschließlich dann, wenn BEIDE verbündeten Clans Allianz-PvP aktiviert haben** (inkl. Live-Statusanzeige im `ClanAlliesGUI` & `ClanSettingsGUI`).
  * Vollständig in `clansystem/PvPListener` **und** `pvpmanager/CombatListener` (`Ztone.isClanFriendlyFireBlocked`) integriert; Kills an verbündeten Spielern vergeben keine normalen Clan-Punkte.
* **Tests:** JUnit-5-Suite (`CoreLogicTest`) um Dauer-Parser, Clan-/Allianz-PvP-Regeln, `VIEW_LOGS`-Rechte, Filter-Zyklus & Config-/Message-Validierung erweitert.

---

## Changelog v1.14.1

### ⏱️ ItemStacker: Vanilla-Despawn-Timer bei jedem Stack-Update aktualisieren
* **Versionierung:** Plugin auf Version `1.14.1` (`+0.0.1` Patch) angehoben.
* **Automatisches Despawn-Timer-Reset beim Zusammenfassen & Teil-Aufsammeln (`ItemStackerManager`, `ItemStackerListener`, `ItemStackerConfig`):**
  * `reset-despawn-timer-on-merge` ist in `itemstacker/config.yml` nun standardmäßig **`true`** und wird für bestehende Server-Configs einmalig über `config-version: 2` automatisch von `false` auf `true` migriert (spätere manuelle Änderungen durch Admins bleiben dauerhaft erhalten).
  * Immer wenn weitere Items in einen bestehenden Stack zusammengefasst werden (z. B. `120x` → `121x` → …), wird der Vanilla-Item-Despawn-Timer (5 Minuten / `ItemEntity.age` via `setTicksLived(1)`) über `ItemStackerManager.resetDespawnTimer(...)` frisch zurückgesetzt, sodass aktiv wachsende Stacks nicht mitten im Betrieb nach 5 Minuten verschwinden.
  * Neue Option `reset-despawn-timer-on-pickup: true` (Standard: aktiv): Auch bei einer Teil-Aufnahme eines Stacks durch Spieler, Hopper oder Mobs wird der Vanilla-Despawn-Timer des verbleibenden Rest-Stacks zurückgesetzt (bei vollem Inventar/Hopper ohne Entnahme bleibt der Timer unberührt). Items mit `unlimitedLifetime` oder deaktiviertem Aging (`!willAge()`) werden sicher übersprungen.
* **Tests:** JUnit-5-Suite (`CoreLogicTest`) um ItemStacker-Config-Defaults, v1→v2-Migration und `resetDespawnTimer(...)`-Guards erweitert.

---

## Changelog v1.15.0

### 👑 PlayRewards: Wöchentliche Rang-Belohnungen (`rewards/ranks.yml`, direkte LuckPerms-Gruppe ohne Hierarchie)
* **Versionierung:** Plugin auf Version `1.15.0` (`+0.1.0` Minor) angehoben.
* **Separate Rang-Konfiguration (`playrewards/rewards/ranks.yml` & `RankConfig`):**
  * Wöchentliche Rang-Belohnungen werden wie gewohnt in einer eigenen YAML-Datei (`rewards/ranks.yml`) mit `slot`, `luckperms_group`, `name`, `material`, `custom_head_texture`, `lore_preview` und `commands` gepflegt.
* **Exakte LuckPerms-Gruppenprüfung ohne Hierarchie (`LuckPermsHook`):**
  * Prüft ausschließlich die **direkte** Gruppenzugehörigkeit (Primary Group oder direkt zugewiesene, aktive, nicht abgelaufene und kontextgültige `InheritanceNode`). Geerbte Gruppen aus der Rang-Hierarchie schalten bewusst keine anderen Rang-Belohnungen frei.
* **Automatischer wöchentlicher Reset jeden Montag um 00:00 Uhr (`Europe/Berlin`):**
  * Persistiert über `last_rank_week_start` und `claimed_rank_tiers` in `playrewards_player_data` (automatische Spalten-Migration). Funktioniert zuverlässig sowohl für online befindliche Spieler um Montag 00:00 Uhr als auch beim späteren Login nach einem Wochenwechsel oder Server-Neustart.
* **GUI, Join-Reminder, Admin-Command & PlaceholderAPI:**
  * Neues `RankRewardMenu` (erreichbar über Slot 23 im `MainRewardMenu`; Streak auf Slot 21), volle Integration in „Alle Belohnungen abholen" (Slot 13), neuer Join-Reminder (`join_reminder.message_rank`), neuer Admin-Befehl `/playrewards resetrank <spieler>` sowie neue Placeholder `%playrewards_rank_available%` und `%playrewards_next_weekly_reset%`.
* **Tests:** JUnit-5-Suite (`CoreLogicTest`) um direkte LuckPerms-Gruppenprüfung ohne Hierarchie, Montags-00:00-Wochenstart-Berechnung und `ranks.yml`-Parsing erweitert.

---

## Changelog v1.16.0

### 📜 Claims: Vollständiger Trust-/Ban-Verlauf (GUI & Commands) & Konfigurierbare Clan-/Allianz-Trust-Rechte
* **Versionierung:** Plugin auf Version `1.16.0` (`+0.1.0` Minor) angehoben.
* **Granulare Rechte für Clan-Trust & Allianz-Trust (`Claim`, `Database`, `ClaimRepository`, `ClaimManager`, `TrustGui`, `PermissionsGui`):**
  * Clan-Trust und Allianz-Trust besitzen nun eigene persistente Berechtigungsmasken (`clan_perm_mask` & `ally_perm_mask` in `claims_claims`, automatische Spalten-Migration mit Standard `ALL_MASK` für volle Abwärtskompatibilität bestehender Claims; inklusive Erhalt beim Claim-Merge, Claim-Split und Backup-Sync).
  * Im `TrustGui` öffnet ein **Linksklick** auf **Clan-Trust** bzw. **Allianz-Trust** direkt das `PermissionsGui` (`TargetType.CLAN` / `TargetType.ALLY`), in dem alle 14 Claim-Rechte einzeln sowie „Alles aktivieren/deaktivieren" und der **AN/AUS-Schalter** (Slot 20) konfiguriert werden können. Per **Rechtsklick** im `TrustGui` lässt sich Clan-/Allianz-Trust weiterhin schnell ein- und ausschalten.
  * Die Lore von Clan-Trust, Allianz-Trust und getrusteten Spielerköpfen zeigt nun direkt die aktiven Rechte an.
* **Vollständige Zugriffs-Protokollierung & Bestands-Migration (`ClaimManager`, `ClaimRepository`, `ClaimPermission`):**
  * Sämtliche Änderungen an Spieler-Trust (`TRUST_ADD`, `TRUST_REMOVE`, `TRUST_PERMS` mit exaktem `+`/`-`-Rechte-Diff), Truster/Co-Owner (`MANAGER_ADD`, `MANAGER_REMOVE`), Clan-Trust (`CLAN_TRUST`), Allianz-Trust (`ALLY_TRUST`), Besucher-Rechten (`VISITOR_PERMS`), Bans (`BAN_ADD`, `BAN_REMOVE`, `BAN_ALL`) sowie Umbenennungen (`RENAME`) werden nun mit Zeitstempel, ausführendem Spieler und exakten Rechten in `claims_logs` protokolliert.
  * **Einmalige Bestands-Migration (`migrateExistingAccessToLogs`):** Bestehende Claims übernehmen beim ersten Start automatisch alle vorhandenen Trusts, Manager, Clan-/Allianz-Trust-Status, Besucher-Rechte, Bans und Ban-All-Flags idempotent als Ausgangs-Einträge in den Verlauf.
* **Neues Verlaufs-GUI (`ClaimLogGui`) & erweiterte Admin-Befehle (`StaffClaimCommand`):**
  * Neues asynchron geladenes, seitenbasiertes 54-Slot-**`ClaimLogGui`** mit Kategorie-Filter (`Alle Einträge`, `Trust & Rechte`, `Bans`, `Claim-Aktionen`), Zeitstempel (`dd.MM.yyyy HH:mm:ss`), Akteur und sauber umgebrochenen Rechte-Details – direkt erreichbar über den neuen Buch-Button in **`TrustGui`** (Slot 35, vorgefiltert auf Trust & Rechte), **`BanGui`** (Slot 35, vorgefiltert auf Bans) und **`ClaimSettingsGui`** (Slot 15, alle Logs).
  * `/staffclaim trust <spieler> <claimnr> list` zeigt nun zusätzlich die exakten Rechte pro Spieler, Clan-Trust-, Allianz-Trust- & Besucher-Rechte sowie den aktuellen Trust-Verlauf; `/staffclaim ban <spieler> <claimnr> list` zeigt den aktuellen Ban-Verlauf; `/staffclaim loginfo` rendert alle neuen Aktions-Badges farbig.
* **Tests:** JUnit-5-Suite (`CoreLogicTest`) um `ClaimPermission.formatMask`/`formatDiff`, Clan-/Allianz-Rechtemasken, `ClaimLogGui`-Filter-Zyklus und eine reale SQLite-Roundtrip- & Bestands-Migrations-Suite erweitert.
