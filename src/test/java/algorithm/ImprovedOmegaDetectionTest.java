package algorithm;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;

/**
 * Tests reales de detección de omega (ω) para V3.
 *
 * Reemplazan a los placeholders históricos (assertTrue(true) con TODO), que
 * pasaban sin validar nada. Cada test ejercita OmegaDetector, Node, PetriNet
 * o TransitionUtils con aserciones verificables sobre el comportamiento real.
 *
 * Red de referencia para los tests de ω: T0 consume 1 token de P0 y produce
 * 1 en P0 y 2 en P1 (lazo que conserva P0 y hace crecer P1).
 */
public class ImprovedOmegaDetectionTest {

    private static final int[][] I_MINUS = {{1}, {0}};
    private static final int[][] I_PLUS = {{1}, {2}};

    private static Node ancestor(int... globalMarking) {
        Node node = new Node("anc", new HashMap<>(), 0);
        node.setFinalGlobalMarking(globalMarking);
        return node;
    }

    @Test
    public void testApplyOmegaMarksStrictlyGrowingPlace() {
        // Ancestros con P1 creciendo estrictamente: 0, 1, 2. T0 está habilitada en todos.
        List<Node> ancestors = List.of(ancestor(1, 0), ancestor(1, 1), ancestor(1, 2));
        int[] m = {1, 3};
        OmegaDetector.applyOmega(m, ancestors, 0, 3, I_MINUS, I_PLUS);
        assertEquals(1, m[0], "P0 tiene balance cero (1-1): no pasa a ω");
        assertEquals(OmegaDetector.OMEGA, m[1], "P1 crece en todos los ancestros con balance positivo: pasa a ω");
    }

    @Test
    public void testApplyOmegaRequiresStrictGrowth() {
        // Mismos ancestros sin crecimiento estricto en P1: no hay ciclo infinito.
        List<Node> ancestors = List.of(ancestor(1, 5), ancestor(1, 5), ancestor(1, 5));
        int[] m = {1, 6};
        OmegaDetector.applyOmega(m, ancestors, 0, 3, I_MINUS, I_PLUS);
        assertArrayEquals(new int[]{1, 6}, m, "Sin crecimiento estricto no se marca ω");
    }

    @Test
    public void testApplyOmegaNeedsAtLeastThreeAncestors() {
        List<Node> ancestors = List.of(ancestor(1, 0), ancestor(1, 1));
        int[] m = {1, 2};
        OmegaDetector.applyOmega(m, ancestors, 0, 2, I_MINUS, I_PLUS);
        assertArrayEquals(new int[]{1, 2}, m, "Con menos de 3 ancestros no se aplica la detección");
    }

    @Test
    public void testApplyOmegaRequiresEnabledInAllAncestors() {
        // Un ancestro con P0 = 0 rompe la sensibilización continua de T0.
        List<Node> ancestors = List.of(ancestor(1, 0), ancestor(0, 1), ancestor(1, 2));
        int[] m = {1, 3};
        OmegaDetector.applyOmega(m, ancestors, 0, 3, I_MINUS, I_PLUS);
        assertArrayEquals(new int[]{1, 3}, m, "Si T0 no está habilitada en algún ancestro, no hay ciclo infinito");
    }

    @Test
    public void testGetOmegaPlacesDetectsCoveringGrowth() {
        boolean[] omega = Node.getOmegaPlaces(new int[]{1, 0}, new int[]{1, 2}, "ctx");
        assertArrayEquals(new boolean[]{false, true}, omega, "P1 crece y P0 no baja: solo P1 pasa a ω");
    }

    @Test
    public void testGetOmegaPlacesRejectsAnyDecrease() {
        boolean[] omega = Node.getOmegaPlaces(new int[]{1, 2}, new int[]{1, 1}, "ctx");
        assertArrayEquals(new boolean[]{false, false}, omega, "Si alguna plaza baja respecto del ancestro, ninguna pasa a ω");
    }

    @Test
    public void testGetOmegaPlacesWithoutStrictGrowthIsEmpty() {
        boolean[] omega = Node.getOmegaPlaces(new int[]{1, 2}, new int[]{1, 2}, "ctx");
        assertArrayEquals(new boolean[]{false, false}, omega, "Igual en todas las plazas: no hay crecimiento estricto");
    }

    @Test
    public void testSetAndPropagateOmegasDoNotMutateInput() {
        int[] marking = {1, 2, 3};
        boolean[] mask = {false, true, false};
        assertArrayEquals(new int[]{1, -1, 3}, Node.setOmegas(marking, mask));
        assertArrayEquals(new int[]{1, -1, 3}, Node.propagateOmegas(marking, mask));
        assertArrayEquals(new int[]{1, 2, 3}, marking, "El marcado original no se modifica");
    }

    @Test
    public void testPetriNetEnabledTransitions() {
        PetriNet net = new PetriNet(new int[]{1, 0}, I_MINUS, I_PLUS, List.of());
        assertTrue(net.isTransitionEnabled(0, new int[]{1, 0}));
        assertFalse(net.isTransitionEnabled(0, new int[]{0, 1}), "T0 necesita al menos 1 token en P0");
        assertEquals(List.of(0), net.getEnabledTransitions(new int[]{1, 0}));
        assertTrue(net.isTransitionEnabled(0, new int[]{-1, 0}), "Una plaza con ω satisface cualquier consumo");
        assertEquals(2, net.getNumPlaces());
        assertEquals(1, net.getNumTransitions());
    }

    @Test
    public void testPetriNetFromJsonLoadsTestNet() throws IOException {
        PetriNet net = PetriNet.fromJson("data/test_1/net1.json");
        assertEquals(6, net.getNumPlaces());
        assertEquals(6, net.getNumTransitions());
        assertArrayEquals(new int[]{1, 0, 1, 0, 1, 0}, net.getInitialMarking());
    }

    @Test
    public void testTransitionUtilsBatchEnabling() {
        int[][] testMarkings = {
            {2, 1, 0},  // P0=2
            {1, 2, 1},  // P0=1
            {3, 0, 2}   // P0=3
        };
        int[][] iMinus = {
            {1, 0},  // T0 consume 1 de P0
            {0, 1},  // T1 consume 1 de P1
            {0, 0}
        };
        assertTrue(TransitionUtils.isEnabledInAll(testMarkings, 0, iMinus),
                "T0 está habilitada en los tres marcados");
        assertEquals(2, TransitionUtils.countEnabledIn(testMarkings, 1, iMinus),
                "T1 solo está habilitada en 2 de 3 (la tercera tiene P1=0)");
        assertFalse(TransitionUtils.isEnabled(new int[]{0, 5}, 0, iMinus));
        assertTrue(TransitionUtils.isEnabled(new int[]{-1, 0}, 0, iMinus),
                "ω en P0 habilita T0");
    }
}
