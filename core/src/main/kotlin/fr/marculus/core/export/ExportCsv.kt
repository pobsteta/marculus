package fr.marculus.core.export

import fr.marculus.core.AffouageLots
import fr.marculus.core.Cubage
import fr.marculus.core.JournalNet
import fr.marculus.core.TotauxMartelage
import fr.marculus.core.VolumesMartelage
import fr.marculus.core.model.CompteurCle
import fr.marculus.core.model.Contexte
import fr.marculus.core.model.TarifEssence
import fr.marculus.core.model.Tige
import java.time.Instant
import java.time.ZoneOffset
import java.util.Locale

/**
 * Génère le CSV d'un contexte (totaux + journal des tiges). Logique pure, testable en JVM.
 *
 * **Format 2** (`FormatCsv;2`) : réimportable par Nemeton comme un `.marsync`. Il ajoute, sans
 * rien déplacer, les clés d'appariement (id du contexte, uuid des tiges), le statut, la date de
 * martelage et les horodatages `modifie`. Les lecteurs du format 1 lisent toujours les mêmes
 * lignes aux mêmes places.
 *
 * **Format 3** (`FormatCsv;3`) : ajoute les volumes calculés sur le téléphone ([VolumesMartelage]) —
 * tarif et totaux nets en en-tête, cinq colonnes unitaires en fin de journal.
 *
 * **Format 4** (`FormatCsv;4`) : affouage — `Affouage` et `VolumeMaxLotM3` en en-tête (après
 * `Increment`, les quinze premières lignes ne bougent pas) et colonne `Lot` en fin de journal
 * (vide hors affouage). `Journal;COMPLET` ou `Journal;NET` : en NET, le journal ne porte que les
 * tiges à comptabiliser ([JournalNet]) — ni les annulations, ni les tiges qu'elles retirent.
 * Les totaux et les volumes d'en-tête sont les mêmes dans les deux cas : ils sont déjà nets.
 *
 * **Format 5** (`FormatCsv;5`) : houppier — en en-tête, après `VolumeMaxLotM3` :
 * `VolumeHouppierTotalM3`, `PartHouppier` (`essence=part`, séparées par `|`, parts en fraction) et
 * `AffouageLotTotalM3` (net). En fin de journal, `AffouageLotM3` ([AffouageLots.volumes], unitaire,
 * vide hors affouage). En Schaeffer, `VolumeHouppierM3` vient de la part de houppier de l'essence.
 *
 * **Format 6** (`FormatCsv;6`) : tarif par essence — en en-tête, après `AffouageLotTotalM3` :
 * `TarifsEssence` (`essence=TARIF:numéro`, séparées par `|`) et `SteresParM3`. `Tarif` et
 * `TarifNumero` restent le tarif par défaut (essences sans tarif propre) ; la colonne `Cubage`
 * du journal donne, tige par tige, le tarif réellement appliqué.
 *
 * **Format 7** (`FormatCsv;7`) : tarifs IFN par sylvoécorégion — en en-tête, après `SteresParM3` :
 * `CommuneInsee`, `Ser` et `MillesimeTarifs` (vides si non renseignés). Le journal ne change pas :
 * le numéro de l'essence de chaque tige est déjà dans `Cubage`.
 *
 * **Format 8** (`FormatCsv;8`) : parties comptées au lot d'affouage (mission 026) — en en-tête,
 * après `MillesimeTarifs` : `PartsLot` (`essence=tige:1,houppier:0`, séparées par `|`, toutes les
 * essences du contexte ; 1 = cochée). `AffouageLotTotalM3` et la colonne `AffouageLotM3` gardent
 * leur place mais comptent désormais les parties cochées (tige et houppier par défaut) ; jusqu'au
 * format 7, le houppier seul quand l'essence en avait un.
 */
object ExportCsv {
    private const val SEP = ";"

    /**
     * Version du format, lue par Nemeton : son absence désigne le format 1, non réimportable.
     *
     * Format 10 (mission 283) : tarif NEMETON. Colonnes **ajoutées en fin de ligne** du journal, après `VolumeAerienTotalM3`
     * (28 colonnes) : `VersionNemeton` (version du paquet, sur chaque ligne cubée par NEMETON), `EssenceNemeton` (essence
     * utilisée après repli), `NiveauRepliNemeton` (`essence`, `genre`, `classe`), `Motif` (texte de refus du paquet) et
     * `AlerteNemeton` (« hors domaine… » et incohérence déclarée). Une tige refusée, ou dont la hauteur est à saisir, a ses
     * volumes et `AffouageLotM3` VIDES (jamais 0) ; une sortie absente du paquet est vide aussi, jamais reconstruite.
     * Un lecteur du format 9 lit les 23 premières colonnes inchangées.
     *
     * Format 11 (mission 284) : trois sorties NEMETON par arbre, **ajoutées en fin de ligne** après `AlerteNemeton`
     * (31 colonnes) : `MenuBoisM3` (m³), `BiomasseAerienneT` (t), `CarboneAerienT` (t). Vides quand le paquet ne fournit pas
     * la sortie (Autres_feuillus : ni biomasse ni carbone), pour une tige refusée ou sans hauteur, et pour une tige hors
     * NEMETON ; jamais 0, jamais reconstruites. Un lecteur du format 10 lit les 28 premières colonnes inchangées.
     */
    const val FORMAT = 11

    fun contexteCsv(contexte: Contexte, journal: List<Tige>, net: Boolean = false): String {
        val sb = StringBuilder()
        sb.appendLine("Contexte${SEP}${champ(contexte.nom)}")
        sb.appendLine("FormatCsv${SEP}$FORMAT")
        sb.appendLine("ContexteId${SEP}${champ(contexte.id)}")
        sb.appendLine("Statut${SEP}${contexte.statut.name}")
        // Date civile, calculée en UTC comme dans le .marsync (minuit UTC).
        sb.appendLine("DateMartelage${SEP}${contexte.dateMartelage?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() } ?: ""}")
        sb.appendLine("Modifie${SEP}${contexte.modifie}")
        // Format 3 : tarif et totaux nets, tels que l'écran Statut les affiche.
        val totauxVolumes = VolumesMartelage.totaux(contexte, journal)
        sb.appendLine("Tarif${SEP}${contexte.tarif.name}")
        sb.appendLine("TarifNumero${SEP}${TarifEssence(contexte.tarif, contexte.tarifNumero).normalise().numero}")
        sb.appendLine("CoefficientForme${SEP}${contexte.coefficientForme}")
        sb.appendLine("VolumeTigeTotalM3${SEP}${decimal(totauxVolumes.volumeTigeM3, DECIMALES_TOTAL)}")
        // Format 9 : « VolumeTotalM3 » devient VolumeBoisFortTotalM3 (tige + houppier, découpe 7 cm) ; voir [LectureVolumes].
        sb.appendLine("VolumeBoisFortTotalM3${SEP}${decimal(totauxVolumes.volumeBoisFortTotalM3, DECIMALES_TOTAL)}")
        sb.appendLine("SurfaceTerriereTotaleM2${SEP}${decimal(totauxVolumes.surfaceTerriereM2, DECIMALES_TOTAL)}")
        sb.appendLine("NbTigesNonCubees${SEP}${totauxVolumes.nbTigesNonCubees}")
        sb.appendLine("Mode${SEP}${contexte.mode}")
        sb.appendLine("Increment${SEP}${contexte.increment}")
        // Format 4 : affouage, après les quinze premières lignes.
        sb.appendLine("Affouage${SEP}${contexte.affouage}")
        sb.appendLine("VolumeMaxLotM3${SEP}${contexte.volumeMaxLotM3}")
        // Format 5 : houppier, avant la ligne Journal.
        sb.appendLine("VolumeHouppierTotalM3${SEP}${decimal(totauxVolumes.volumeHouppierM3, DECIMALES_TOTAL)}")
        sb.appendLine("PartHouppier${SEP}${champ(partsHouppier(contexte))}")
        val bilanLots = if (contexte.affouage) AffouageLots.bilan(contexte, journal) else emptyList()
        sb.appendLine("AffouageLotTotalM3${SEP}${decimal(bilanLots.sumOf { it.volumeM3 }, DECIMALES_TOTAL)}")
        // Format 6 : tarif par essence et conversion en stères.
        sb.appendLine("TarifsEssence${SEP}${champ(tarifsEssence(contexte))}")
        sb.appendLine("SteresParM3${SEP}${contexte.steresParM3}")
        // Format 7 : commune, SER et millésime des tarifs IFN proposés.
        sb.appendLine("CommuneInsee${SEP}${champ(contexte.communeInsee.orEmpty())}")
        sb.appendLine("Ser${SEP}${champ(contexte.ser.orEmpty())}")
        sb.appendLine("MillesimeTarifs${SEP}${champ(contexte.millesimeTarifs.orEmpty())}")
        // Format 8 : parties comptées au lot d'affouage, par essence.
        sb.appendLine("PartsLot${SEP}${champ(partsLot(contexte))}")
        // Format 9 : volume aérien total (EMERGE, et NEMETON depuis le format 10) ; vide si aucune essence n'est en EMERGE ni NEMETON.
        sb.appendLine("VolumeAerienTotalM3${SEP}${if (Cubage.aEmerge(contexte) || Cubage.aNemeton(contexte)) decimal(totauxVolumes.volumeAerienTotalM3, DECIMALES_TOTAL) else ""}")
        // Contexte mixte : le volume aérien total ne somme que les tiges cubées par EMERGE ou NEMETON ; leur nombre est donné ici
        // (les autres tiges ont une cellule vide dans le journal). Vide si aucune essence n'est en EMERGE.
        sb.appendLine("NbTigesVolumeAerien${SEP}${if (Cubage.aEmerge(contexte) || Cubage.aNemeton(contexte)) totauxVolumes.nbTigesAerien.toString() else ""}")
        sb.appendLine("Journal${SEP}${if (net) "NET" else "COMPLET"}")
        contexte.commentaire?.let { sb.appendLine("Commentaire${SEP}${champ(it)}") }
        sb.appendLine()

        sb.appendLine("TOTAUX")
        sb.appendLine(listOf("Essence", "Classe", "Total").joinToString(SEP))
        val totaux = TotauxMartelage(journal).totaux()
        contexte.essencesNoms.forEach { e ->
            contexte.axe.classes().forEach { c ->
                val t = totaux[CompteurCle(e, c)] ?: 0
                if (t != 0) sb.appendLine(listOf(champ(e), c.toString(), t.toString()).joinToString(SEP))
            }
        }
        sb.appendLine()

        sb.appendLine("JOURNAL")
        sb.appendLine(
            listOf(
                "Horodatage", "Essence", "Classe", "Action", "Quantite",
                "Hauteur", "QualiteArbre", "Latitude", "Longitude", "Operateur",
                "QualiteFix", "Precision_m",
                // Format 2 : ajoutées en fin de ligne, les douze premières colonnes ne bougent pas.
                "Uuid", "Parcelle", "Modifie",
                // Format 3 : valeurs unitaires (une tige), après les quinze colonnes du format 2.
                "VolumeTigeM3", "VolumeHouppierM3", "VolumeBoisFortTotalM3", "SurfaceTerriereM2", "Cubage",
                // Format 4 : lot d'affouage figé au martelage.
                "Lot",
                // Format 5 : volume unitaire compté au lot d'affouage.
                "AffouageLotM3",
                // Format 9 : volume aérien total unitaire (EMERGE seulement, vide sinon).
                "VolumeAerienTotalM3",
                // Format 10 (mission 283) : tarif NEMETON ; version du paquet, essence utilisée, niveau de repli, motif du refus.
                "VersionNemeton", "EssenceNemeton", "NiveauRepliNemeton", "Motif", "AlerteNemeton",
                // Format 11 (mission 284) : sorties par arbre (menu bois m³, biomasse aérienne t, carbone aérien t).
                "MenuBoisM3", "BiomasseAerienneT", "CarboneAerienT",
            ).joinToString(SEP),
        )
        (if (net) JournalNet.tiges(journal) else journal).sortedBy { it.horodatage }.forEach { t ->
            val c = VolumesMartelage.cubage(contexte, t)
            val a = if (contexte.affouage) AffouageLots.volumes(contexte, t) else null
            val nem = c.nemeton
            // NEMETON : refus, hauteur à saisir ou sortie absente (incohérence du paquet) = cellule VIDE, jamais 0 ni
            // une valeur reconstruite (décisions 1 et 4 du 2026-12-18, 2026-12-19).
            fun vol(v: Double, vide: Boolean): String = if (vide) "" else decimal(v, DECIMALES_UNITAIRE)
            sb.appendLine(
                listOf(
                    Instant.ofEpochMilli(t.horodatage).toString(),
                    t.essence,
                    t.classe.toString(),
                    t.action.name,
                    t.quantite.toString(),
                    t.hauteurTexte ?: "",
                    t.qualiteArbre ?: "",
                    t.position?.latitude?.toString() ?: "",
                    t.position?.longitude?.toString() ?: "",
                    t.operateur ?: "",
                    t.qualiteFix?.libelle ?: "",
                    t.precisionM?.toString() ?: "",
                    t.uuid,
                    t.parcelle ?: "",
                    t.modifie.toString(),
                    vol(c.volumeTigeM3, c.tigeVide),
                    vol(c.volumeHouppierM3, c.houppierVide),
                    vol(c.volumeBoisFortTotalM3, c.boisFortTotalVide),
                    decimal(c.surfaceTerriereM2, DECIMALES_UNITAIRE),
                    c.cubage,
                    t.lot?.toString() ?: "",
                    a?.let { vol(it.lotM3, it.vide) } ?: "",
                    if (c.cubage == VolumesMartelage.Methode.EMERGE || (nem != null && c.aerien && !c.aerienVide)) decimal(c.volumeAerienTotalM3, DECIMALES_UNITAIRE) else "",
                    nem?.version ?: "", nem?.essence ?: "", nem?.niveauRepli ?: "", nem?.refus ?: "", c.alerteNemeton ?: "",
                    c.menuBoisM3?.let { decimal(it, DECIMALES_UNITAIRE) } ?: "",
                    c.biomasseAerienneT?.let { decimal(it, DECIMALES_UNITAIRE) } ?: "",
                    c.carboneAerienT?.let { decimal(it, DECIMALES_UNITAIRE) } ?: "",
                ).joinToString(SEP) { champ(it) },
            )
        }
        return sb.toString()
    }

    /** Tarif de chaque essence, dans l'ordre du contexte : `Chêne=SCHAEFFER_RAPIDE:9|Hêtre=EMERGE:0`. */
    private fun tarifsEssence(contexte: Contexte): String =
        (contexte.essencesNoms + contexte.tarifsEssence.keys.sorted()).distinct()
            .joinToString("|") { e -> Cubage.tarifDe(contexte, e).normalise().let { "$e=${it.tarif.name}:${it.numero}" } }

    /**
     * Parties comptées au lot, toutes les essences du contexte puis les réglages hors contexte triés :
     * `Chêne=tige:1,houppier:1|Hêtre=tige:0,houppier:1`.
     */
    private fun partsLot(contexte: Contexte): String =
        (contexte.essencesNoms + contexte.partsLot.keys.sorted()).distinct()
            .joinToString("|") { e ->
                contexte.partsLotDe(e).let { "$e=tige:${if (it.tige) 1 else 0},houppier:${if (it.houppier) 1 else 0}" }
            }

    /** Parts de houppier non nulles, dans l'ordre des essences du contexte : `Chêne=0.3|Hêtre=0.25`. */
    private fun partsHouppier(contexte: Contexte): String {
        val ordre = contexte.essencesNoms + contexte.partHouppier.keys.sorted()
        return ordre.distinct()
            .mapNotNull { e -> contexte.partHouppier[e]?.takeIf { it > 0.0 }?.let { "$e=$it" } }
            .joinToString("|")
    }

    /** Un petit bois dépasse rarement 0,05 m³ : six décimales gardent trois chiffres significatifs. */
    private const val DECIMALES_UNITAIRE = 6
    private const val DECIMALES_TOTAL = 4

    /** Décimal à point, quelle que soit la langue du téléphone. */
    private fun decimal(v: Double, decimales: Int): String = String.format(Locale.ROOT, "%.${decimales}f", v)

    /** Échappe un champ CSV (guillemets si séparateur, guillemet ou saut de ligne). */
    private fun champ(valeur: String): String =
        if (valeur.contains(SEP) || valeur.contains("\"") || valeur.contains("\n")) {
            "\"" + valeur.replace("\"", "\"\"") + "\""
        } else {
            valeur
        }
}
