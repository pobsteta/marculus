package fr.marculus.core.nemeton

/**
 * Paquet NEMETON embarqué (`core/src/main/resources/nemeton/`, mission 283), chargé une fois.
 * La version vient du manifeste du paquet, jamais d'un texte écrit ici.
 */
object NemetonEmbarque {
    val tarif: TarifNemeton by lazy {
        fun lire(nom: String): String =
            NemetonEmbarque::class.java.getResourceAsStream("/nemeton/$nom")?.use { String(it.readBytes(), Charsets.UTF_8) }
                ?: throw IllegalStateException("ressource NEMETON absente : $nom")
        PaquetNemeton.charger(
            lire("constantes.csv"), lire("datapackage.json"), lire("ifn_vers_tarif.csv"),
            lire("correspondance_marculus_ifn.csv"),
        )
    }

    /** Version du paquet (ex. `0.5.1-provisoire`). */
    val version: String get() = tarif.version

    /** Le paquet est provisoire tant que son nom de version le dit (décision de Pascal, 2026-12-18). */
    val provisoire: Boolean get() = version.contains("provisoire", ignoreCase = true)

    /** Ligne de l'écran Statut sous les volumes NEMETON ; `null` quand le paquet n'est plus provisoire. */
    val mentionProvisoire: String? get() =
        if (provisoire) "Tarif NEMETON $version : valeurs non validées sur le terrain" else null

    const val TEXTE_SORTIE_ABSENTE = "non fourni par NEMETON pour cette essence"
    const val TEXTE_ESSENCE_INCONNUE = "refus : essence inconnue de NEMETON (%s), aucun calcul"
}
