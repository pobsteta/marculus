package io.github.pobsteta.marculus.ui.statut

import io.github.pobsteta.marculus.ExportFichier
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import io.github.pobsteta.marculus.ui.feuille.avertirNemeton
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.marculus.core.AffouageLots
import fr.nemeton.terrain.geo.AttributionSpatiale
import fr.marculus.core.Cubage
import fr.marculus.core.nemeton.NemetonEmbarque
import fr.marculus.core.nemeton.TarifNemeton
import fr.marculus.core.Steres
import fr.marculus.core.VolumesMartelage
import fr.marculus.core.export.ExportBilanLots
import fr.marculus.core.CsvFoncier
import fr.marculus.core.ParParcelle
import fr.marculus.core.ParcelleFonciere
import fr.marculus.core.model.ActionTige
import fr.marculus.core.model.CategorieBois
import fr.marculus.core.model.SeuilsCategories
import fr.marculus.core.model.CompteurCle
import fr.marculus.core.model.Contexte
import fr.marculus.core.model.Tige
import io.github.pobsteta.marculus.R
import io.github.pobsteta.marculus.ui.BandeauCompact
import io.github.pobsteta.marculus.data.GpkgRepository
import io.github.pobsteta.marculus.data.MartelageRepository
import io.github.pobsteta.marculus.data.ParcelleGpkg
import io.github.pobsteta.marculus.ui.tige.SaisieTigeDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatutHistoriqueScreen(
    repository: MartelageRepository,
    gpkgRepository: GpkgRepository,
    contexteId: String,
    seuils: SeuilsCategories,
    qualitesArbre: List<String>,
    onRetour: () -> Unit,
) {
    val contexte by produceState<Contexte?>(initialValue = null, contexteId) {
        value = repository.contexte(contexteId)
    }
    val totaux by repository.totaux(contexteId).collectAsStateWithLifecycle(emptyMap())
    val journal by repository.journal(contexteId).collectAsStateWithLifecycle(emptyList())
    val parcelles by produceState(initialValue = emptyList<ParcelleGpkg>(), contexte) {
        value = contexte?.cheminGpkg?.let { withContext(Dispatchers.IO) { gpkgRepository.parcellesDetail(it) } } ?: emptyList()
    }
    var onglet by rememberSaveable { mutableIntStateOf(0) }
    var tigeEnEdition by remember { mutableStateOf<Tige?>(null) }
    val scopeStatut = rememberCoroutineScope()
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    fun exporterFoncier() {
        val ctx = contexte ?: return
        val csv = CsvFoncier.construire(ctx, journal, { t ->
            parcelles.firstOrNull { p -> t.position?.let { AttributionSpatiale.contient(p.anneaux, it) } == true }
                ?.let { ParcelleFonciere(it.id, it.proprietaire, it.foret, it.commune, it.parcelleNom, it.surfaceHa) }
        }, locale)
        scopeStatut.launch {
            val emplacement = ExportFichier.enregistrer(context, "${ctx.nom} - foncier.csv", "text/csv") {
                it.write("﻿".toByteArray(Charsets.UTF_8))
                it.write(csv.toByteArray(Charsets.UTF_8))
            }
            ExportFichier.annoncer(context, emplacement)
        }
    }

    // Affouage : bilan par lot, le tableau de l'onglet « Par lot ».
    fun exporterLots() {
        val ctx = contexte ?: return
        val csv = ExportBilanLots.csv(ctx, journal, locale)
        scopeStatut.launch {
            val emplacement = ExportFichier.enregistrer(context, "${ctx.nom} - lots.csv", "text/csv") {
                it.write("\uFEFF".toByteArray(Charsets.UTF_8))
                it.write(csv.toByteArray(Charsets.UTF_8))
            }
            ExportFichier.annoncer(context, emplacement)
        }
    }

    Scaffold(
        topBar = {
            BandeauCompact(
                titre = contexte?.nom ?: stringResource(R.string.statut_titre_fallback),
                navigationIcon = {
                    IconButton(onClick = onRetour) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.statut_retour_cd))
                    }
                },
                actions = {
                    TextButton(onClick = { exporterFoncier() }) {
                        Text(stringResource(R.string.statut_export_csv), color = MaterialTheme.colorScheme.onPrimary)
                    }
                },
            )
        },
    ) { padding ->
        val ctx = contexte
        if (ctx == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }
        Column(Modifier.padding(padding).fillMaxSize()) {
            // Identifiants d'onglet stables ; « Par lot » n'existe que pour un contexte d'affouage.
            val onglets = listOfNotNull(
                ONGLET_STATUT to R.string.statut_onglet_statut,
                (ONGLET_LOTS to R.string.statut_onglet_lots).takeIf { ctx.affouage },
                ONGLET_PARCELLES to R.string.statut_onglet_par_parcelle,
                ONGLET_HISTORIQUE to R.string.statut_onglet_historique,
            )
            val ongletActif = onglet.takeIf { id -> onglets.any { it.first == id } } ?: ONGLET_STATUT
            TabRow(selectedTabIndex = onglets.indexOfFirst { it.first == ongletActif }) {
                onglets.forEach { (id, libelle) ->
                    Tab(selected = ongletActif == id, onClick = { onglet = id }) { LibelleOnglet(stringResource(libelle)) }
                }
            }
            when (ongletActif) {
                ONGLET_STATUT -> OngletStatut(ctx, totaux, journal, seuils)
                ONGLET_LOTS -> OngletLots(ctx, journal, onExporter = { exporterLots() })
                ONGLET_PARCELLES -> OngletParcelles(ctx, journal, parcelles)
                else -> OngletHistorique(ctx, journal, onEdit = { tigeEnEdition = it })
            }
        }
    }

    tigeEnEdition?.let { t ->
        SaisieTigeDialog(
            edition = true,
            essencesContexte = contexte?.essences?.map { it.nom } ?: emptyList(),
            qualites = qualitesArbre,
            axe = contexte?.axe,
            actionInitiale = t.action,
            essenceInitiale = t.essence,
            classeInitiale = t.classe.toString(),
            quantiteInitiale = t.quantite.toString(),
            hauteurInitiale = t.hauteurTexte ?: "",
            qualiteInitiale = t.qualiteArbre ?: "",
            onAnnuler = { tigeEnEdition = null },
            onValider = { action, essence, classe, quantite, hauteur, qualite ->
                scopeStatut.launch {
                    repository.modifierTige(t.uuid, t.contexteId, essence, classe, action, quantite, hauteur, qualite)
                    if (action == ActionTige.PLUS) avertirNemeton(context, contexte, essence, classe, hauteur)
                }
                tigeEnEdition = null
            },
        )
    }
}

@Composable
private fun OngletStatut(contexte: Contexte, totaux: Map<CompteurCle, Int>, journal: List<Tige>, seuils: SeuilsCategories) {
    val couleurs = contexte.essences.associate { it.nom to it.couleurFondArgb }
    // Total par essence (donut/récap) : union des essences paramétrées et de celles du journal
    // (saisies libres hors matrice), sommées sur toutes leurs classes.
    val ordreEssences = (contexte.essencesNoms + totaux.keys.map { it.essence }).distinct()
    val parEssence = ordreEssences.map { nom ->
        nom to totaux.entries.filter { it.key.essence == nom }.sumOf { it.value }
    }
    val total = parEssence.sumOf { it.second }
    val classes = contexte.axe.classes()
    // Couleur d'une classe : celle de sa catégorie (PB/BM/GB/TGB, seuils du référentiel), à peine
    // nuancée d'une classe à l'autre — la catégorie se lit d'abord, la classe ensuite.
    val couleurClasse: (Int) -> Color = { classe ->
        val cat = seuils.categorie(classe, contexte.mode)
        val membres = classes.filter { seuils.categorie(it, contexte.mode) == cat }
        val f = if (membres.size > 1) membres.indexOf(classe).coerceAtLeast(0).toFloat() / (membres.size - 1) else 0f
        gradientCategorie(cat, f)
    }
    val maxEssence = parEssence.maxOfOrNull { it.second } ?: 0
    val locale = LocalConfiguration.current.locales[0]
    // Houppier : modèle EMERGE, ou part de houppier en Schaeffer.
    val avecHouppier = Cubage.aHouppier(contexte)
    // Même calcul que les exports (.marsync, CSV) : une annulation retire la dernière tige de sa
    // case, avec son volume — elle est saisie sans hauteur et ne retirerait rien en EMERGE.
    val volumes = VolumesMartelage.totaux(contexte, journal)
    val volTige = volumes.volumeTigeM3
    val volHoup = volumes.volumeHouppierM3
    val volBoisFort = volumes.volumeBoisFortTotalM3
    val volAerien = volumes.volumeAerienTotalM3
    val surfaceTotale = volumes.surfaceTerriereM2

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (total > 0) {
            item {
                Text(
                    stringResource(R.string.statut_surface_terriere_total, String.format(locale, "%.2f", surfaceTotale)),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        if (Cubage.aTarif(contexte) && total > 0 && !Cubage.masqueVolumesGeneraux(contexte)) {
            item {
                Column {
                    Text(
                        stringResource(R.string.statut_volume_total, volumeTexte(volTige, contexte, locale)),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    if (avecHouppier) {
                        Text(
                            stringResource(R.string.statut_volume_houppier, volumeTexte(volHoup, contexte, locale)),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            stringResource(R.string.statut_volume_bois_fort_total, volumeTexte(volBoisFort, contexte, locale)),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    // Volume aérien total : seulement quand une essence est cubée par le modèle EMERGE.
                    if (Cubage.aEmerge(contexte)) {
                        Text(
                            stringResource(R.string.statut_volume_aerien, volumeTexte(volAerien, contexte, locale)),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        // Contexte mixte : l'aérien total ne somme que les tiges EMERGE, on le dit.
                        if (volumes.nbTigesAerien < volumes.nbTiges) {
                            Text(
                                pluralStringResource(R.plurals.statut_volume_aerien_couverture, volumes.nbTigesAerien, volumes.nbTigesAerien, volumes.nbTiges),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline,
                            )
                        }
                    }
                }
            }
        }
        if (Cubage.aNemeton(contexte) && total > 0) {
            item { BlocNemeton(volumes, contexte, locale) }
        }
        if (volumes.motifsSansVolume.isNotEmpty()) {
            item { BlocSansVolume(volumes) }
        }
        item {
            if (total == 0) {
                Text(stringResource(R.string.statut_aucune_tige), style = MaterialTheme.typography.bodyMedium)
            } else {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(contentAlignment = Alignment.Center) {
                        Donut(parEssence.filter { it.second > 0 }, couleurs, total)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$total", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                            Text(stringResource(R.string.statut_tiges), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
        item {
            // Récap par essence.
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                parEssence.forEach { (nom, n) ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.size(14.dp).background(Color(couleurs[nom] ?: 0xFF888888.toInt())))
                        Text(nom, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Text("$n", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        if (total > 0) {
            item { HorizontalDivider() }
            item { Text(stringResource(R.string.statut_detail_par_classe), style = MaterialTheme.typography.titleSmall) }
            item {
                LegendeCategories(
                    categories = classes.map { seuils.categorie(it, contexte.mode) }.distinct(),
                    seuils = seuils,
                    locale = locale,
                )
            }
            items(contexte.essencesNoms) { essence ->
                BarreEmpilee(
                    essence = essence,
                    classesAvecTotal = classes.map { c -> c to (totaux[CompteurCle(essence, c)] ?: 0) },
                    couleurParClasse = couleurClasse,
                    maxEssence = maxEssence,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
private const val ONGLET_STATUT = 0
private const val ONGLET_PARCELLES = 1
private const val ONGLET_HISTORIQUE = 2
private const val ONGLET_LOTS = 3

/**
 * Affouage : tiges et volume compté de chaque lot, nets des annulations. Tige et houppier ont leur
 * colonne dès qu'un houppier compte (EMERGE ou part de houppier saisie).
 */
@Composable
private fun OngletLots(contexte: Contexte, journal: List<Tige>, onExporter: () -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val bilan = AffouageLots.bilan(contexte, journal)
    fun m3(v: Double) = String.format(locale, "%.2f", v)
    val stActif = Steres.actif(contexte)
    fun st(v: Double) = String.format(locale, "%.2f", Steres.deM3(v, contexte))
    // Cellule de volume : m³ en haut, stères dessous (portrait : deux lignes plutôt qu'une colonne de plus).
    @Composable
    fun Cellule(v: Double, modifier: Modifier, gras: Boolean = false) {
        val poids = if (gras) FontWeight.Bold else null
        Column(modifier) {
            Text(m3(v), fontWeight = poids)
            if (stActif) {
                Text(
                    stringResource(R.string.statut_lots_cellule_st, st(v)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = poids,
                )
            }
        }
    }
    val detail = bilan.any { it.volumeHouppierM3 > 0.0 }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Text(
                stringResource(R.string.statut_lots_volume_max, volumeTexte(contexte.volumeMaxLotM3, contexte, locale)),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (bilan.isEmpty()) {
            item { Text(stringResource(R.string.statut_lots_aucun), style = MaterialTheme.typography.bodyMedium) }
            return@LazyColumn
        }
        item {
            Row(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.statut_lots_col_lot), Modifier.weight(POIDS_LOT), fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.statut_lots_col_tiges), Modifier.weight(1f), fontWeight = FontWeight.Bold)
                if (detail) {
                    Text(stringResource(if (stActif) R.string.statut_lots_col_tige_st else R.string.statut_lots_col_tige), Modifier.weight(1f), fontWeight = FontWeight.Bold)
                    Text(stringResource(if (stActif) R.string.statut_lots_col_houppier_st else R.string.statut_lots_col_houppier), Modifier.weight(POIDS_HOUPPIER), fontWeight = FontWeight.Bold)
                }
                Text(stringResource(if (stActif) R.string.statut_lots_col_volume_st else R.string.statut_lots_col_volume), Modifier.weight(1f), fontWeight = FontWeight.Bold)
            }
            HorizontalDivider()
        }
        items(bilan) { b ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(POIDS_LOT)) {
                    Text(
                        b.lot?.let { stringResource(R.string.statut_lots_lot, it) } ?: stringResource(R.string.statut_lots_sans_lot),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    if (b.lot != null) {
                        Text(
                            stringResource(if (b.complet) R.string.statut_lots_complet else R.string.statut_lots_en_cours),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (b.complet) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(b.nbTiges.toString(), Modifier.weight(1f))
                if (detail) {
                    Cellule(b.volumeTigeM3, Modifier.weight(1f))
                    Cellule(b.volumeHouppierM3, Modifier.weight(POIDS_HOUPPIER))
                }
                Cellule(b.volumeM3, Modifier.weight(1f))
            }
        }
        item {
            HorizontalDivider()
            Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                Text(stringResource(R.string.statut_lots_total), Modifier.weight(POIDS_LOT), fontWeight = FontWeight.Bold)
                Text(bilan.sumOf { it.nbTiges }.toString(), Modifier.weight(1f), fontWeight = FontWeight.Bold)
                if (detail) {
                    Cellule(bilan.sumOf { it.volumeTigeM3 }, Modifier.weight(1f), gras = true)
                    Cellule(bilan.sumOf { it.volumeHouppierM3 }, Modifier.weight(POIDS_HOUPPIER), gras = true)
                }
                Cellule(bilan.sumOf { it.volumeM3 }, Modifier.weight(1f), gras = true)
            }
        }
        item {
            OutlinedButton(onClick = onExporter, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Text(stringResource(R.string.statut_lots_exporter))
            }
        }
    }
}

@Composable
private fun OngletParcelles(contexte: Contexte, journal: List<Tige>, parcelles: List<ParcelleGpkg>) {
    val strHorsParcelle = stringResource(R.string.statut_hors_parcelle)
    val strSansProprietaire = stringResource(R.string.statut_sans_proprietaire)
    val strParcelle = stringResource(R.string.statut_parcelle_prefix)
    val couleurs = contexte.essences.associate { it.nom to it.couleurFondArgb }
    // Tiges nettes (annulations retirées, règle de Statut), rattachées par point-dans-polygone.
    fun parcelleDe(t: Tige): ParcelleGpkg? =
        parcelles.firstOrNull { AttributionSpatiale.contient(it.anneaux, t.position!!) }
    val repartition = remember(journal, parcelles) { ParParcelle.repartir(journal) { parcelleDe(it)?.id?.toString() } }
    val sansPosition = repartition.sansPosition

    fun essencesAvecVolume(tiges: List<Tige>): List<StatEssence> {
        val avecTarif = Cubage.aTarif(contexte)
        val noms = (contexte.essencesNoms + tiges.map { it.essence }).distinct()
        return noms.mapNotNull { nom ->
            val lot = tiges.filter { it.essence == nom }
            val n = lot.sumOf { it.quantite }
            if (n > 0) {
                val g = lot.sumOf { Cubage.surfaceTerriereUnitaire(contexte, it.classe) * it.quantite }
                val v = if (avecTarif) {
                    lot.sumOf { Cubage.volumeUnitaireTige(contexte, it.essence, it.classe, it.hauteurTexte) * it.quantite }
                } else {
                    null
                }
                StatEssence(nom, n, g, v)
            } else {
                null
            }
        }
    }

    // Rattachement point-dans-polygone, puis regroupement Propriétaire → Forêt → Parcelle.
    val locale = LocalConfiguration.current.locales[0]
    val rattachees = repartition.parcelles.flatMap { (cle, tiges) ->
        val pcl = cle?.let { c -> parcelles.firstOrNull { it.id.toString() == c } }
        tiges.map { it to pcl }
    }
    fun total(l: List<Pair<Tige, ParcelleGpkg?>>) = l.sumOf { it.first.quantite }
    val tarifActif = Cubage.aTarif(contexte)
    // Houppier : modèle EMERGE, ou part de houppier en Schaeffer.
    val avecHouppier = Cubage.aHouppier(contexte)
    // (tige, houppier, bois fort total) sommés sur un lot de tiges.
    fun vols(l: List<Pair<Tige, ParcelleGpkg?>>): Triple<Double, Double, Double> {
        var t = 0.0; var h = 0.0; var tot = 0.0
        for ((tg, _) in l) {
            val v = Cubage.volumesUnitaire(contexte, tg.essence, tg.classe, tg.hauteurTexte)
            t += v.tige * tg.quantite; h += v.houppier * tg.quantite; tot += v.boisFortTotal * tg.quantite
        }
        return Triple(t, h, tot)
    }
    fun surf(l: List<Pair<Tige, ParcelleGpkg?>>): Double =
        l.sumOf { Cubage.surfaceTerriereUnitaire(contexte, it.first.classe) * it.first.quantite }
    val parProp = rattachees
        .groupBy { (_, p) -> p?.proprietaire ?: if (p == null) strHorsParcelle else strSansProprietaire }
        .toList().sortedByDescending { (_, l) -> total(l) }
    var filtre by remember { mutableStateOf<String?>(null) }
    val affiches = parProp.filter { filtre == null || it.first == filtre }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (parcelles.isEmpty()) {
            item { Text(stringResource(R.string.statut_aucun_gpkg), style = MaterialTheme.typography.bodyMedium) }
        }
        if (parProp.size > 1) {
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilterChip(
                        selected = filtre == null,
                        onClick = { filtre = null },
                        label = { Text(stringResource(R.string.statut_filtre_tous)) },
                    )
                    parProp.forEach { (prop, _) ->
                        FilterChip(
                            selected = filtre == prop,
                            onClick = { filtre = if (filtre == prop) null else prop },
                            label = { Text(prop) },
                        )
                    }
                }
            }
        }
        if (parProp.isEmpty()) {
            item { Text(stringResource(R.string.statut_aucune_tige_geo), style = MaterialTheme.typography.bodyMedium) }
        }
        items(affiches) { (prop, tigesProp) ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val vP = vols(tigesProp)
                LigneNiveau(prop, total(tigesProp), surf(tigesProp), if (tarifActif) vP.first else null, 0, MaterialTheme.typography.titleMedium, locale, contexte)
                if (avecHouppier) LigneVolumesEmerge(vP.second, vP.third, 0, locale, contexte)
                if (prop == strHorsParcelle) {
                    essencesAvecVolume(tigesProp.map { it.first }).forEach { LigneEssenceParc(it, couleurs, 1, locale, contexte) }
                } else {
                    tigesProp.groupBy { (_, p) -> p?.foret ?: "—" }
                        .toList().sortedByDescending { (_, l) -> total(l) }
                        .forEach { (foret, tigesForet) ->
                            val vF = vols(tigesForet)
                            LigneNiveau(foret, total(tigesForet), surf(tigesForet), if (tarifActif) vF.first else null, 1, MaterialTheme.typography.titleSmall, locale, contexte)
                            if (avecHouppier) LigneVolumesEmerge(vF.second, vF.third, 1, locale, contexte)
                            tigesForet.groupBy { (_, p) -> p }
                                .toList().sortedByDescending { (_, l) -> total(l) }
                                .forEach { (pcl, tigesParc) ->
                                    val libelle = pcl?.parcelleNom?.let { "$strParcelle $it" }
                                        ?: pcl?.let { "$strParcelle ${it.id}" } ?: "—"
                                    val tot = total(tigesParc)
                                    val vPa = vols(tigesParc)
                                    LigneNiveau(libelle, tot, surf(tigesParc), if (tarifActif) vPa.first else null, 2, MaterialTheme.typography.bodyMedium, locale, contexte)
                                    if (avecHouppier) LigneVolumesEmerge(vPa.second, vPa.third, 2, locale, contexte)
                                    val ha = pcl?.surfaceHa ?: 0.0
                                    if (ha > 0.0) {
                                        val gHa = String.format(locale, "%.1f", surf(tigesParc) / ha)
                                        val v = if (tarifActif) vPa.first else null
                                        val texte = if (v != null) {
                                            stringResource(
                                                R.string.statut_parcelle_rates,
                                                String.format(locale, "%.2f", ha),
                                                String.format(locale, "%.1f", tot / ha),
                                                gHa,
                                                String.format(locale, "%.2f", v / ha),
                                            )
                                        } else {
                                            stringResource(
                                                R.string.statut_surface_densite,
                                                String.format(locale, "%.2f", ha),
                                                String.format(locale, "%.1f", tot / ha),
                                                gHa,
                                            )
                                        }
                                        Text(
                                            texte,
                                            modifier = Modifier.padding(start = 36.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.outline,
                                        )
                                    }
                                    essencesAvecVolume(tigesParc.map { it.first }).forEach { LigneEssenceParc(it, couleurs, 3, locale, contexte) }
                                }
                        }
                }
                HorizontalDivider(Modifier.padding(top = 4.dp))
            }
        }
        if (repartition.aLigneSansPosition) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        pluralStringResource(R.plurals.statut_tiges_sans_position_gnss, sansPosition, sansPosition),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline,
                    )
                    if (tarifActif) {
                        val vs = repartition.volumesSansPosition(contexte)
                        Text(
                            volumeTexte(vs.volumeTigeM3, contexte, locale),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline,
                        )
                        if (avecHouppier) LigneVolumesEmerge(vs.volumeHouppierM3, vs.volumeBoisFortTotalM3, 0, locale, contexte)
                    }
                }
            }
        }
    }
}

/**
 * « 12,34 m³ » ; sous [Steres.actif], « 12,34 m³ (18,51 st) » (stères à 2 décimales, calculés sur le
 * m³ non arrondi). Décimales dans la langue du téléphone.
 */
private fun volumeTexte(m3: Double, contexte: Contexte, locale: java.util.Locale, decimalesM3: Int = 2): String {
    val base = String.format(locale, "%.${decimalesM3}f m³", m3)
    return if (Steres.actif(contexte)) base + String.format(locale, " (%.2f st)", Steres.deM3(m3, contexte)) else base
}

/** Totaux par essence sous une parcelle. */
private data class StatEssence(val nom: String, val nombre: Int, val surfaceTerriere: Double, val volume: Double?)

/** Ligne d'un niveau (propriétaire/forêt/parcelle) : libellé, nb de tiges, surface terrière et volume. */
@Composable
private fun LigneNiveau(
    libelle: String,
    total: Int,
    surfaceTerriere: Double,
    volume: Double?,
    niveau: Int,
    style: TextStyle,
    locale: java.util.Locale,
    contexte: Contexte,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = (niveau * 12).dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(libelle, modifier = Modifier.weight(1f), style = style, fontWeight = if (niveau == 0) FontWeight.Bold else null)
        Text("$total", style = style, fontWeight = FontWeight.Bold)
        Text(String.format(locale, "%.2f m²", surfaceTerriere), style = style, color = MaterialTheme.colorScheme.outline)
        if (volume != null) {
            Text(volumeTexte(volume, contexte, locale), style = style, color = MaterialTheme.colorScheme.outline)
        }
    }
}

/** Ligne secondaire : volumes houppier et total (EMERGE, ou part de houppier en Schaeffer). */
@Composable
private fun LigneVolumesEmerge(houppier: Double, total: Double, niveau: Int, locale: java.util.Locale, contexte: Contexte) {
    Text(
        stringResource(R.string.statut_houp_total, volumeTexte(houppier, contexte, locale), volumeTexte(total, contexte, locale)),
        modifier = Modifier.fillMaxWidth().padding(start = (niveau * 12 + 12).dp),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.outline,
    )
}

/** Détail par essence (pastille couleur) sous une parcelle : nb de tiges, surface terrière, volume. */
@Composable
private fun LigneEssenceParc(stat: StatEssence, couleurs: Map<String, Int>, niveau: Int, locale: java.util.Locale, contexte: Contexte) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = (niveau * 12).dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(12.dp).background(Color(couleurs[stat.nom] ?: 0xFF888888.toInt())))
        Text(stat.nom, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
        Text("${stat.nombre}", style = MaterialTheme.typography.bodySmall)
        Text(String.format(locale, "%.2f m²", stat.surfaceTerriere), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
        if (stat.volume != null) {
            Text(volumeTexte(stat.volume, contexte, locale), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
        }
    }
}

/**
 * Légende par catégorie, avec ses limites de **diamètre** telles que réglées dans les Référentiels
 * (en circonférence, la classe est ramenée au diamètre avant d'être rangée).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LegendeCategories(categories: List<CategorieBois>, seuils: SeuilsCategories, locale: java.util.Locale) {
    fun cm(v: Double) = String.format(locale, "%.1f", v).removeSuffix(",0").removeSuffix(".0")
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        categories.sortedBy { it.ordinal }.forEach { cat ->
            val limites = when (cat) {
                CategorieBois.PB -> "< ${cm(seuils.pbBm)}"
                CategorieBois.BM -> "${cm(seuils.pbBm)}–${cm(seuils.bmGb)}"
                CategorieBois.GB -> "${cm(seuils.bmGb)}–${cm(seuils.gbTgb)}"
                CategorieBois.TGB -> "≥ ${cm(seuils.gbTgb)}"
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.size(12.dp).background(couleurCategorie(cat)))
                Text("${cat.name} Ø $limites cm", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

/** Palette Okabe-Ito (lisible par les daltoniens) : PB→TGB = bleu → vert → orange → vermillon. */
private fun couleurCategorie(cat: CategorieBois): Color = when (cat) {
    CategorieBois.PB -> Color(0xFF0072B2)
    CategorieBois.BM -> Color(0xFF009E73)
    CategorieBois.GB -> Color(0xFFE69F00)
    CategorieBois.TGB -> Color(0xFFD55E00)
}

/**
 * Couleur de catégorie, nuancée de [f] (0 = plus petite classe de la catégorie, 1 = plus grande) :
 * un léger éclaircissement seulement, pour que la catégorie reste la lecture dominante.
 */
private fun gradientCategorie(cat: CategorieBois, f: Float): Color {
    val base = couleurCategorie(cat)
    return lerp(lerp(base, Color.White, NUANCE_CLASSE), base, f.coerceIn(0f, 1f))
}

/** Éclaircissement de la plus petite classe d'une catégorie : de quoi distinguer, sans dominer. */
private const val NUANCE_CLASSE = 0.22f

@Composable
private fun BarreEmpilee(
    essence: String,
    classesAvecTotal: List<Pair<Int, Int>>,
    couleurParClasse: (Int) -> Color,
    maxEssence: Int,
) {
    val essenceTotal = classesAvecTotal.sumOf { it.second }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(essence, modifier = Modifier.width(96.dp), style = MaterialTheme.typography.bodySmall)
        Box(Modifier.weight(1f).height(24.dp).background(MaterialTheme.colorScheme.surfaceVariant)) {
            Row(Modifier.fillMaxSize()) {
                // Fin liseré blanc entre classes : chaque classe reste lisible dans le bloc de sa catégorie.
                val presentes = classesAvecTotal.filter { it.second > 0 }
                presentes.forEachIndexed { i, (classe, t) ->
                    Box(
                        Modifier.weight(t.toFloat()).fillMaxHeight().background(Color.White)
                            .padding(end = if (i < presentes.lastIndex) 1.dp else 0.dp)
                            .background(couleurParClasse(classe)),
                    )
                }
                val reste = maxEssence - essenceTotal
                if (reste > 0) Spacer(Modifier.weight(reste.toFloat()))
            }
        }
        Text("$essenceTotal", modifier = Modifier.width(36.dp), fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Donut(parEssence: List<Pair<String, Int>>, couleurs: Map<String, Int>, total: Int) {
    Canvas(Modifier.size(200.dp)) {
        val strokeW = 44.dp.toPx()
        val d = size.minDimension - strokeW
        val topLeft = Offset((size.width - d) / 2f, (size.height - d) / 2f)
        var start = -90f
        parEssence.forEach { (nom, n) ->
            val sweep = 360f * n / total
            drawArc(
                color = Color(couleurs[nom] ?: 0xFF888888.toInt()),
                startAngle = start,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = Size(d, d),
                style = Stroke(width = strokeW),
            )
            start += sweep
        }
    }
}

@Composable
private fun OngletHistorique(contexte: Contexte, journal: List<Tige>, onEdit: (Tige) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val format = remember(locale) { SimpleDateFormat("dd/MM/yyyy HH:mm:ss", locale) }
    val evenements = journal.sortedByDescending { it.horodatage }

    if (evenements.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.statut_aucun_evenement), style = MaterialTheme.typography.bodyMedium)
        }
        return
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp)) {
        items(evenements) { tige ->
            val signe = if (tige.action == ActionTige.PLUS) "+" else "−"
            val cubageTige = if (tige.action == ActionTige.PLUS) VolumesMartelage.cubage(contexte, tige) else null
            Column(Modifier.fillMaxWidth().clickable { onEdit(tige) }.padding(vertical = 6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "$signe${tige.quantite}",
                        modifier = Modifier.width(48.dp),
                        fontWeight = FontWeight.Bold,
                        color = if (tige.action == ActionTige.PLUS) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        },
                    )
                    Column(Modifier.weight(1f)) {
                        Text("${tige.essence} ${tige.classe}", style = MaterialTheme.typography.bodyMedium)
                        val details = buildList {
                            tige.hauteurTexte?.takeIf { it.isNotBlank() }?.let { add("h $it") }
                            tige.qualiteArbre?.let { add(it) }
                            tige.parcelle?.takeIf { it.isNotBlank() }?.let { add("⌖ $it") }
                            if (Cubage.aTarif(contexte)) {
                                val v = Cubage.volumeUnitaireTige(contexte, tige.essence, tige.classe, tige.hauteurTexte) * tige.quantite
                                if (v > 0.0) add(volumeTexte(v, contexte, locale, 3))
                            }
                            if (cubageTige?.sansHauteur == true) add(stringResource(R.string.statut_nemeton_hauteur_a_saisir))
                            tige.position?.let {
                                add("GNSS " + "%.5f, %.5f".format(java.util.Locale.US, it.latitude, it.longitude))
                            }
                        }
                        if (details.isNotEmpty()) {
                            Text(details.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                        }
                        // Alerte du paquet NEMETON (« hors domaine », incohérence) ou motif de refus, sur la ligne de l'arbre.
                        (cubageTige?.alerteNemeton ?: cubageTige?.motifSansVolume?.let { m -> libelleMotif(m) })?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                    Text(format.format(Date(tige.horodatage)), style = MaterialTheme.typography.labelSmall)
                }
                HorizontalDivider(Modifier.padding(top = 6.dp))
            }
        }
    }
}

// Poids des colonnes de « Par lot » : « Houppier » en gras doit tenir sans coupure de mot
// sur 1080 px (défaut constaté le 2026-11-09) ; la colonne Lot n a besoin que de « En cours ».
private const val POIDS_LOT = 1.1f
private const val POIDS_HOUPPIER = 1.35f


/**
 * Volumes NEMETON (mission 283, décisions du 2026-12-18 et 2026-12-19) : chaque total sur les seules tiges qui ont la
 * valeur (« sur N sur M »), « — » et la mention du paquet pour une sortie absente (jamais reconstruite), « N tiges sans
 * hauteur » (ligne à part), « N tiges sans volume » avec le motif de chacune (refus NEMETON, « non calculé » d'EMERGE),
 * et la ligne « provisoire » lue dans la version du paquet.
 */
@Composable
private fun BlocNemeton(volumes: VolumesMartelage.Totaux, contexte: Contexte, locale: java.util.Locale) {
    Column {
        lignesSortiesNemeton(volumes).forEach { l ->
            val libelle = stringResource(l.libelle)
            val valeur = when {
                l.total == null -> stringResource(R.string.statut_nemeton_absente)
                l.enTonnes -> String.format(locale, "%.3f t", l.total)
                else -> volumeTexte(l.total, contexte, locale)
            }
            Text(stringResource(R.string.statut_nemeton_ligne, libelle, valeur), style = MaterialTheme.typography.titleSmall)
            if (l.total != null && l.partielle) {
                Text(
                    pluralStringResource(R.plurals.statut_nemeton_couverture, l.nbAvec, libelle, l.nbAvec, l.nbTiges),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline,
                )
            }
        }
        // Ligne à part (pas un sous-titre des tiges sans hauteur) : marge au-dessus.
        NemetonEmbarque.version.takeIf { NemetonEmbarque.provisoire && volumes.versionsNemeton.isNotEmpty() }?.let {
            Text(
                stringResource(R.string.statut_nemeton_provisoire, it),
                modifier = Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline,
            )
        }
        if (volumes.nbTigesSansHauteur > 0) {
            Text(
                pluralStringResource(R.plurals.statut_nemeton_sans_hauteur, volumes.nbTigesSansHauteur, volumes.nbTigesSansHauteur),
                modifier = Modifier.padding(top = 6.dp), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
            )
        }
    }
}

/** « N tige(s) sans volume » et le motif de chacune (refus NEMETON, « non calculé » EMERGE) ; rien s'il n'y en a pas. */
@Composable
private fun BlocSansVolume(volumes: VolumesMartelage.Totaux) {
    val sansVolume = volumes.motifsSansVolume
    if (sansVolume.isEmpty()) return
    Column {
        Text(
            pluralStringResource(R.plurals.statut_nemeton_sans_volume, sansVolume.values.sum(), sansVolume.values.sum()),
            style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
        )
        sansVolume.forEach { (motif, n) ->
            Text("$n × ${libelleMotif(motif)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
    }
}

/** Motif d'une tige sans volume : la clé EMERGE est traduite ; le texte de refus du paquet NEMETON reste tel quel (décision 4). */
@Composable
private fun libelleMotif(motif: String): String =
    if (motif == VolumesMartelage.Methode.MOTIF_EMERGE_NON_CALCULE) stringResource(R.string.statut_motif_emerge_non_calcule) else motif
