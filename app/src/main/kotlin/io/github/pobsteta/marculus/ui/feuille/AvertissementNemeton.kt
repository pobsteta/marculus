package io.github.pobsteta.marculus.ui.feuille

import android.content.Context
import android.widget.Toast
import fr.marculus.core.Cubage
import fr.marculus.core.model.Contexte

/**
 * Avertissement NEMETON non bloquant (décision 4 du 2026-12-18), dit tel que le paquet l'écrit. Un seul point d'entrée
 * pour tous les chemins de saisie d'une hauteur : dictée, bouton H, saisie libre, modification depuis l'historique.
 * Rien tant que la hauteur manque (décision du 2026-12-19) ; la règle est [Cubage.avertissementNemeton].
 */
internal fun avertirNemeton(context: Context, contexte: Contexte?, essence: String, classe: Int, hauteurTexte: String?) {
    val texte = contexte?.let { Cubage.avertissementNemeton(it, essence, classe, hauteurTexte) } ?: return
    Toast.makeText(context, texte, Toast.LENGTH_LONG).show()
}
