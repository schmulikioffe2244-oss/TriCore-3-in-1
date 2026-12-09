package com.example.game

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class ObstacleCategory(val title: String) {
    DEFENDER("Verteidiger & Torhüter"),
    MECHANICAL("Mechanik & Fallen"),
    FIELD_ZONE("Spielfeld-Zonen"),
    POWERUP("Power-Ups & Boni"),
    SPECIAL("Spezial & Gimmicks")
}

enum class ElementBehavior {
    STATIC_WALL,
    BOUNCE_BUMPER,
    BREAKABLE_CRATE,
    MOVING_PATROL_H,
    MOVING_PATROL_V,
    CHASER_DEFENDER,
    SPINNING_ROTOR,
    GOALKEEPER,
    TELEPORT_PORTAL,
    ICE_ZONE,
    MUD_ZONE,
    TURBO_STRIP,
    WIND_RIGHT,
    WIND_LEFT,
    WIND_UP,
    MAGNET_PULL,
    REPEL_FIELD,
    BONUS_RING,
    FIRE_SHOT_POWERUP,
    FREEZE_GK_POWERUP,
    GIANT_GOAL_POWERUP,
    MAGNET_DRIBBLE_POWERUP,
    SPEED_POWERUP,
    SHIELD_POWERUP,
    MULTI_SCORE_POWERUP,
    CURVE_BOOST_POWERUP,
    BALL_CANNON,
    BLINK_WALL,
    ONE_WAY_GATE,
    VORTEX_SWIRL,
    SHRINK_GOAL_TRAP,
    COIN_PICKUP,
    EXTRA_TIME_POWERUP
}

enum class ElementShape {
    SHIELD_PERSON,
    KEEPER_GLOVES,
    ROUND_BUMPER,
    RECT_WALL,
    CRATE_BOX,
    ROTOR_BLADE,
    PORTAL_RING,
    ZONE_PATCH,
    WIND_ARROW,
    STAR_POWERUP,
    TARGET_RING,
    CANNON_TURRET,
    COIN_DISC,
    VORTEX_SPIRAL
}

data class GameElementDef(
    val id: Int,
    val name: String,
    val category: ObstacleCategory,
    val behavior: ElementBehavior,
    val shape: ElementShape,
    val colorHex: Long,
    val radius: Float,
    val unlockRound: Int,
    val description: String
)

data class PlacedElement(
    val instanceId: Long,
    val elementId: Int,
    val x: Float,
    val y: Float,
    val rotationDeg: Float = 0f,
    val scale: Float = 1f
)

object ObstacleCatalog {

    val allElements: List<GameElementDef> = buildList {
        var nextId = 1
        fun add(
            name: String,
            cat: ObstacleCategory,
            behavior: ElementBehavior,
            shape: ElementShape,
            color: Long,
            radius: Float = 0.042f,
            unlock: Int = 1,
            desc: String
        ) {
            add(GameElementDef(nextId++, name, cat, behavior, shape, color, radius, unlock, desc))
        }

        // === 1. VERTEIDIGER & TORHÜTER (24 Elemente) ===
        add("Trainings-Dummy", ObstacleCategory.DEFENDER, ElementBehavior.STATIC_WALL, ElementShape.SHIELD_PERSON, 0xFFEF4444, 0.040f, 1, "Steht fest im Weg und blockt Bälle.")
        add("Stand-Verteidiger", ObstacleCategory.DEFENDER, ElementBehavior.STATIC_WALL, ElementShape.SHIELD_PERSON, 0xFFDC2626, 0.043f, 2, "Solider Abwehrspieler vor dem Strafraum.")
        add("Grätscher", ObstacleCategory.DEFENDER, ElementBehavior.MOVING_PATROL_H, ElementShape.SHIELD_PERSON, 0xFFB91C1C, 0.042f, 3, "Rutscht horizontal quer über den Platz.")
        add("Tempo-Verteidiger", ObstacleCategory.DEFENDER, ElementBehavior.MOVING_PATROL_H, ElementShape.SHIELD_PERSON, 0xFFF97316, 0.039f, 5, "Schneller Flügel-Abwehrspieler.")
        add("Zickzack-Läufer", ObstacleCategory.DEFENDER, ElementBehavior.MOVING_PATROL_V, ElementShape.SHIELD_PERSON, 0xFFEA580C, 0.040f, 6, "Läuft hoch und runter durch die Gasse.")
        add("2er-Freistoßmauer", ObstacleCategory.DEFENDER, ElementBehavior.STATIC_WALL, ElementShape.RECT_WALL, 0xFF991B1B, 0.068f, 4, "Breite Abwehrmauer aus zwei Spielern.")
        add("3er-Freistoßmauer", ObstacleCategory.DEFENDER, ElementBehavior.STATIC_WALL, ElementShape.RECT_WALL, 0xFF7F1D1D, 0.088f, 9, "Dichte Dreiermauer – perfekt für Effet-Schüsse.")
        add("Schatten-Decker", ObstacleCategory.DEFENDER, ElementBehavior.CHASER_DEFENDER, ElementShape.SHIELD_PERSON, 0xFFBE123C, 0.040f, 7, "Verfolgt deinen Spieler langsam.")
        add("Sweeper", ObstacleCategory.DEFENDER, ElementBehavior.MOVING_PATROL_H, ElementShape.SHIELD_PERSON, 0xFFE11D48, 0.045f, 8, "Sichert tief vor dem Tor ab.")
        add("Libero", ObstacleCategory.DEFENDER, ElementBehavior.MOVING_PATROL_V, ElementShape.SHIELD_PERSON, 0xFFFB7185, 0.043f, 10, "Rückt mutig ins Mittelfeld vor.")
        add("Flügel-Blocker", ObstacleCategory.DEFENDER, ElementBehavior.MOVING_PATROL_V, ElementShape.SHIELD_PERSON, 0xFFF43F5E, 0.044f, 11, "Sperrt die Außenbahn.")
        add("Pressing-Jäger", ObstacleCategory.DEFENDER, ElementBehavior.CHASER_DEFENDER, ElementShape.SHIELD_PERSON, 0xFF9F1239, 0.038f, 14, "Aggressiver Balljäger mit Tempo.")
        add("Rookie-Torwart", ObstacleCategory.DEFENDER, ElementBehavior.GOALKEEPER, ElementShape.KEEPER_GLOVES, 0xFFF59E0B, 0.042f, 2, "Ruhiger Keeper auf der Torlinie.")
        add("Sprung-Torwart", ObstacleCategory.DEFENDER, ElementBehavior.GOALKEEPER, ElementShape.KEEPER_GLOVES, 0xFFD97706, 0.045f, 5, "Springt flink von Pfosten zu Pfosten.")
        add("Riesen-Torwart", ObstacleCategory.DEFENDER, ElementBehavior.GOALKEEPER, ElementShape.KEEPER_GLOVES, 0xFFB45309, 0.056f, 12, "Große Reichweite zwischen den Pfosten.")
        add("Mini-Flitzer-TW", ObstacleCategory.DEFENDER, ElementBehavior.GOALKEEPER, ElementShape.KEEPER_GLOVES, 0xFFFBBF24, 0.033f, 15, "Sehr klein, aber blitzschnell.")
        add("Reflex-Torwart", ObstacleCategory.DEFENDER, ElementBehavior.GOALKEEPER, ElementShape.KEEPER_GLOVES, 0xFFCA8A04, 0.046f, 18, "Reagiert dynamisch auf deinen Winkel.")
        add("Linien-Patrouille", ObstacleCategory.DEFENDER, ElementBehavior.MOVING_PATROL_H, ElementShape.SHIELD_PERSON, 0xFFDC2626, 0.048f, 16, "Läuft die Strafraumgrenze ab.")
        add("Dreh-Verteidiger", ObstacleCategory.DEFENDER, ElementBehavior.SPINNING_ROTOR, ElementShape.ROTOR_BLADE, 0xFFEF4444, 0.055f, 13, "Wirbelt um die eigene Achse.")
        add("Eck-Wächter", ObstacleCategory.DEFENDER, ElementBehavior.STATIC_WALL, ElementShape.SHIELD_PERSON, 0xFFB91C1C, 0.046f, 17, "Deckt das kurze Eck ab.")
        add("Schuss-Blocker", ObstacleCategory.DEFENDER, ElementBehavior.BOUNCE_BUMPER, ElementShape.SHIELD_PERSON, 0xFFF97316, 0.046f, 19, "Wirft Schüsse hart zurück.")
        add("Abseits-Falle", ObstacleCategory.DEFENDER, ElementBehavior.BLINK_WALL, ElementShape.RECT_WALL, 0xFFFB923C, 0.064f, 21, "Taucht rhythmisch auf und ab.")
        add("Tackle-Bot", ObstacleCategory.DEFENDER, ElementBehavior.CHASER_DEFENDER, ElementShape.SHIELD_PERSON, 0xFF881337, 0.041f, 24, "Mechanischer Abwehr-Droide.")
        add("Boss-Kapitän", ObstacleCategory.DEFENDER, ElementBehavior.GOALKEEPER, ElementShape.KEEPER_GLOVES, 0xFF7C2D12, 0.058f, 28, "Legendärer Endgegner-Keeper.")

        // === 2. MECHANISCHE HINDERNISSE & FALLEN (24 Elemente) ===
        add("Slalom-Hütchen", ObstacleCategory.MECHANICAL, ElementBehavior.STATIC_WALL, ElementShape.ROUND_BUMPER, 0xFFF97316, 0.028f, 1, "Klassisches orangefarbenes Trainingshütchen.")
        add("Trainings-Hürde", ObstacleCategory.MECHANICAL, ElementBehavior.STATIC_WALL, ElementShape.RECT_WALL, 0xFFFB923C, 0.058f, 2, "Flache Barriere – prallt sauber ab.")
        add("Feder-Bumper", ObstacleCategory.MECHANICAL, ElementBehavior.BOUNCE_BUMPER, ElementShape.ROUND_BUMPER, 0xFFEC4899, 0.042f, 3, "Katapultiert den Ball mit Extra-Tempo weg.")
        add("Mega-Pinball-Bumper", ObstacleCategory.MECHANICAL, ElementBehavior.BOUNCE_BUMPER, ElementShape.ROUND_BUMPER, 0xFFD946EF, 0.054f, 8, "Riesiger Flipper-Abpraller für Bandentore.")
        add("2er-Drehkreuz", ObstacleCategory.MECHANICAL, ElementBehavior.SPINNING_ROTOR, ElementShape.ROTOR_BLADE, 0xFF6366F1, 0.060f, 5, "Zwei rotierende Balken im Mittelfeld.")
        add("3er-Rotor", ObstacleCategory.MECHANICAL, ElementBehavior.SPINNING_ROTOR, ElementShape.ROTOR_BLADE, 0xFF4F46E5, 0.064f, 11, "Dreiflügeliges Windrad als Schussblock.")
        add("4er-Mühle", ObstacleCategory.MECHANICAL, ElementBehavior.SPINNING_ROTOR, ElementShape.ROTOR_BLADE, 0xFF4338CA, 0.068f, 17, "Vierarmiges Drehkreuz.")
        add("Schiebe-Wand H", ObstacleCategory.MECHANICAL, ElementBehavior.MOVING_PATROL_H, ElementShape.RECT_WALL, 0xFF64748B, 0.066f, 4, "Bewegt sich stetig nach links und rechts.")
        add("Schiebe-Wand V", ObstacleCategory.MECHANICAL, ElementBehavior.MOVING_PATROL_V, ElementShape.RECT_WALL, 0xFF475569, 0.060f, 7, "Fährt hoch und runter.")
        add("Stahl-Pfosten", ObstacleCategory.MECHANICAL, ElementBehavior.BOUNCE_BUMPER, ElementShape.ROUND_BUMPER, 0xFF94A3B8, 0.032f, 6, "Harter Metallpfosten mit lautem Abprall.")
        add("Gummi-Bande", ObstacleCategory.MECHANICAL, ElementBehavior.BOUNCE_BUMPER, ElementShape.RECT_WALL, 0xFF14B8A6, 0.072f, 9, "Elastische Bande für Trick-Pässe.")
        add("Einbahn-Schranke", ObstacleCategory.MECHANICAL, ElementBehavior.ONE_WAY_GATE, ElementShape.RECT_WALL, 0xFF06B6D4, 0.062f, 13, "Lässt den Ball nach oben durch, blockt zurück.")
        add("Teleporter-Portal A", ObstacleCategory.MECHANICAL, ElementBehavior.TELEPORT_PORTAL, ElementShape.PORTAL_RING, 0xFF8B5CF6, 0.040f, 10, "Beamt den Ball zum nächsten Portal.")
        add("Teleporter-Portal B", ObstacleCategory.MECHANICAL, ElementBehavior.TELEPORT_PORTAL, ElementShape.PORTAL_RING, 0xFFA855F7, 0.040f, 10, "Ziel- oder Rück-Portal auf dem Platz.")
        add("Eis-Platte", ObstacleCategory.MECHANICAL, ElementBehavior.ICE_ZONE, ElementShape.ZONE_PATCH, 0xFF38BDF8, 0.085f, 6, "Spiegelglatt: Ball und Spieler rutschen weiter!")
        add("Matsch-Pfütze", ObstacleCategory.MECHANICAL, ElementBehavior.MUD_ZONE, ElementShape.ZONE_PATCH, 0xFF78350F, 0.082f, 7, "Bremst Spieler und Ball deutlich ab.")
        add("Turbo-Streifen", ObstacleCategory.MECHANICAL, ElementBehavior.TURBO_STRIP, ElementShape.WIND_ARROW, 0xFF22C55E, 0.065f, 4, "Beschleunigt den Ball blitzschnell Richtung Tor!")
        add("Stein-Block", ObstacleCategory.MECHANICAL, ElementBehavior.STATIC_WALL, ElementShape.RECT_WALL, 0xFF57534E, 0.052f, 3, "Massiver Felsblock auf dem Spielfeld.")
        add("Holz-Kiste", ObstacleCategory.MECHANICAL, ElementBehavior.BREAKABLE_CRATE, ElementShape.CRATE_BOX, 0xFFB45309, 0.044f, 4, "Zerbricht bei hartem Schuss oder Feuerschuss!")
        add("Glas-Barriere", ObstacleCategory.MECHANICAL, ElementBehavior.BREAKABLE_CRATE, ElementShape.RECT_WALL, 0xFF7DD3FC, 0.060f, 9, "Zerspringt beim ersten Treffer.")
        add("Katapult-Pad", ObstacleCategory.MECHANICAL, ElementBehavior.BOUNCE_BUMPER, ElementShape.ROUND_BUMPER, 0xFFFB7185, 0.046f, 14, "Schießt den Ball extra hoch wieder weg.")
        add("Magnet-Pol", ObstacleCategory.MECHANICAL, ElementBehavior.MAGNET_PULL, ElementShape.VORTEX_SPIRAL, 0xFF3B82F6, 0.075f, 12, "Zieht den Ball leicht in seine Umlaufbahn.")
        add("Abstoß-Pol", ObstacleCategory.MECHANICAL, ElementBehavior.REPEL_FIELD, ElementShape.VORTEX_SPIRAL, 0xFFF43F5E, 0.075f, 15, "Drückt den Ball aktiv von sich weg.")
        add("Schock-Pylone", ObstacleCategory.MECHANICAL, ElementBehavior.BLINK_WALL, ElementShape.ROUND_BUMPER, 0xFFEAB308, 0.038f, 16, "Aktiviert und deaktiviert sich im Takt.")

        // === 3. SPIELFELD-ZONEN & MODIFIKATOREN (20 Elemente) ===
        add("Rückenwind-Korridor", ObstacleCategory.FIELD_ZONE, ElementBehavior.WIND_UP, ElementShape.WIND_ARROW, 0xFF0EA5E9, 0.085f, 5, "Starker Aufwind schiebt Schüsse ins Tor.")
        add("Seitenwind-Ost", ObstacleCategory.FIELD_ZONE, ElementBehavior.WIND_RIGHT, ElementShape.WIND_ARROW, 0xFF38BDF8, 0.085f, 8, "Lenkt Bälle nach rechts ab.")
        add("Seitenwind-West", ObstacleCategory.FIELD_ZONE, ElementBehavior.WIND_LEFT, ElementShape.WIND_ARROW, 0xFF0284C7, 0.085f, 8, "Lenkt Bälle nach links ab.")
        add("Kurven-Wirbel", ObstacleCategory.FIELD_ZONE, ElementBehavior.VORTEX_SWIRL, ElementShape.VORTEX_SPIRAL, 0xFF7C3AED, 0.080f, 12, "Dreht die Flugbahn des Balls spektakulär ein.")
        add("Eck-Zielscheibe", ObstacleCategory.FIELD_ZONE, ElementBehavior.BONUS_RING, ElementShape.TARGET_RING, 0xFFFACC15, 0.046f, 3, "Durchschießen gibt +8 Technik-Punkte!")
        add("Panna-Tunnel-Tor", ObstacleCategory.FIELD_ZONE, ElementBehavior.BONUS_RING, ElementShape.TARGET_RING, 0xFF10B981, 0.042f, 7, "Präziser Durchschuss gibt Extra-Coins.")
        add("Golden-Goal-Ring", ObstacleCategory.FIELD_ZONE, ElementBehavior.BONUS_RING, ElementShape.TARGET_RING, 0xFFF59E0B, 0.048f, 11, "Goldener Ring für doppelte Treffer-Punkte.")
        add("Schrumpf-Tor-Falle", ObstacleCategory.FIELD_ZONE, ElementBehavior.SHRINK_GOAL_TRAP, ElementShape.ZONE_PATCH, 0xFFEF4444, 0.055f, 16, "Berührung macht das Tor kurz schmaler!")
        add("Rutsch-Regenfeld", ObstacleCategory.FIELD_ZONE, ElementBehavior.ICE_ZONE, ElementShape.ZONE_PATCH, 0xFF60A5FA, 0.092f, 9, "Nasser Rasen lässt Bälle weiter gleiten.")
        add("Tiefschnee-Zone", ObstacleCategory.FIELD_ZONE, ElementBehavior.MUD_ZONE, ElementShape.ZONE_PATCH, 0xFFCBD5E1, 0.086f, 13, "Bremst alle Bewegungen im Feld.")
        add("Sprint-Bahn", ObstacleCategory.FIELD_ZONE, ElementBehavior.TURBO_STRIP, ElementShape.WIND_ARROW, 0xFF4ADE80, 0.072f, 6, "Gibt dem Ball extra Schub nach vorn.")
        add("Nebel-Tarnzone", ObstacleCategory.FIELD_ZONE, ElementBehavior.MUD_ZONE, ElementShape.ZONE_PATCH, 0xFF94A3B8, 0.088f, 18, "Dichte Nebelbank bremst den Spielfluss.")
        add("Flutlicht-Spot", ObstacleCategory.FIELD_ZONE, ElementBehavior.TURBO_STRIP, ElementShape.ZONE_PATCH, 0xFFFEF08A, 0.070f, 10, "Heller Lichtkegel stärkt deinen Schuss.")
        add("Latten-Challenge", ObstacleCategory.FIELD_ZONE, ElementBehavior.BONUS_RING, ElementShape.TARGET_RING, 0xFFFB923C, 0.040f, 14, "Knapp unter der Latte für Style-Punkte.")
        add("Gravitations-Loch", ObstacleCategory.FIELD_ZONE, ElementBehavior.MAGNET_PULL, ElementShape.VORTEX_SPIRAL, 0xFF312E81, 0.078f, 20, "Starke Anziehungskraft in der Mitte.")
        add("Anti-Gravitations-Feld", ObstacleCategory.FIELD_ZONE, ElementBehavior.REPEL_FIELD, ElementShape.VORTEX_SPIRAL, 0xFFBE185D, 0.078f, 22, "Schleudert Bälle im Bogen herum.")
        add("Bande-Links-Boost", ObstacleCategory.FIELD_ZONE, ElementBehavior.WIND_RIGHT, ElementShape.WIND_ARROW, 0xFF2DD4BF, 0.076f, 15, "Drückt den Ball zurück ins Zentrum.")
        add("Bande-Rechts-Boost", ObstacleCategory.FIELD_ZONE, ElementBehavior.WIND_LEFT, ElementShape.WIND_ARROW, 0xFF14B8A6, 0.076f, 15, "Lenkt Flanken scharf zur Mitte.")
        add("Zeit-Stopp-Feld", ObstacleCategory.FIELD_ZONE, ElementBehavior.FREEZE_GK_POWERUP, ElementShape.ZONE_PATCH, 0xFF67E8F9, 0.056f, 17, "Friert Gegner im Strafraum kurz ein.")
        add("Sturm-Böe", ObstacleCategory.FIELD_ZONE, ElementBehavior.VORTEX_SWIRL, ElementShape.VORTEX_SPIRAL, 0xFF0369A1, 0.084f, 23, "Kräftiger Wirbelwind vor dem Strafraum.")

        // === 4. POWER-UPS & BONI (20 Elemente) ===
        add("Feuer-Schuss", ObstacleCategory.POWERUP, ElementBehavior.FIRE_SHOT_POWERUP, ElementShape.STAR_POWERUP, 0xFFEF4444, 0.036f, 3, "Nächster Schuss durchschlägt Kisten & Mauern!")
        add("Eis-Schuss", ObstacleCategory.POWERUP, ElementBehavior.FREEZE_GK_POWERUP, ElementShape.STAR_POWERUP, 0xFF38BDF8, 0.036f, 4, "Friert Torwart und Verteidiger 4s ein.")
        add("Blitz-Sprint", ObstacleCategory.POWERUP, ElementBehavior.SPEED_POWERUP, ElementShape.STAR_POWERUP, 0xFFFACC15, 0.036f, 2, "Macht deinen Spieler 5s ultraschnell.")
        add("Riesen-Tor-Boost", ObstacleCategory.POWERUP, ElementBehavior.GIANT_GOAL_POWERUP, ElementShape.STAR_POWERUP, 0xFF22C55E, 0.038f, 5, "Verbreitert das gegnerische Tor deutlich!")
        add("Magnet-Schuh", ObstacleCategory.POWERUP, ElementBehavior.MAGNET_DRIBBLE_POWERUP, ElementShape.STAR_POWERUP, 0xFF8B5CF6, 0.036f, 6, "Der Ball klebt sauber an deinem Fuß.")
        add("Schild-Aura", ObstacleCategory.POWERUP, ElementBehavior.SHIELD_POWERUP, ElementShape.STAR_POWERUP, 0xFF3B82F6, 0.036f, 5, "Schützt einmal vor jedem Verteidiger-Tackle.")
        add("Kurven-Meister", ObstacleCategory.POWERUP, ElementBehavior.CURVE_BOOST_POWERUP, ElementShape.STAR_POWERUP, 0xFFEC4899, 0.036f, 7, "Maximaler Effet und extra Zielhilfe.")
        add("Goldener Stern", ObstacleCategory.POWERUP, ElementBehavior.MULTI_SCORE_POWERUP, ElementShape.STAR_POWERUP, 0xFFF59E0B, 0.038f, 4, "Gibt +50% Bonus-Punkte beim Tor!")
        add("Münz-Schatz", ObstacleCategory.POWERUP, ElementBehavior.COIN_PICKUP, ElementShape.COIN_DISC, 0xFFEAB308, 0.032f, 2, "Sofort +5 Bonus-Coins einsammeln.")
        add("Silber-Münze", ObstacleCategory.POWERUP, ElementBehavior.COIN_PICKUP, ElementShape.COIN_DISC, 0xFFCBD5E1, 0.030f, 1, "Sofort +3 Coins für Upgrades.")
        add("Extra-Zeit-Uhr", ObstacleCategory.POWERUP, ElementBehavior.EXTRA_TIME_POWERUP, ElementShape.STAR_POWERUP, 0xFF06B6D4, 0.036f, 6, "Schenkt +10 Sekunden Matchzeit.")
        add("Super-Kraft-Trank", ObstacleCategory.POWERUP, ElementBehavior.FIRE_SHOT_POWERUP, ElementShape.STAR_POWERUP, 0xFFDC2626, 0.037f, 9, "Maximale Schusskraft für deinen Abschluss.")
        add("Phantom-Dribbling", ObstacleCategory.POWERUP, ElementBehavior.SPEED_POWERUP, ElementShape.STAR_POWERUP, 0xFFA855F7, 0.036f, 12, "Gleite blitzschnell durch enge Lücken.")
        add("Glücks-Klee", ObstacleCategory.POWERUP, ElementBehavior.MULTI_SCORE_POWERUP, ElementShape.STAR_POWERUP, 0xFF16A34A, 0.035f, 8, "Erhöht deine Punktzahl und Coins.")
        add("Ziel-Laser", ObstacleCategory.POWERUP, ElementBehavior.CURVE_BOOST_POWERUP, ElementShape.STAR_POWERUP, 0xFFF43F5E, 0.035f, 10, "Präzisere Schussbahn auf weite Distanz.")
        add("Tor-Magnet", ObstacleCategory.POWERUP, ElementBehavior.GIANT_GOAL_POWERUP, ElementShape.STAR_POWERUP, 0xFF10B981, 0.037f, 13, "Macht das Ziel riesig.")
        add("Titan-Schutz", ObstacleCategory.POWERUP, ElementBehavior.SHIELD_POWERUP, ElementShape.STAR_POWERUP, 0xFF1D4ED8, 0.037f, 14, "Unaufhaltsam gegen Tacklings.")
        add("Frost-Welle", ObstacleCategory.POWERUP, ElementBehavior.FREEZE_GK_POWERUP, ElementShape.STAR_POWERUP, 0xFF0EA5E9, 0.037f, 15, "Lähmt die komplette Abwehr kurz.")
        add("Diamant-Münze", ObstacleCategory.POWERUP, ElementBehavior.COIN_PICKUP, ElementShape.COIN_DISC, 0xFF38BDF8, 0.033f, 11, "Wertvolle Münze für schnelle Upgrades.")
        add("Kombo-Multiplikator", ObstacleCategory.POWERUP, ElementBehavior.MULTI_SCORE_POWERUP, ElementShape.STAR_POWERUP, 0xFFD946EF, 0.036f, 16, "Multipliziert deinen Stil-Bonus.")

        // === 5. SPEZIAL & GIMMICKS (20 Elemente) ===
        add("Eck-Kanone", ObstacleCategory.SPECIAL, ElementBehavior.BALL_CANNON, ElementShape.CANNON_TURRET, 0xFF334155, 0.044f, 10, "Feuert periodisch Stör-Impulse über den Platz.")
        add("Doppel-Kanone", ObstacleCategory.SPECIAL, ElementBehavior.BALL_CANNON, ElementShape.CANNON_TURRET, 0xFF1E293B, 0.048f, 18, "Starke Ballkanone im Strafraum.")
        add("Ziel-Ring Alpha", ObstacleCategory.SPECIAL, ElementBehavior.BONUS_RING, ElementShape.TARGET_RING, 0xFF38BDF8, 0.044f, 5, "Trickshot-Ring für Extra-Punkte.")
        add("Ziel-Ring Omega", ObstacleCategory.SPECIAL, ElementBehavior.BONUS_RING, ElementShape.TARGET_RING, 0xFFF472B6, 0.044f, 14, "Schwieriger Ring nahe dem Tor.")
        add("Bananen-Flanke", ObstacleCategory.SPECIAL, ElementBehavior.VORTEX_SWIRL, ElementShape.VORTEX_SPIRAL, 0xFFFACC15, 0.075f, 11, "Erzeugt eine klassische Bananen-Flugbahn.")
        add("Steilpass-Booster", ObstacleCategory.SPECIAL, ElementBehavior.TURBO_STRIP, ElementShape.WIND_ARROW, 0xFF34D399, 0.068f, 7, "Katapultiert Pässe durch die Lücke.")
        add("Banden-Trampolin", ObstacleCategory.SPECIAL, ElementBehavior.BOUNCE_BUMPER, ElementShape.RECT_WALL, 0xFFF43F5E, 0.068f, 9, "Perfekt für einen +5 Punkte Banden-Trick!")
        add("Unsichtbare Mauer", ObstacleCategory.SPECIAL, ElementBehavior.BLINK_WALL, ElementShape.RECT_WALL, 0xFF94A3B8, 0.060f, 16, "Blinkt geisterhaft auf und blockt Schüsse.")
        add("Sprungschanze", ObstacleCategory.SPECIAL, ElementBehavior.TURBO_STRIP, ElementShape.WIND_ARROW, 0xFFFB923C, 0.064f, 12, "Beschleunigt über Hindernisse hinweg.")
        add("Elfmeter-Wächter", ObstacleCategory.SPECIAL, ElementBehavior.GOALKEEPER, ElementShape.KEEPER_GLOVES, 0xFFEA580C, 0.048f, 13, "Reaktionsschneller Spezial-Torwart.")
        add("Konter-Blocker", ObstacleCategory.SPECIAL, ElementBehavior.MOVING_PATROL_H, ElementShape.SHIELD_PERSON, 0xFFBE123C, 0.044f, 14, "Stoppt schnelle Konterläufe.")
        add("Sturm-Kiste", ObstacleCategory.SPECIAL, ElementBehavior.BREAKABLE_CRATE, ElementShape.CRATE_BOX, 0xFF92400E, 0.046f, 8, "Versteckt wertvolle Bahn zum Tor.")
        add("Schatz-Kiste", ObstacleCategory.SPECIAL, ElementBehavior.BREAKABLE_CRATE, ElementShape.CRATE_BOX, 0xFFD97706, 0.046f, 10, "Zerschießen für Bonus-Coins!")
        add("Schleuder-Stern", ObstacleCategory.SPECIAL, ElementBehavior.BOUNCE_BUMPER, ElementShape.ROUND_BUMPER, 0xFFA855F7, 0.044f, 15, "Dreht den Ball hart in neue Winkel.")
        add("Tor-Schild", ObstacleCategory.SPECIAL, ElementBehavior.BLINK_WALL, ElementShape.RECT_WALL, 0xFF0284C7, 0.068f, 19, "Schützt das Tor im 2-Sekunden-Takt.")
        add("Freistoß-Dummy-Pro", ObstacleCategory.SPECIAL, ElementBehavior.STATIC_WALL, ElementShape.SHIELD_PERSON, 0xFF475569, 0.046f, 17, "Großer Profi-Dummy mit breiter Schulter.")
        add("Pressing-Zwilling", ObstacleCategory.SPECIAL, ElementBehavior.CHASER_DEFENDER, ElementShape.SHIELD_PERSON, 0xFFE11D48, 0.039f, 20, "Zweiter schneller Verfolger.")
        add("Gold-Katapult", ObstacleCategory.SPECIAL, ElementBehavior.BOUNCE_BUMPER, ElementShape.ROUND_BUMPER, 0xFFF59E0B, 0.045f, 21, "Goldener Abpraller mit hohem Rückstoß.")
        add("Zeitsprung-Portal", ObstacleCategory.SPECIAL, ElementBehavior.TELEPORT_PORTAL, ElementShape.PORTAL_RING, 0xFF06B6D4, 0.042f, 22, "Beamt den Ball in den gegnerischen Strafraum.")
        add("Meister-Finale-Totem", ObstacleCategory.SPECIAL, ElementBehavior.SPINNING_ROTOR, ElementShape.ROTOR_BLADE, 0xFFDC2626, 0.068f, 25, "Rotierendes Endboss-Hindernis vor dem Tor.")
    }

    private val byId = allElements.associateBy { it.id }

    fun getById(id: Int): GameElementDef = byId[id] ?: allElements.first()

    fun encodePlaced(list: List<PlacedElement>): String {
        val arr = JSONArray()
        for (item in list) {
            val obj = JSONObject()
            obj.put("instanceId", item.instanceId)
            obj.put("elementId", item.elementId)
            obj.put("x", item.x.toDouble())
            obj.put("y", item.y.toDouble())
            obj.put("rotationDeg", item.rotationDeg.toDouble())
            obj.put("scale", item.scale.toDouble())
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodePlaced(json: String): List<PlacedElement> {
        if (json.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        PlacedElement(
                            instanceId = obj.optLong("instanceId", i + 1L),
                            elementId = obj.optInt("elementId", 1),
                            x = obj.optDouble("x", 0.5).toFloat().coerceIn(0.08f, 0.92f),
                            y = obj.optDouble("y", 0.5).toFloat().coerceIn(0.12f, 0.72f),
                            rotationDeg = obj.optDouble("rotationDeg", 0.0).toFloat(),
                            scale = obj.optDouble("scale", 1.0).toFloat().coerceIn(0.6f, 1.6f)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

data class GeneratedMatchLayout(
    val title: String,
    val subtitle: String,
    val goalOffsetX: Float,
    val goalWidthFraction: Float,
    val elements: List<PlacedElement>,
    val difficultyMultiplier: Float
)

object RandomLevelGenerator {

    private enum class ArenaArchetype(val label: String) {
        OPEN_PITCH("Freier Anstoß"),
        SLALOM_GAUNTLET("Slalom-Gasse"),
        PINBALL_BUMPERS("Flipper-Bande"),
        FORTRESS_WALL("Freistoß-Festung"),
        ICE_WIND_VALLEY("Eis & Wind-Sturm"),
        PORTAL_ARENA("Portal-Labyrinth"),
        ROTOR_FACTORY("Rotor-Werkstatt"),
        CHAOS_MIX("108er Meister-Mix")
    }

    fun generate(gamesPlayed: Int, seedOffset: Long = System.nanoTime()): GeneratedMatchLayout {
        val rng = Random(seedOffset + gamesPlayed * 7919L)

        if (gamesPlayed == 0) {
            return GeneratedMatchLayout(
                title = "Spiel 1: Anstoß!",
                subtitle = "Ganz leicht zum Start – dribbel hoch und schieß ins Tor!",
                goalOffsetX = 0.5f,
                goalWidthFraction = 0.42f,
                elements = emptyList(),
                difficultyMultiplier = 1.0f
            )
        }

        if (gamesPlayed == 1) {
            return GeneratedMatchLayout(
                title = "Spiel 2: Erster Keeper",
                subtitle = "Ein Torwart und ein Trainings-Hütchen warten auf dich.",
                goalOffsetX = 0.5f,
                goalWidthFraction = 0.38f,
                elements = listOf(
                    PlacedElement(1L, 13, 0.5f, 0.12f),
                    PlacedElement(2L, 25, 0.5f, 0.46f)
                ),
                difficultyMultiplier = 1.15f
            )
        }

        val unlockedPool = ObstacleCatalog.allElements.filter {
            it.unlockRound <= (gamesPlayed + 2)
        }

        val archetype = when {
            gamesPlayed < 4 -> ArenaArchetype.SLALOM_GAUNTLET
            gamesPlayed < 7 -> listOf(ArenaArchetype.SLALOM_GAUNTLET, ArenaArchetype.PINBALL_BUMPERS).random(rng)
            else -> ArenaArchetype.entries.filter { it != ArenaArchetype.OPEN_PITCH }.random(rng)
        }

        val count = (3 + gamesPlayed / 2).coerceAtMost(14)
        val goalWidth = (0.38f - gamesPlayed * 0.004f).coerceIn(0.24f, 0.38f)
        val goalOffset = if (gamesPlayed >= 6) rng.nextDouble(0.32, 0.68).toFloat() else 0.5f

        val placed = mutableListOf<PlacedElement>()
        var instanceCounter = 1L

        val keepers = unlockedPool.filter { it.behavior == ElementBehavior.GOALKEEPER }
        if (keepers.isNotEmpty()) {
            val keeper = keepers.random(rng)
            placed.add(PlacedElement(instanceCounter++, keeper.id, goalOffset, 0.115f))
        }

        val candidates = when (archetype) {
            ArenaArchetype.SLALOM_GAUNTLET -> unlockedPool.filter {
                it.category == ObstacleCategory.DEFENDER || it.behavior == ElementBehavior.STATIC_WALL || it.behavior == ElementBehavior.BONUS_RING
            }
            ArenaArchetype.PINBALL_BUMPERS -> unlockedPool.filter {
                it.behavior == ElementBehavior.BOUNCE_BUMPER || it.behavior == ElementBehavior.BREAKABLE_CRATE || it.category == ObstacleCategory.POWERUP
            }
            ArenaArchetype.FORTRESS_WALL -> unlockedPool.filter {
                it.behavior in setOf(ElementBehavior.STATIC_WALL, ElementBehavior.BREAKABLE_CRATE, ElementBehavior.BLINK_WALL, ElementBehavior.ONE_WAY_GATE, ElementBehavior.FIRE_SHOT_POWERUP)
            }
            ArenaArchetype.ICE_WIND_VALLEY -> unlockedPool.filter {
                it.behavior in setOf(ElementBehavior.ICE_ZONE, ElementBehavior.MUD_ZONE, ElementBehavior.WIND_LEFT, ElementBehavior.WIND_RIGHT, ElementBehavior.WIND_UP, ElementBehavior.VORTEX_SWIRL, ElementBehavior.TURBO_STRIP)
            }
            ArenaArchetype.PORTAL_ARENA -> unlockedPool.filter {
                it.behavior == ElementBehavior.TELEPORT_PORTAL || it.category == ObstacleCategory.POWERUP || it.category == ObstacleCategory.SPECIAL
            }
            ArenaArchetype.ROTOR_FACTORY -> unlockedPool.filter {
                it.behavior in setOf(ElementBehavior.SPINNING_ROTOR, ElementBehavior.MOVING_PATROL_H, ElementBehavior.MOVING_PATROL_V, ElementBehavior.BALL_CANNON)
            }
            else -> unlockedPool
        }.ifEmpty { unlockedPool }

        if (archetype == ArenaArchetype.PORTAL_ARENA) {
            placed.add(PlacedElement(instanceCounter++, 37, rng.nextDouble(0.20, 0.42).toFloat(), 0.56f))
            placed.add(PlacedElement(instanceCounter++, 38, rng.nextDouble(0.58, 0.80).toFloat(), 0.28f))
        }

        val formation = rng.nextInt(4)
        for (i in 0 until count) {
            val def = if (i % 4 == 3 && unlockedPool.any { it.category == ObstacleCategory.POWERUP }) {
                unlockedPool.filter { it.category == ObstacleCategory.POWERUP }.random(rng)
            } else {
                candidates.random(rng)
            }

            var x: Float
            var y: Float
            when (formation) {
                0 -> {
                    val row = i / 2
                    val tY = (0.24f + row * 0.085f).coerceAtMost(0.68f)
                    val tX = if (i % 2 == 0) rng.nextDouble(0.18, 0.46).toFloat() else rng.nextDouble(0.54, 0.82).toFloat()
                    x = tX
                    y = tY
                }
                1 -> {
                    val angle = PI * (0.15 + 0.70 * (i.toFloat() / count.coerceAtLeast(1)))
                    val rad = 0.25f + (i % 3) * 0.11f
                    x = (0.5f + cos(angle).toFloat() * rad).coerceIn(0.14f, 0.86f)
                    y = (0.22f + sin(angle).toFloat() * rad * 0.85f).coerceIn(0.18f, 0.68f)
                }
                2 -> {
                    x = listOf(0.20f, 0.50f, 0.80f)[i % 3] + rng.nextDouble(-0.06, 0.06).toFloat()
                    y = (0.24f + (i / 3) * 0.13f).coerceIn(0.20f, 0.68f)
                }
                else -> {
                    x = rng.nextDouble(0.15, 0.85).toFloat()
                    y = rng.nextDouble(0.20, 0.68).toFloat()
                }
            }

            var tries = 0
            while (tries < 6 && placed.any { (it.x - x) * (it.x - x) + (it.y - y) * (it.y - y) < 0.014f }) {
                x = rng.nextDouble(0.14, 0.86).toFloat()
                y = rng.nextDouble(0.20, 0.68).toFloat()
                tries++
            }

            placed.add(
                PlacedElement(
                    instanceId = instanceCounter++,
                    elementId = def.id,
                    x = x,
                    y = y,
                    rotationDeg = if (def.shape == ElementShape.RECT_WALL) rng.nextInt(-20, 21).toFloat() else 0f
                )
            )
        }

        return GeneratedMatchLayout(
            title = "Runde ${gamesPlayed + 1}: ${archetype.label}",
            subtitle = "${placed.size} Elemente aktiv · Pool: ${unlockedPool.size}/108",
            goalOffsetX = goalOffset,
            goalWidthFraction = goalWidth,
            elements = placed,
            difficultyMultiplier = (1.0f + gamesPlayed * 0.08f).coerceAtMost(3.5f)
        )
    }
}
