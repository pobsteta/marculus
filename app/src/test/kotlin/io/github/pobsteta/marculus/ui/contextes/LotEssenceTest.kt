package io.github.pobsteta.marculus.ui.contextes

import fr.marculus.core.model.PartsLot
import fr.marculus.core.model.TarifCubage
import kotlin.test.Test
import kotlin.test.assertEquals

class LotEssenceTest {
    private val deux = PartsLot()
    private val tigeSeule = PartsLot(tige = true, houppier = false)
    private val houppierSeul = PartsLot(tige = false, houppier = true)
    private val aucune = PartsLot(tige = false, houppier = false)
    private val sch = TarifCubage.SCHAEFFER_RAPIDE

    @Test fun `tarif Aucun ne compte jamais`() {
        listOf(deux, tigeSeule, houppierSeul, aucune).forEach {
            assertEquals(false, compteAuLot("Chêne sessile", TarifCubage.AUCUN, it, "30"))
        }
    }

    @Test fun `les deux cases decochees ne comptent pas`() {
        assertEquals(false, compteAuLot("Chêne sessile", sch, aucune, "30"))
    }

    @Test fun `la tige cochee compte avec un tarif`() {
        assertEquals(true, compteAuLot("Chêne sessile", sch, tigeSeule, ""))
        assertEquals(true, compteAuLot("Chêne sessile", sch, deux, ""))
    }

    @Test fun `houppier seul en Schaeffer compte si la part est positive`() {
        assertEquals(true, compteAuLot("Chêne sessile", sch, houppierSeul, "30"))
        assertEquals(true, compteAuLot("Chêne sessile", sch, houppierSeul, "6,5"))
        assertEquals(false, compteAuLot("Chêne sessile", sch, houppierSeul, "0"))
        assertEquals(false, compteAuLot("Chêne sessile", sch, houppierSeul, ""))
    }

    @Test fun `houppier seul en EMERGE compte seulement si l'essence est couverte`() {
        assertEquals(true, compteAuLot("Chêne sessile", TarifCubage.EMERGE, houppierSeul, ""))
        assertEquals(false, compteAuLot("Zzzz inconnue", TarifCubage.EMERGE, houppierSeul, ""))
        assertEquals(true, compteAuLot("Zzzz inconnue", TarifCubage.EMERGE, tigeSeule, ""))
    }

    @Test fun `champ houppier affiche en Schaeffer seulement, absent en Aucun, EMERGE et NEMETON`() {
        assertEquals(false, partHouppierAffichee(TarifCubage.AUCUN))
        assertEquals(false, partHouppierAffichee(TarifCubage.EMERGE))
        assertEquals(false, partHouppierAffichee(TarifCubage.NEMETON))
        TarifCubage.entries.filter { it.estSchaeffer }.forEach { assertEquals(true, partHouppierAffichee(it), it.name) }
    }

    @Test fun `part saisie en Schaeffer puis EMERGE - sans effet, puis reprise au retour en Schaeffer`() {
        val schaeffer = TarifCubage.entries.first { it.estSchaeffer }
        assertEquals(true, compteAuLot("Chêne sessile", schaeffer, houppierSeul, "30"))
        // EMERGE : le champ disparait, la part « 30 » n'est pas lue (essence non couverte : rien ne compte)
        assertEquals(false, partHouppierAffichee(TarifCubage.EMERGE))
        assertEquals(false, compteAuLot("Zzzz inconnue", TarifCubage.EMERGE, houppierSeul, "30"))
        // retour en Schaeffer : le champ reparait et la meme part compte de nouveau
        assertEquals(true, partHouppierAffichee(schaeffer))
        assertEquals(true, compteAuLot("Chêne sessile", schaeffer, houppierSeul, "30"))
    }
}
