package aima.core.search.csp.examples;

import aima.core.search.csp.CSP;
import aima.core.search.csp.Domain;
import aima.core.search.csp.Variable;
import aima.core.util.datastructure.Pair;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 6.1.1.<br>
 * <br>
 * The CSP of coloring a map with different colors for any two adjacent regions
 * (MapColoringCSP in aima-python). The map is given as a string of the form
 * "X: Y Z; Y: Z", i.e., each region followed by a colon and some of its
 * neighbors, the regions separated by semicolons; "X: Y" makes Y a neighbor of
 * X and X a neighbor of Y. {@link #AUSTRALIA}, {@link #USA} and
 * {@link #FRANCE} are the maps of aima-python.
 *
 * @author Donato Meoli
 */
public class MapColoringCSP extends CSP<Variable, String> {

    public static final String AUSTRALIA = "SA: WA NT Q NSW V; NT: WA Q; NSW: Q V; T: ";

    public static final String USA = "WA: OR ID; OR: ID NV CA; CA: NV AZ; NV: ID UT AZ; ID: MT WY UT;"
            + " UT: WY CO AZ; MT: ND SD WY; WY: SD NE CO; CO: NE KA OK NM; NM: OK TX AZ;"
            + " ND: MN SD; SD: MN IA NE; NE: IA MO KA; KA: MO OK; OK: MO AR TX;"
            + " TX: AR LA; MN: WI IA; IA: WI IL MO; MO: IL KY TN AR; AR: MS TN LA;"
            + " LA: MS; WI: MI IL; IL: IN KY; IN: OH KY; MS: TN AL; AL: TN GA FL;"
            + " MI: OH IN; OH: PA WV KY; KY: WV VA TN; TN: VA NC GA; GA: NC SC FL;"
            + " PA: NY NJ DE MD WV; WV: MD VA; VA: MD DC NC; NC: SC; NY: VT MA CT NJ;"
            + " NJ: DE; DE: MD; MD: DC; VT: NH MA; MA: NH RI CT; CT: RI; ME: NH;"
            + " HI: ; AK: ";

    public static final String FRANCE = "AL: LO FC; AQ: MP LI PC; AU: LI CE BO RA LR MP; BO: CE IF CA FC RA"
            + " AU; BR: NB PL; CA: IF PI LO FC BO; CE: PL NB NH IF BO AU LI PC; FC: BO"
            + " CA LO AL RA; IF: NH PI CA BO CE; LI: PC CE AU MP AQ; LO: CA AL FC; LR:"
            + " MP AU RA PA; MP: AQ LI AU LR; NB: NH CE PL BR; NH: PI IF CE NB; NO:"
            + " PI; PA: LR RA; PC: PL CE LI AQ; PI: NH NO CA IF; PL: BR NB CE PC; RA:"
            + " AU BO FC PA LR";

    public MapColoringCSP(List<String> colors, String neighbors) {
        List<Pair<String, String>> edges = parseEdges(neighbors);
        for (Pair<String, String> edge : edges) {
            addRegion(edge.getFirst());
            if (edge.getSecond() != null)
                addRegion(edge.getSecond());
        }
        Domain<String> domain = new Domain<>(colors);
        for (Variable var : getVariables())
            setDomain(var, domain);
        for (Pair<String, String> edge : edges)
            if (edge.getSecond() != null)
                addConstraint(new NotEqualConstraint<>(new Variable(edge.getFirst()), new Variable(edge.getSecond())));
    }

    /**
     * Returns, for each region of the map, its neighbors (parse_neighbors in
     * aima-python).
     */
    public static Map<String, List<String>> parseNeighbors(String neighbors) {
        Map<String, List<String>> result = new LinkedHashMap<>();
        for (Pair<String, String> edge : parseEdges(neighbors)) {
            result.computeIfAbsent(edge.getFirst(), k -> new ArrayList<>());
            if (edge.getSecond() != null) {
                result.get(edge.getFirst()).add(edge.getSecond());
                result.computeIfAbsent(edge.getSecond(), k -> new ArrayList<>()).add(edge.getFirst());
            }
        }
        return result;
    }

    /**
     * Returns the pairs (region, neighbor) in the order of the string, with a
     * null neighbor for each region itself.
     */
    private static List<Pair<String, String>> parseEdges(String neighbors) {
        List<Pair<String, String>> result = new ArrayList<>();
        for (String spec : neighbors.split(";")) {
            String[] parts = spec.split(":", -1);
            String region = parts[0].trim();
            if (region.isEmpty())
                continue;
            result.add(new Pair<>(region, null));
            if (parts.length > 1)
                for (String neighbor : parts[1].trim().split("\\s+"))
                    if (!neighbor.isEmpty())
                        result.add(new Pair<>(region, neighbor));
        }
        return result;
    }

    private void addRegion(String region) {
        Variable var = new Variable(region);
        if (!getVariables().contains(var))
            addVariable(var);
    }
}
