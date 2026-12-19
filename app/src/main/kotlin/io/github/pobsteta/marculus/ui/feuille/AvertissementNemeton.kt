package io.github.pobsteta.marculus.ui.feuille

import android.content.Context
import android.widget.Toast
import fr.marculus.core.Cubage
import fr.marculus.core.MotifVocalNemeton
import fr.marculus.core.model.Contexte
import io.github.pobsteta.marculus.R

/**
 * Avertissement NEMETON non bloquant (décision 4 du 2026-12-18), dit tel que le paquet l'écrit. Un seul point d'entrée
 * pour tous les chemins de saisie d'une hauteur : dictée, bouton H, saisie libre, modification depuis l'historique.
 * Rien tant que la hauteur manque (décision du 2026-12-19) ; la règle est [Cubage.avertissementNemeton].
 */
internal fun avertirNemeton(context: Context, contexte: Contexte?, essence: String, classe: Int, hauteurTexte: String?) {
    val texte = contexte?.let { Cubage.avertissementNemeton(it, essence, classe, hauteurTexte) } ?: return
    Toast.makeText(context, texte, Toast.LENGTH_LONG).show()
}

/** Phrase courte dite à voix haute pour chaque motif (dans la langue de l'interface), `null` s'il n'y a rien à dire. */
internal fun phraseVocaleNemeton(context: Context, contexte: Contexte?, essence: String, classe: Int, hauteurTexte: String?): String? {
    val motifs = contexte?.let { Cubage.motifsVocauxNemeton(it, essence, classe, hauteurTexte) }.orEmpty()
    if (motifs.isEmpty()) return null
    return motifs.joinToString(", ") { context.getString(idPhraseVocale(it)) }
}

internal fun idPhraseVocale(motif: MotifVocalNemeton): Int = when (motif) {
    MotifVocalNemeton.REFUS_HAUTEUR -> R.string.voix_nemeton_refus_hauteur
    MotifVocalNemeton.REFUS_DIAMETRE -> R.string.voix_nemeton_refus_diametre
    MotifVocalNemeton.REFUS_ESSENCE -> R.string.voix_nemeton_refus_essence
    MotifVocalNemeton.HORS_DOMAINE -> R.string.voix_nemeton_hors_domaine
    MotifVocalNemeton.INCOHERENCE -> R.string.voix_nemeton_incoherence
}
