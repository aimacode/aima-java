package aima.core.logic.planning;

import aima.core.logic.fol.kb.data.Literal;
import aima.core.logic.fol.parsing.ast.Constant;
import aima.core.logic.fol.parsing.ast.Term;
import aima.core.logic.fol.parsing.ast.Variable;
import aima.core.logic.planning.hierarchicalsearch.HighLevelAction;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A problem factory to generate planning problems.
 *
 * @author Donato Meoli
 * @author Samagra Sharma
 */
public class PlanningProblemFactory {

    /**
     * Generates air cargo problem. Artificial Intelligence A Modern Approach (3rd Edition):Figure 10.1 page 369.<br>
     * <p>
     * <pre>
     * Init(At(C1, SFO) ∧ At(C2, JFK) ∧ At(P1, SFO) ∧ At(P2, JFK)
     *  ∧ Cargo(C1) ∧ Cargo(C2) ∧ Plane(P1) ∧ Plane(P2)
     *  ∧ Airport(JFK) ∧ Airport(SFO))
     * Goal(At(C1, JFK) ∧ At(C2, SFO))
     * Action(Load(c, p, a),
     *  PRECOND: At(c, a) ∧ At(p, a) ∧ Cargo(c) ∧ Plane(p) ∧ Airport(a)
     *  EFFECT: ¬ At(c, a) ∧ In(c, p))
     * Action(Unload(c, p, a),
     *  PRECOND: In(c, p) ∧ At(p, a) ∧ Cargo(c) ∧ Plane(p) ∧ Airport(a)
     *  EFFECT: At(c, a) ∧ ¬ In(c, p))
     * Action(Fly(p, from, to),
     *  PRECOND: At(p, from) ∧ Plane(p) ∧ Airport(from) ∧ Airport(to)
     *  EFFECT: ¬ At(p, from) ∧ At(p, to))
     *  </pre>
     *
     * @return A PDDL description of an air cargo transportation planning problem.
     */
    public static PlanningProblem airCargoTransportProblem() {
        State initialState = new State("At(C1,SFO)^At(C2,JFK)^At(P1,SFO)" +
                "^At(P2,JFK)^Cargo(C1)^Cargo(C2)^Plane(P1)^Plane(P2)^Airport(JFK)^Airport(SFO)");
        List<Literal> goal = Utils.parse("At(C1,JFK)^At(C2,SFO)");
        Variable c = new Variable("c");
        Variable p = new Variable("p");
        Variable a = new Variable("a");
        Variable from = new Variable("from");
        Variable to = new Variable("to");
        ArrayList<Term> loadVars = new ArrayList<>(Arrays.asList(c, p, a));
        ArrayList<Term> flyVars = new ArrayList<>(Arrays.asList(p, from, to));
        ActionSchema loadAction = new ActionSchema("Load", loadVars,
                "At(c,a)^At(p,a)^Cargo(c)^Plane(p)^Airport(a)",
                "~At(c,a)^In(c,p)");
        ActionSchema unloadAction = new ActionSchema("Unload", loadVars,
                "In(c,p)^At(p,a)^Cargo(c)^Plane(p)^Airport(a)",
                "At(c,a)^~In(c,p)");
        ActionSchema flyAction = new ActionSchema("Fly", flyVars,
                "At(p,from)^Plane(p)^Airport(from)^Airport(to)",
                "~At(p,from)^At(p,to)");

        return new PlanningProblem(initialState, goal, loadAction, unloadAction, flyAction);
    }

    /**
     * Generates spare tire problem. Artificial Intelligence A Modern Approach (3rd Edition): Figure 10.2 page 370.<br>
     * <p>
     * <pre>
     * Init(Tire(Flat) ∧ Tire(Spare) ∧ At(Flat, Axle) ∧ At(Spare, Trunk))
     * Goal(At(Spare, Axle))
     * Action(Remove(obj, loc),
     *  PRECOND: At(obj, loc)
     *  EFFECT: ¬ At(obj, loc) ∧ At(obj, Ground))
     * Action(PutOn(t, Axle),
     *  PRECOND: Tire(t) ∧ At(t, Ground) ∧ ¬ At(Flat, Axle)
     *  EFFECT: ¬ At(t, Ground) ∧ At(t, Axle))
     * Action(LeaveOvernight,
     *  PRECOND:
     *  EFFECT: ¬ At(Spare, Ground) ∧ ¬ At(Spare, Axle) ∧ ¬ At(Spare, Trunk)
     *      ∧ ¬ At(Flat, Ground) ∧ ¬ At(Flat, Axle) ∧ ¬ At(Flat, Trunk))
     * </pre>
     *
     * Note: This problem goes beyond STRIPS in that it uses a negated precondition!
     *
     * @return The spare tire problem.
     */
    public static PlanningProblem spareTireProblem() {
        State initialState = new State("Tire(Flat)^Tire(Spare)^At(Flat,Axle)^At(Spare,Trunk)");
        List<Literal> goal = Utils.parse("At(Spare,Axle)");
        Variable obj = new Variable("obj");
        Variable loc = new Variable("loc");
        Variable t = new Variable("t");
        ArrayList<Term> removeVars = new ArrayList<>(Arrays.asList(obj, loc));
        ArrayList<Term> putOnVars = new ArrayList<>(List.of(t));
        ActionSchema removeAction = new ActionSchema("Remove", removeVars,
                "At(obj,loc)",
                "~At(obj,loc)^At(obj,Ground)");
        ActionSchema putOnAction = new ActionSchema("PutOn", putOnVars,
                "Tire(t)^At(t,Ground)^~At(Flat,Axle)",
                "~At(t,Ground)^At(t,Axle)");
        ActionSchema leaveOvernightAction = new ActionSchema("LeaveOvernight", null,
                "",
                "~At(Spare,Ground)^~At(Spare,Axle)^~At(Spare,Trunk)" +
                        "^~At(Flat,Ground)^~At(Flat,Axle)^~At(Flat,Trunk)");
        return new PlanningProblem(initialState, goal, removeAction, putOnAction, leaveOvernightAction);
    }

    /**
     * Generates the three-block tower problem of the blocks world, also known
     * as the Sussman anomaly. Artificial Intelligence A Modern Approach (4th
     * Edition): Figure 11.4 (3rd Edition: Figure 10.3, page 371).<br>
     * <p>
     * <pre>
     * Init(On(A, Table) ∧ On(B, Table) ∧ On(C, A)
     *  ∧ Block(A) ∧ Block(B) ∧ Block(C) ∧ Clear(B) ∧ Clear(C) ∧ Clear(Table))
     * Goal(On(A, B) ∧ On(B, C))
     * Action(Move(b, x, y),
     *  PRECOND: On(b, x) ∧ Clear(b) ∧ Clear(y) ∧ Block(b) ∧ Block(y) ∧
     *           (b ≠ x) ∧ (b ≠ y) ∧ (x ≠ y),
     *  EFFECT: On(b, y) ∧ Clear(x) ∧ ¬ On(b, x) ∧ ¬ Clear(y))
     * Action(MoveToTable(b, x),
     *  PRECOND: On(b, x) ∧ Clear(b) ∧ Block(b) ∧ Block(x),
     *  EFFECT: On(b, Table) ∧ Clear(x) ∧ ¬ On(b, x))
     * </pre>
     * <p>
     * One solution is the sequence [MoveToTable(C, A), Move(B, Table, C),
     * Move(A, Table, B)].
     *
     * @return The three-block tower problem.
     */
    public static PlanningProblem threeBlockTowerProblem() {
        return blocksWorldProblem("On(A,Table)^On(B,Table)^On(C,A)^Clear(B)^Clear(C)",
                "On(A,B)^On(B,C)", "A", "B", "C");
    }

    /**
     * Generates a problem of the BLOCKS-WORLD of Figure 11.4 (3rd Edition:
     * Figure 10.3) with any blocks and any initial and goal configurations.
     * The inequalities of the precondition of Move are not written, as the
     * ground actions substitute different constants for different variables.
     *
     * @param initial the On and Clear fluents of the initial state; Block(b) for
     *                each block and Clear(Table) are added.
     * @param goal    the goal configuration.
     * @param blocks  the names of the blocks.
     * @return The blocks world problem.
     */
    public static PlanningProblem blocksWorldProblem(String initial, String goal, String... blocks) {
        StringBuilder domain = new StringBuilder();
        for (String block : blocks)
            domain.append("^Block(").append(block).append(")");
        State initialState = new State(initial + domain + "^Clear(Table)");
        Variable b = new Variable("b");
        Variable x = new Variable("x");
        Variable y = new Variable("y");
        ActionSchema moveAction = new ActionSchema("Move", new ArrayList<>(Arrays.asList(b, x, y)),
                "On(b,x)^Clear(b)^Clear(y)^Block(b)^Block(y)",
                "On(b,y)^Clear(x)^~On(b,x)^~Clear(y)");
        ActionSchema moveToTableAction = new ActionSchema("MoveToTable", new ArrayList<>(Arrays.asList(b, x)),
                "On(b,x)^Clear(b)^Block(b)^Block(x)",
                "On(b,Table)^Clear(x)^~On(b,x)");
        return new PlanningProblem(initialState, Utils.parse(goal), moveAction, moveToTableAction);
    }

    /**
     * Generates a simplified version of the Sussman anomaly in the blocks
     * world, where the table is not an object and the blocks are moved to and
     * from it by two different actions (simple_blocks_world of aima-python).
     * <p>
     * <pre>
     * Init(On(A, B) ∧ Clear(A) ∧ OnTable(B) ∧ OnTable(C) ∧ Clear(C))
     * Goal(On(B, A) ∧ On(C, B))
     * Action(ToTable(x, y),
     *  PRECOND: On(x, y) ∧ Clear(x)
     *  EFFECT: ¬ On(x, y) ∧ Clear(y) ∧ OnTable(x))
     * Action(FromTable(y, x),
     *  PRECOND: OnTable(y) ∧ Clear(y) ∧ Clear(x)
     *  EFFECT: ¬ OnTable(y) ∧ ¬ Clear(x) ∧ On(y, x))
     * </pre>
     * <p>
     * One solution is [ToTable(A, B), FromTable(B, A), FromTable(C, B)].
     *
     * @return The simple blocks world problem.
     */
    public static PlanningProblem simpleBlocksWorldProblem() {
        State initialState = new State("On(A,B)^Clear(A)^OnTable(B)^OnTable(C)^Clear(C)");
        List<Literal> goal = Utils.parse("On(B,A)^On(C,B)");
        Variable x = new Variable("x");
        Variable y = new Variable("y");
        ActionSchema toTableAction = new ActionSchema("ToTable", new ArrayList<>(Arrays.asList(x, y)),
                "On(x,y)^Clear(x)",
                "~On(x,y)^Clear(y)^OnTable(x)");
        ActionSchema fromTableAction = new ActionSchema("FromTable", new ArrayList<>(Arrays.asList(y, x)),
                "OnTable(y)^Clear(y)^Clear(x)",
                "~OnTable(y)^~Clear(x)^On(y,x)");
        return new PlanningProblem(initialState, goal, toTableAction, fromTableAction);
    }

    /**
     * Generates the HAVE-CAKE-AND-EAT-CAKE-TOO-PROBLEM. Artificial Intelligence
     * A Modern Approach (3rd Edition): Figure 10.7, page 380.<br>
     * <p>
     * <pre>
     * Init(Have(Cake))
     * Goal(Have(Cake) ∧ Eaten(Cake))
     * Action(Eat(Cake),
     *  PRECOND: Have(Cake)
     *  EFFECT: ¬ Have(Cake) ∧ Eaten(Cake))
     * Action(Bake(Cake),
     *  PRECOND: ¬ Have(Cake)
     *  EFFECT: Have(Cake))
     * </pre>
     * <p>
     * Figure 10.7 The "have cake and eat cake too" problem.<br>
     * <br>
     * Note: the actions take the cake as a variable x, which the ground
     * actions bind to Cake, the only constant of the problem.
     *
     * @return The have cake and eat cake too problem.
     */
    public static PlanningProblem haveCakeAndEatCakeTooProblem() {
        State initialState = new State("Have(Cake)");
        List<Literal> goal = Utils.parse("Have(Cake)^Eaten(Cake)");
        List<Term> vars = new ArrayList<>(List.of(new Variable("x")));
        ActionSchema eatAction = new ActionSchema("Eat", vars, "Have(x)", "~Have(x)^Eaten(x)");
        ActionSchema bakeAction = new ActionSchema("Bake", vars, "~Have(x)", "Have(x)");
        return new PlanningProblem(initialState, goal, eatAction, bakeAction);
    }

    /**
     * Generates the shopping problem of section 10.4.4 (4th Edition: section
     * 11.2.4), the acquisition of some items given the stores that sell them
     * (shopping_problem of aima-python).
     * <p>
     * <pre>
     * Init(At(Home) ∧ Sells(SM, Milk) ∧ Sells(SM, Banana) ∧ Sells(HW, Drill)
     *  ∧ Place(Home) ∧ Place(SM) ∧ Place(HW) ∧ Store(SM) ∧ Store(HW)
     *  ∧ Item(Milk) ∧ Item(Banana) ∧ Item(Drill))
     * Goal(Have(Milk) ∧ Have(Banana) ∧ Have(Drill))
     * Action(Buy(x, store),
     *  PRECOND: At(store) ∧ Sells(store, x) ∧ Store(store) ∧ Item(x)
     *  EFFECT: Have(x))
     * Action(Go(x, y),
     *  PRECOND: At(x) ∧ Place(x) ∧ Place(y)
     *  EFFECT: At(y) ∧ ¬ At(x))
     * </pre>
     *
     * @return The shopping problem.
     */
    public static PlanningProblem shoppingProblem() {
        State initialState = new State("At(Home)^Sells(SM,Milk)^Sells(SM,Banana)^Sells(HW,Drill)"
                + "^Place(Home)^Place(SM)^Place(HW)^Store(SM)^Store(HW)^Item(Milk)^Item(Banana)^Item(Drill)");
        List<Literal> goal = Utils.parse("Have(Milk)^Have(Banana)^Have(Drill)");
        Variable x = new Variable("x");
        Variable y = new Variable("y");
        Variable store = new Variable("store");
        ActionSchema buyAction = new ActionSchema("Buy", new ArrayList<>(Arrays.asList(x, store)),
                "At(store)^Sells(store,x)^Store(store)^Item(x)",
                "Have(x)");
        ActionSchema goAction = new ActionSchema("Go", new ArrayList<>(Arrays.asList(x, y)),
                "At(x)^Place(x)^Place(y)",
                "At(y)^~At(x)");
        return new PlanningProblem(initialState, goal, buyAction, goAction);
    }

    /**
     * Generates the problem of putting on socks and shoes. Artificial
     * Intelligence A Modern Approach (3rd Edition): Figure 10.12 (4th Edition:
     * section 11.2.4), whose partial-order plan puts on each sock before the
     * shoe of the same foot.
     * <p>
     * <pre>
     * Goal(RightShoeOn ∧ LeftShoeOn)
     * Init()
     * Action(RightShoe, PRECOND: RightSockOn, EFFECT: RightShoeOn)
     * Action(RightSock, EFFECT: RightSockOn)
     * Action(LeftShoe, PRECOND: LeftSockOn, EFFECT: LeftShoeOn)
     * Action(LeftSock, EFFECT: LeftSockOn)
     * </pre>
     *
     * @return The socks and shoes problem.
     */
    public static PlanningProblem socksAndShoesProblem() {
        State initialState = new State("");
        List<Literal> goal = Utils.parse("RightShoeOn^LeftShoeOn");
        ActionSchema rightShoeAction = new ActionSchema("RightShoe", null, "RightSockOn", "RightShoeOn");
        ActionSchema rightSockAction = new ActionSchema("RightSock", null, "", "RightSockOn");
        ActionSchema leftShoeAction = new ActionSchema("LeftShoe", null, "LeftSockOn", "LeftShoeOn");
        ActionSchema leftSockAction = new ActionSchema("LeftSock", null, "", "LeftSockOn");
        return new PlanningProblem(initialState, goal, rightShoeAction, rightSockAction,
                leftShoeAction, leftSockAction);
    }

    /**
     * Generates the logistics problem of aima-python's logistics_problem, in
     * the default initial state, where the robot R1 holds C1 in D1 and the
     * containers C2 and C3 are in D1 and D2.
     *
     * @param goal the goal, e.g. "In(C2,D3)^In(C3,D3)".
     * @return The logistics problem.
     */
    public static PlanningProblem logisticsProblem(String goal) {
        return logisticsProblem("In(C1,R1)^In(C2,D1)^In(C3,D2)^In(R1,D1)^Holding(R1)", goal);
    }

    /**
     * Generates a logistics problem, where a robot moves between places,
     * picking up and putting down containers to deliver them to their
     * destinations (logistics_problem of aima-python).
     * <p>
     * <pre>
     * Action(PickUp(r, c, d),
     *  PRECOND: In(r, d) ∧ In(c, d) ∧ ¬ Holding(r) ∧ Robot(r) ∧ Place(d) ∧ Container(c)
     *  EFFECT: Holding(r) ∧ ¬ In(c, d) ∧ In(c, r))
     * Action(PutDown(r, c, d),
     *  PRECOND: In(r, d) ∧ In(c, r) ∧ Holding(r) ∧ Robot(r) ∧ Place(d) ∧ Container(c)
     *  EFFECT: ¬ Holding(r) ∧ ¬ In(c, r) ∧ In(c, d))
     * Action(Move(r, from, to),
     *  PRECOND: In(r, from) ∧ Robot(r) ∧ Place(from) ∧ Place(to)
     *  EFFECT: ¬ In(r, from) ∧ In(r, to))
     * </pre>
     *
     * @param initial the In and Holding fluents of the initial state; the domain
     *                fluents Container(C1..C3), Place(D1..D3) and Robot(R1)
     *                are added.
     * @param goal    the goal.
     * @return The logistics problem.
     */
    public static PlanningProblem logisticsProblem(String initial, String goal) {
        State initialState = new State(initial + "^Container(C1)^Container(C2)^Container(C3)"
                + "^Place(D1)^Place(D2)^Place(D3)^Robot(R1)");
        Variable r = new Variable("r");
        Variable c = new Variable("c");
        Variable d = new Variable("d");
        Variable from = new Variable("from");
        Variable to = new Variable("to");
        ActionSchema pickUpAction = new ActionSchema("PickUp", new ArrayList<>(Arrays.asList(r, c, d)),
                "In(r,d)^In(c,d)^~Holding(r)^Robot(r)^Place(d)^Container(c)",
                "Holding(r)^~In(c,d)^In(c,r)");
        ActionSchema putDownAction = new ActionSchema("PutDown", new ArrayList<>(Arrays.asList(r, c, d)),
                "In(r,d)^In(c,r)^Holding(r)^Robot(r)^Place(d)^Container(c)",
                "~Holding(r)^~In(c,r)^In(c,d)");
        ActionSchema moveAction = new ActionSchema("Move", new ArrayList<>(Arrays.asList(r, from, to)),
                "In(r,from)^Robot(r)^Place(from)^Place(to)",
                "~In(r,from)^In(r,to)");
        return new PlanningProblem(initialState, Utils.parse(goal), pickUpAction, putDownAction, moveAction);
    }

    /**
     * Generates the doubles tennis problem. Artificial Intelligence A Modern
     * Approach (3rd Edition): Figure 11.10, page 427 (4th Edition: Figure
     * 18.1).<br>
     * <p>
     * <pre>
     * Actors(A, B)
     * Init(At(A, LeftBaseline) ∧ At(B, RightNet) ∧
     *      Approaching(Ball, RightBaseline) ∧ Partner(A, B) ∧ Partner(B, A))
     * Goal(Returned(Ball) ∧ (At(a, RightNet) ∨ At(a, LeftNet)))
     * Action(Hit(actor, Ball),
     *  PRECOND: Approaching(Ball, loc) ∧ At(actor, loc)
     *  EFFECT: Returned(Ball))
     * Action(Go(actor, to),
     *  PRECOND: At(actor, loc) ∧ to ≠ loc,
     *  EFFECT: At(actor, to) ∧ ¬ At(actor, loc))
     * </pre>
     * <p>
     * Figure 11.10 The doubles tennis problem. Two actors A and B are playing
     * together and can be in one of four locations: LeftBaseline,
     * RightBaseline, LeftNet, and RightNet. The ball can be returned only if a
     * player is in the right place. Note that each action must include the
     * actor as an argument.<br>
     * <br>
     * Note: the planning classes ground every variable of an action, so loc is
     * an argument of Hit(actor, loc) and Go(actor, to, loc), and the actors and
     * the locations are given by the fluents Actor(x) and Location(x) of the
     * initial state (to ≠ loc holds because different variables take
     * different constants). The goal is a conjunction of ground literals, so
     * the disjunction At(a, RightNet) ∨ At(a, LeftNet) is written as
     * At(B, RightNet), the disjunct that the joint plan of the book,
     * A: [Go(A, RightBaseline), Hit(A, Ball)] and B: [NoOp(B), NoOp(B)], keeps
     * true.
     *
     * @return The doubles tennis problem.
     */
    public static PlanningProblem doublesTennisProblem() {
        State initialState = new State("At(A,LeftBaseline)^At(B,RightNet)^Approaching(Ball,RightBaseline)"
                + "^Partner(A,B)^Partner(B,A)^Actor(A)^Actor(B)^Location(LeftBaseline)"
                + "^Location(RightBaseline)^Location(LeftNet)^Location(RightNet)");
        List<Literal> goal = Utils.parse("Returned(Ball)^At(B,RightNet)");
        Variable actor = new Variable("actor");
        Variable to = new Variable("to");
        Variable loc = new Variable("loc");
        ActionSchema hitAction = new ActionSchema("Hit", new ArrayList<>(Arrays.asList(actor, loc)),
                "Approaching(Ball,loc)^At(actor,loc)^Actor(actor)",
                "Returned(Ball)");
        ActionSchema goAction = new ActionSchema("Go", new ArrayList<>(Arrays.asList(actor, to, loc)),
                "At(actor,loc)^Actor(actor)^Location(to)",
                "At(actor,to)^~At(actor,loc)");
        ActionSchema noOpAction = new ActionSchema("NoOp", new ArrayList<>(List.of(actor)),
                "Actor(actor)",
                "");
        return new PlanningProblem(initialState, goal, hitAction, goAction, noOpAction);
    }

    /**
     * Generates go to SanFrancisco airport . Artificial Intelligence A Modern Approach (3rd Edition): Figure 11.4 page 407.<br>
     * <p>
     * <pre>
     * Refinement(Go(Home, SFO),
     * STEPS : [Drive(Home, SFOLongTermParking),
     * Shuttle(SFOLongTermParking, SFO)] )
     * Refinement(Go(Home, SFO),
     * STEPS : [Taxi (Home, SFO)] )
     * </pre>
     *
     * @return The San Francisco Airport problem.
     */
    public static PlanningProblem goHomeToSFOProblem() {
        State initialState = new State("At(Home)");
        List<Literal> goal = Utils.parse("At(SFO)");
        ActionSchema driveAction = new ActionSchema("Drive", null,
                "At(Home)",
                "~At(Home)^At(SFOLongTermParking)");
        ActionSchema shuttleAction = new ActionSchema("Shuttle", null,
                "At(SFOLongTermParking)",
                "~At(SFOLongTermParking)^At(SFO)");
        ActionSchema taxiAction = new ActionSchema("Taxi", null,
                "At(Home)",
                "~At(Home)^At(SFO)");
        return new PlanningProblem(initialState, goal, driveAction, shuttleAction, taxiAction);

    }

    /**
     * Generates the Go(Home, SFO) HLA of Figure 11.4 (4th Edition: Figure
     * 11.7), with its two refinements into the actions of the problem returned
     * by {@link #goHomeToSFOProblem()}.
     *
     * @param problem the go to San Francisco airport problem.
     * @return The Go(Home, SFO) HLA.
     */
    public static HighLevelAction getHlaGoHomeToSFO(PlanningProblem problem) {
        ActionSchema drive = findActionSchema(problem, "Drive");
        ActionSchema shuttle = findActionSchema(problem, "Shuttle");
        ActionSchema taxi = findActionSchema(problem, "Taxi");
        List<List<ActionSchema>> refinements = new ArrayList<>();
        refinements.add(new ArrayList<>(Arrays.asList(drive, shuttle)));
        refinements.add(new ArrayList<>(List.of(taxi)));
        return new HighLevelAction("Go", new ArrayList<>(Arrays.asList(new Constant("Home"), new Constant("SFO"))),
                "At(Home)", "~At(Home)^At(SFO)", refinements);
    }

    /**
     * Generates the Act HLA for a problem.
     *
     * @param problem
     * @return The Act HLA.
     */
    public static HighLevelAction getHlaAct(PlanningProblem problem) {
        List<List<ActionSchema>> refinements = new ArrayList<>();
        HighLevelAction act = new HighLevelAction("Act", null, "", "", refinements);
        for (ActionSchema primitiveAction :
                problem.getPropositionalisedActions()) {
            act.addRefinement(new ArrayList<>(Arrays.asList(primitiveAction, act)));
        }
        act.addRefinement(new ArrayList<>());
        return act;
    }

    private static ActionSchema findActionSchema(PlanningProblem problem, String name) {
        for (ActionSchema actionSchema : problem.getActionSchemas())
            if (actionSchema.getName().equals(name))
                return actionSchema;
        throw new IllegalArgumentException("No action schema named " + name);
    }
}
