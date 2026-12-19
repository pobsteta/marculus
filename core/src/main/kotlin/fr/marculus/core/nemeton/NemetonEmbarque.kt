package fr.marculus.core.nemeton

/**
 * Placé dans `:core/nemeton` parce qu'il charge les ressources du paquet (`core/src/main/resources/nemeton/`) que seul
 * `:core` embarque ; l'écran et les exports le lisent par `:core`, sans copie.
 *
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

    /**
     * Le paquet est provisoire tant que son nom de version le dit (décision de Pascal, 2026-12-18). La phrase
     * affichée est une ressource traduite de l'application (`statut_nemeton_provisoire`), qui reçoit [version] :
     * `:core` ne porte aucun texte d'interface traduisible.
     */
    val provisoire: Boolean get() = estProvisoire(version)

    fun estProvisoire(version: String): Boolean = version.contains("provisoire", ignoreCase = true)

    /** Texte de sortie absente : repris par l'écran dans `statut_nemeton_absente` (traduit) ; gardé ici pour les tests. */
    const val TEXTE_SORTIE_ABSENTE = "non fourni par NEMETON pour cette essence"
    const val TEXTE_ESSENCE_INCONNUE = "refus : essence inconnue de NEMETON (%s), aucun calcul"
}
