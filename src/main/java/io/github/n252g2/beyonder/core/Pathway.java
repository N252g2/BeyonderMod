package io.github.n252g2.beyonder.core;

import java.util.Arrays;
import java.util.List;
import net.minecraft.network.chat.Component;

/**
 * The pathways of the Beyonder world. Each lists the English names of its Sequences from 9 (the
 * first potion) down to 0; the names shown in game come from the lang file
 * ({@code pathway.beyonder.<id>.<sequence>}), with these as the fallback.
 *
 * <p>Adding a pathway: add a constant here, its lang lines, its potions and formulas, and a
 * powers class beside {@link io.github.n252g2.beyonder.pathway.seer.SeerPathway}. See
 * docs/ARCHITECTURE.md.
 */
public enum Pathway {
    NONE("none", 0xA0A4AC, List.of(), Pathway.MORTAL, Pathway.MORTAL),
    SEER("seer", 0x8FA8FF, List.of("Seer", "Clown", "Magician", "Faceless", "Marionettist", "Bizarro Sorcerer",
            "Scholar of Yore", "Miracle Invoker", "Attendant of Mysteries", "Fool"), 7, 9),
    APPRENTICE("apprentice", 0x6FE0E8, List.of("Apprentice", "Trickmaster", "Astrologer", "Scribe", "Traveler",
            "Secrets Sorcerer", "Wanderer", "Planeswalker", "Key of Stars", "Door"), 8, 9),
    MARAUDER("marauder", 0xA59BC2, List.of("Marauder", "Swindler", "Cryptologist", "Prometheus", "Dream Stealer",
            "Parasite", "Mentor of Deceit", "Trojan Horse of Destiny", "Worm of Time", "Error"), 8, 8),
    SPECTATOR("spectator", 0xE58FD0, List.of("Spectator", "Telepathist", "Psychiatrist", "Hypnotist", "Dreamwalker",
            "Manipulator", "Dream Weaver", "Discerner", "Author", "Visionary"), 8, 9),
    BARD("bard", 0xFFD24A, List.of("Bard", "Light Suppliant", "Solar High Priest", "Notary", "Priest of Light",
            "Unshadowed", "Justice Mentor", "Lightseeker", "White Angel", "Sun"), 8, 8),
    SAILOR("sailor", 0x2F7FC8, List.of("Sailor", "Folk of Rage", "Seafarer", "Wind-blessed", "Ocean Songster",
            "Cataclysmic Interrer", "Sea King", "Calamity", "Thunder God", "Tyrant"), 8, 7),
    READER("reader", 0xEDE8D6, List.of("Reader", "Student of Ratiocination", "Detective", "Polymath",
            "Mysticism Magister", "Prophet", "Cognizer", "Wisdom Angel", "Omniscient Eye", "White Tower"), 8, 8),
    SECRETS_SUPPLIANT("secrets_suppliant", 0xA2445E, List.of("Secrets Suppliant", "Listener", "Shadow Ascetic",
            "Rose Bishop", "Shepherd", "Black Knight", "Trinity Templar", "Profane Presbyter", "Dark Angel", "Hanged Man"), 8, 9),
    SLEEPLESS("sleepless", 0x5A5FC8, List.of("Sleepless", "Midnight Poet", "Nightmare", "Soul Assurer", "Spirit Warlock",
            "Nightwatcher", "Horror Bishop", "Servant of Concealment", "Knight of Misfortune", "Darkness"), 8, 8),
    CORPSE_COLLECTOR("corpse_collector", 0xB4C7C2, List.of("Corpse Collector", "Gravedigger", "Spirit Medium",
            "Spirit Guide", "Gatekeeper", "Undying", "Ferryman", "Death Consul", "Pale Emperor", "Death"), 8, 9),
    WARRIOR("warrior", 0xD98E3F, List.of("Warrior", "Pugilist", "Weapon Master", "Dawn Paladin", "Guardian",
            "Demon Hunter", "Silver Knight", "Glory", "Hand of God", "Twilight Giant"), 8, 7),
    ASSASSIN("assassin", 0xC44FA0, List.of("Assassin", "Instigator", "Witch", "Pleasure", "Affliction", "Despair",
            "Unaging", "Catastrophe", "Apocalypse", "Primordial Demoness"), 8, 8),
    HUNTER("hunter", 0xE5532E, List.of("Hunter", "Provoker", "Pyromaniac", "Conspirer", "Reaper",
            "Iron-blooded Knight", "War Bishop", "Weather Warlock", "Conqueror", "Red Priest"), 8, 8),
    MYSTERY_PRYER("mystery_pryer", 0x9468D6, List.of("Mystery Pryer", "Melee Scholar", "Warlock", "Scrolls Professor",
            "Constellations Master", "Mysticologist", "Clairvoyant", "Sage", "Knowledge Emperor", "Hermit"), 8, 9),
    SAVANT("savant", 0x4CB8A0, List.of("Savant", "Archaeologist", "Appraiser", "Artisan", "Astronomer", "Alchemist",
            "Arcane Scholar", "Knowledge Magister", "Illuminator", "Paragon"), 8, 7),
    MONSTER("monster", 0x9BD64C, List.of("Monster", "Robot", "Lucky One", "Calamity Priest", "Winner",
            "Misfortune Mage", "Chaoswalker", "Soothsayer", "Snake of Mercury", "Wheel of Fortune"), 8, 8),
    PLANTER("planter", 0x4FA846, List.of("Planter", "Doctor", "Harvest Priest", "Biologist", "Druid",
            "Classical Alchemist", "Pallbearer", "Desolate Matriarch", "Naturewalker", "Mother"), 8, 8),
    APOTHECARY("apothecary", 0xE07A9A, List.of("Apothecary", "Beast Tamer", "Vampire", "Potions Professor",
            "Scarlet Scholar", "Shaman King", "High Summoner", "Life-Giver", "Beauty Goddess", "Moon"), 8, 8),
    CRIMINAL("criminal", 0xB3262E, List.of("Criminal", "Unwinged Angel", "Serial Killer", "Devil", "Desire Apostle",
            "Demon", "Blatherer", "Bloody Archduke", "Filthy Monarch", "Abyss"), 8, 8),
    PRISONER("prisoner", 0xA86A4A, List.of("Prisoner", "Lunatic", "Werewolf", "Zombie", "Wraith", "Puppet",
            "Disciple of Silence", "Ancient Bane", "Abomination", "Chained"), 8, 8),
    LAWYER("lawyer", 0xB8A26A, List.of("Lawyer", "Barbarian", "Briber", "Baron of Corruption", "Mentor of Disorder",
            "Earl of the Fallen", "Frenzied Mage", "Duke of Entropy", "Prince of Abolition", "Black Emperor"), 8, 8),
    ARBITER("arbiter", 0x5FB0E8, List.of("Arbiter", "Sheriff", "Interrogator", "Judge", "Disciplinary Paladin",
            "Imperative Mage", "Chaos Hunter", "Balancer", "Hand of Order", "Justiciar"), 8, 8);

    /** Sequence value meaning "not a Beyonder". */
    public static final int MORTAL = 10;

    private final String id;
    private final int color;
    private final List<String> sequenceNames; // index 0 = Sequence 9
    private final int lowestImplemented;
    private final int spiritVisionFrom;

    Pathway(String id, int color, List<String> sequenceNames, int lowestImplemented, int spiritVisionFrom) {
        this.id = id;
        this.color = color;
        this.sequenceNames = sequenceNames;
        this.lowestImplemented = lowestImplemented;
        this.spiritVisionFrom = spiritVisionFrom;
    }

    public String id() {
        return id;
    }

    /** The pathway's colour (RGB), for anything that tells pathways apart at a glance. */
    public int color() {
        return color;
    }

    /** True when at least its first potion exists, so players can walk it. */
    public boolean playable() {
        return lowestImplemented <= 9;
    }

    /** The lowest Sequence (most advanced) that has a potion in the game so far. */
    public int lowestImplemented() {
        return lowestImplemented;
    }

    /** Whether a Beyonder of this pathway at this Sequence can open their Spirit Vision. */
    public boolean hasSpiritVision(int sequence) {
        return this != NONE && sequence <= spiritVisionFrom;
    }

    /** The English name of a Sequence, or "Mortal". For logs and fallbacks; players see {@link #sequenceName}. */
    public String sequenceNameEnglish(int sequence) {
        int index = 9 - sequence;
        return index >= 0 && index < sequenceNames.size() ? sequenceNames.get(index) : "Mortal";
    }

    /** The name of a Sequence of this pathway, as the player's language has it. */
    public Component sequenceName(int sequence) {
        if (sequence >= MORTAL || this == NONE) {
            return Component.translatable("pathway.beyonder.mortal");
        }
        return Component.translatableWithFallback("pathway.beyonder." + id + "." + sequence, sequenceNameEnglish(sequence));
    }

    /** The pathway's own name: that of its first Sequence ("the Seer pathway"). */
    public Component displayName() {
        return sequenceName(9);
    }

    /** How to digest a Sequence's potion by acting, shown when it is reached (empty if none written yet). */
    public Component actingHint(int sequence) {
        return Component.translatableWithFallback("acting.beyonder." + id + "." + sequence, "");
    }

    public static Pathway byId(String id) {
        for (Pathway p : values()) {
            if (p.id.equals(id)) {
                return p;
            }
        }
        return NONE;
    }

    /** The ids of the pathways players can be set to (for commands), plus "none". */
    public static List<String> playableIds() {
        return Arrays.stream(values()).filter(p -> p == NONE || p.playable()).map(Pathway::id).toList();
    }
}
