# `aima-java` [![test](https://github.com/aimacode/aima-java/actions/workflows/test.yml/badge.svg)](https://github.com/aimacode/aima-java/actions/workflows/test.yml) [![Binder](https://mybinder.org/badge.svg)](https://mybinder.org/v2/gh/aimacode/aima-java/master)

Java code (JDK 8+) for the book *[Artificial Intelligence: A Modern Approach](https://aima.cs.berkeley.edu)*, 3rd edition. You can use this in conjunction with a course on AI, or for study on your own. We're looking for [solid contributors](https://github.com/aimacode/aima-java/wiki/AIMAJava-Contributing) to help.

### Getting Started Links 
  * [Overview of Project](https://github.com/aimacode/aima-java/wiki/AIMA3e-Overview)
  * [Interested in Contributing](https://github.com/aimacode/aima-java/wiki/AIMAJava-Contributing)
  * [Setting up your own workspace](https://github.com/aimacode/aima-java/wiki/AIMA3e-Workspace-Setup)
  * [Comments on architecture and design](https://github.com/aimacode/aima-java/wiki/AIMA3e-Architecture-and-Design)
  * [Demo Applications that can be run from your browser (unfortunately not up to date)](http://aimacode.github.io/aima-java/aima3e/aima3ejavademos.html) 
  * [Javadoc for the aima-core project (outdated)](http://aimacode.github.io/aima-java/aima3e/javadoc/aima-core/index.html)
  * [Download the latest official (but outdated) version  = 1.9.1 (Dec 18 2016)](https://github.com/aimacode/aima-java/releases/tag/aima3e-v1.9.1)
  * Latest Maven Information (for integration as a third party library)<br>
  
      ```
      <dependency>
          <groupId>com.googlecode.aima-java</groupId>
          <artifactId>aima-core</artifactId>
          <version>3.0.0</version>
      </dependency>
      ```

### Index of Implemented Algorithms

|Figure|Page|Name (in 3<sup>rd</sup> edition)|Code
| -------- |:--------:| :-----| :----- |
|2|34|Environment|[Environment](/aima-core/src/main/java/aima/core/agent/Environment.java)|
|2.1|35|Agent|[Agent](/aima-core/src/main/java/aima/core/agent/Agent.java)|
|2.3|36|Table-Driven-Vacuum-Agent|[TableDrivenVacuumAgent](/aima-core/src/main/java/aima/core/environment/vacuum/TableDrivenVacuumAgent.java)|
|2.7|47|Table-Driven-Agent|[TableDrivenAgentProgram](/aima-core/src/main/java/aima/core/agent/impl/aprog/TableDrivenAgentProgram.java)|
|2.8|48|Reflex-Vacuum-Agent|[ReflexVacuumAgent](/aima-core/src/main/java/aima/core/environment/vacuum/ReflexVacuumAgent.java)|
|2.10|49|Simple-Reflex-Agent|[SimpleReflexAgentProgram](/aima-core/src/main/java/aima/core/agent/impl/aprog/SimpleReflexAgentProgram.java)|
|2.12|51|Model-Based-Reflex-Agent|[ModelBasedReflexAgentProgram](/aima-core/src/main/java/aima/core/agent/impl/aprog/ModelBasedReflexAgentProgram.java)|
|3|66|Problem|[Problem](/aima-core/src/main/java/aima/core/search/framework/problem/Problem.java)|
|3.1|67|Simple-Problem-Solving-Agent|[SimpleProblemSolvingAgent](/aima-core/src/main/java/aima/core/search/agent/SimpleProblemSolvingAgent.java)|
|3.2|68|Romania|[SimplifiedRoadMapOfRomania](/aima-core/src/main/java/aima/core/environment/map/SimplifiedRoadMapOfRomania.java)|
|3.7|77|Tree-Search|[TreeSearch](/aima-core/src/main/java/aima/core/search/framework/qsearch/TreeSearch.java)|
|3.7|77|Graph-Search|[GraphSearch](/aima-core/src/main/java/aima/core/search/framework/qsearch/GraphSearch4e.java)|
|3.10|79|Node|[Node](/aima-core/src/main/java/aima/core/search/framework/Node.java)|
|3.11|82|Breadth-First-Search|[BreadthFirstSearch](/aima-core/src/main/java/aima/core/search/uninformed/BreadthFirstSearch.java)|
|3.14|84|Uniform-Cost-Search|[UniformCostSearch](/aima-core/src/main/java/aima/core/search/uninformed/UniformCostSearch.java)|
|3|85|Depth-first Search|[DepthFirstSearch](/aima-core/src/main/java/aima/core/search/uninformed/DepthFirstSearch.java)|
|3.17|88|Depth-Limited-Search|[DepthLimitedSearch](/aima-core/src/main/java/aima/core/search/uninformed/DepthLimitedSearch.java)|
|3.18|89|Iterative-Deepening-Search|[IterativeDeepeningSearch](/aima-core/src/main/java/aima/core/search/uninformed/IterativeDeepeningSearch.java)|
|3|90|Bidirectional search|[BidirectionalSearch](/aima-core/src/main/java/aima/core/search/framework/qsearch/BidirectionalSearch.java)|
|3.14 (4e)||Bidirectional-Best-First-Search|[BidirectionalBestFirstSearch](/aima-core/src/main/java/aima/core/search/uninformed/BidirectionalBestFirstSearch.java)|
|3|92|Best-First search|[BestFirstSearch](/aima-core/src/main/java/aima/core/search/informed/BestFirstSearch.java)|
|3|92|Greedy best-First search|[GreedyBestFirstSearch](/aima-core/src/main/java/aima/core/search/informed/GreedyBestFirstSearch.java)|
|3|93|A\* Search|[AStarSearch](/aima-core/src/main/java/aima/core/search/informed/AStarSearch.java)|
|3||Iterative-Deepening-A\*-Search|[IterativeDeepeningAStarSearch](/aima-core/src/main/java/aima/core/search/informed/IterativeDeepeningAStarSearch.java)|
|3.26|99|Recursive-Best-First-Search |[RecursiveBestFirstSearch](/aima-core/src/main/java/aima/core/search/informed/RecursiveBestFirstSearch.java)|
|3|101|SMA\*|[SMAStarSearch](/aima-core/src/main/java/aima/core/search/informed/SMAStarSearch.java)|
|3||Grid-Problem|[GridProblem](/aima-core/src/main/java/aima/core/environment/grid/GridProblem.java)|
|3||Pour-Problem|[PourProblem](/aima-core/src/main/java/aima/core/environment/pour/PourProblem.java)|
|3||Traveling-Salesman-Problem|[TravelingSalesmanProblem](/aima-core/src/main/java/aima/core/environment/tsp/TravelingSalesmanProblem.java)|
|4.2|122|Hill-Climbing|[HillClimbingSearch](/aima-core/src/main/java/aima/core/search/local/HillClimbingSearch.java)|
|4||Stochastic-Hill-Climbing|[StochasticHillClimbingSearch](/aima-core/src/main/java/aima/core/search/local/StochasticHillClimbingSearch.java)|
|4||First-Choice-Hill-Climbing|[FirstChoiceHillClimbingSearch](/aima-core/src/main/java/aima/core/search/local/FirstChoiceHillClimbingSearch.java)|
|4||Random-Restart-Hill-Climbing|[RandomRestartHillClimbingSearch](/aima-core/src/main/java/aima/core/search/local/RandomRestartHillClimbingSearch.java)|
|4||Peak-Finding-Problem|[PeakFindingProblem](/aima-core/src/main/java/aima/core/environment/grid/PeakFindingProblem.java)|
|4.5|126|Simulated-Annealing|[SimulatedAnnealingSearch](/aima-core/src/main/java/aima/core/search/local/SimulatedAnnealingSearch.java)|
|4||Local-Beam-Search|[LocalBeamSearch](/aima-core/src/main/java/aima/core/search/local/LocalBeamSearch.java)|
|4.8|129|Genetic-Algorithm|[GeneticAlgorithm](/aima-core/src/main/java/aima/core/search/local/GeneticAlgorithm.java)|
|4.11|136|And-Or-Graph-Search|[AndOrSearch](/aima-core/src/main/java/aima/core/search/nondeterministic/AndOrSearch.java)|
|4|147|Online search problem|[OnlineSearchProblem](/aima-core/src/main/java/aima/core/search/framework/problem/OnlineSearchProblem.java)|
|4.21|150|Online-DFS-Agent|[OnlineDFSAgent](/aima-core/src/main/java/aima/core/search/online/OnlineDFSAgent.java)|
|4.24|152|LRTA\*-Agent|[LRTAStarAgent](/aima-core/src/main/java/aima/core/search/online/LRTAStarAgent.java)|
|5.3|166|Minimax-Decision|[MinimaxSearch](/aima-core/src/main/java/aima/core/search/adversarial/MinimaxSearch.java)|
|5.7|170|Alpha-Beta-Search|[AlphaBetaSearch](/aima-core/src/main/java/aima/core/search/adversarial/AlphaBetaSearch.java)|
|5||Alpha-Beta-Cutoff-Search (H-Minimax)|[AlphaBetaCutoffSearch](/aima-core/src/main/java/aima/core/search/adversarial/AlphaBetaCutoffSearch.java)|
|5||Iterative-Deepening-Alpha-Beta|[IterativeDeepeningAlphaBetaSearch](/aima-core/src/main/java/aima/core/search/adversarial/IterativeDeepeningAlphaBetaSearch.java)|
|5||Stochastic-Game|[StochasticGame](/aima-core/src/main/java/aima/core/search/adversarial/StochasticGame.java)|
|5||Expectiminimax|[ExpectiminimaxSearch](/aima-core/src/main/java/aima/core/search/adversarial/ExpectiminimaxSearch.java)|
|5.11 (4e)||Monte-Carlo-Tree-Search|[MonteCarloTreeSearch](/aima-core/src/main/java/aima/core/search/adversarial/MonteCarloTreeSearch.java)|
|5||Random-Player|[RandomPlayer](/aima-core/src/main/java/aima/core/search/adversarial/RandomPlayer.java)|
|5||Play-Game|[GamePlay](/aima-core/src/main/java/aima/core/search/adversarial/GamePlay.java)|
|6|202|CSP|[CSP](/aima-core/src/main/java/aima/core/search/csp/CSP.java)|
|6.1|204|Map CSP|[MapCSP](/aima-core/src/main/java/aima/core/search/csp/examples/MapCSP.java)|
|6.2||Cryptarithmetic|[NaryCSPExamples](/aima-core/src/main/java/aima/core/search/csp/examples/NaryCSPExamples.java)|
|6||Map-Coloring-CSP|[MapColoringCSP](/aima-core/src/main/java/aima/core/search/csp/examples/MapColoringCSP.java)|
|6.3|209|AC-3|[AC3Strategy](/aima-core/src/main/java/aima/core/search/csp/solver/inference/AC3Strategy.java)|
|6||AC-3b|[AC3bStrategy](/aima-core/src/main/java/aima/core/search/csp/solver/inference/AC3bStrategy.java)|
|6||AC-4|[AC4Strategy](/aima-core/src/main/java/aima/core/search/csp/solver/inference/AC4Strategy.java)|
|6||Arc-Heuristics (no_arc_heuristic, dom_j_up)|[ArcHeuristic](/aima-core/src/main/java/aima/core/search/csp/solver/inference/ArcHeuristic.java)|
|6.5|215|Backtracking-Search|[AbstractBacktrackingSolver](/aima-core/src/main/java/aima/core/search/csp/solver/AbstractBacktrackingSolver.java)|
|6||MAC (Maintaining-Arc-Consistency)|[FlexibleBacktrackingSolver](/aima-core/src/main/java/aima/core/search/csp/solver/FlexibleBacktrackingSolver.java) with [AC3Strategy](/aima-core/src/main/java/aima/core/search/csp/solver/inference/AC3Strategy.java)|
|6.8|221|Min-Conflicts|[MinConflictsSolver](/aima-core/src/main/java/aima/core/search/csp/solver/MinConflictsSolver.java)|
|6.11|224|Tree-CSP-Solver|[TreeCspSolver](/aima-core/src/main/java/aima/core/search/csp/solver/TreeCspSolver.java)|
|6||N-ary-CSP|[NaryCSP](/aima-core/src/main/java/aima/core/search/csp/NaryCSP.java)|
|6||N-ary-Constraint|[NaryConstraint](/aima-core/src/main/java/aima/core/search/csp/NaryConstraint.java)|
|6||AC-Solver (GAC, domain splitting)|[ACSolver](/aima-core/src/main/java/aima/core/search/csp/solver/ACSolver.java)|
|6||AC-Search-Solver|[ACSearchSolver](/aima-core/src/main/java/aima/core/search/csp/solver/ACSearchSolver.java)|
|6||GAC-Heuristics (no_heuristic, sat_up)|[GacHeuristic](/aima-core/src/main/java/aima/core/search/csp/solver/GacHeuristic.java)|
|6||Sudoku|[SudokuCSP](/aima-core/src/main/java/aima/core/search/csp/examples/SudokuCSP.java)|
|6||Zebra|[ZebraCSP](/aima-core/src/main/java/aima/core/search/csp/examples/ZebraCSP.java)|
|6||Crossword|[CrosswordCSP](/aima-core/src/main/java/aima/core/search/csp/examples/CrosswordCSP.java)|
|6||Kakuro|[KakuroCSP](/aima-core/src/main/java/aima/core/search/csp/examples/KakuroCSP.java)|
|7|235|Knowledge Base|[KnowledgeBase](/aima-core/src/main/java/aima/core/logic/propositional/kb/KnowledgeBase.java)|
|7.1|236|KB-Agent|[KBAgent](/aima-core/src/main/java/aima/core/logic/propositional/agent/KBAgent.java)|
|7.7|244|Propositional-Logic-Sentence|[Sentence](/aima-core/src/main/java/aima/core/logic/propositional/parsing/ast/Sentence.java)|
|7.10|248|TT-Entails|[TTEntails](/aima-core/src/main/java/aima/core/logic/propositional/inference/TTEntails.java)|
|7|253|Convert-to-CNF|[ConvertToCNF](/aima-core/src/main/java/aima/core/logic/propositional/transformations/ConvertToCNF.java)|
|7.12|255|PL-Resolution|[PLResolution](/aima-core/src/main/java/aima/core/logic/propositional/inference/PLResolution.java)|
|7.15|258|PL-FC-Entails?|[PLFCEntails](/aima-core/src/main/java/aima/core/logic/propositional/inference/PLFCEntails.java)|
|7.17|261|DPLL-Satisfiable?|[DPLL](/aima-core/src/main/java/aima/core/logic/propositional/inference/DPLL.java)|
|7.17|261|DPLL branching heuristics (MOMS, MOMSF, POSIT, ZM, DLIS, DLCS, JW, JW2)|[BranchingHeuristics](/aima-core/src/main/java/aima/core/logic/propositional/inference/BranchingHeuristics.java)|
|7|263|CDCL|[CDCL](/aima-core/src/main/java/aima/core/logic/propositional/inference/CDCL.java)|
|7|263|Two-Watched-Literals|[TwoWLClauseDatabase](/aima-core/src/main/java/aima/core/logic/propositional/inference/TwoWLClauseDatabase.java)|
|7|263|Restart strategies (Luby, Glucose)|[RestartStrategies](/aima-core/src/main/java/aima/core/logic/propositional/inference/RestartStrategies.java)|
|7.18|263|WalkSAT|[WalkSAT](/aima-core/src/main/java/aima/core/logic/propositional/inference/WalkSAT.java)|
|7|264|Map-Coloring-SAT|[MapColoringSAT](/aima-core/src/main/java/aima/core/logic/propositional/inference/MapColoringSAT.java)|
|7.20|270|Hybrid-Wumpus-Agent|[HybridWumpusAgent](/aima-core/src/main/java/aima/core/environment/wumpusworld/HybridWumpusAgent.java)|
|7.22|272|SATPlan|[SATPlan](/aima-core/src/main/java/aima/core/logic/propositional/inference/SATPlan.java)|
|9|323|Subst|[SubstVisitor](/aima-core/src/main/java/aima/core/logic/fol/SubstVisitor.java)|
|9.1|328|Unify|[Unifier](/aima-core/src/main/java/aima/core/logic/fol/Unifier.java)|
|9.1|328|Unify (Martelli-Montanari)|[MartelliMontanariUnifier](/aima-core/src/main/java/aima/core/logic/fol/MartelliMontanariUnifier.java)|
|9.3|332|FOL-FC-Ask|[FOLFCAsk](/aima-core/src/main/java/aima/core/logic/fol/inference/FOLFCAsk.java)|
|9.6|338|FOL-BC-Ask|[FOLBCAsk](/aima-core/src/main/java/aima/core/logic/fol/inference/FOLBCAsk.java)|
|9.8|341|Append|[Append](/aima-core/src/main/java/aima/core/logic/fol/inference/compiled/Append.java)|
|9|345|CNF|[CNFConverter](/aima-core/src/main/java/aima/core/logic/fol/CNFConverter.java)|
|9|347|Resolution|[FOLTFMResolution](/aima-core/src/main/java/aima/core/logic/fol/inference/FOLTFMResolution.java)|
|9|354|Demodulation|[Demodulation](/aima-core/src/main/java/aima/core/logic/fol/inference/Demodulation.java)|
|9|354|Paramodulation|[Paramodulation](/aima-core/src/main/java/aima/core/logic/fol/inference/Paramodulation.java)|
|9|345|Subsumption|[SubsumptionElimination](/aima-core/src/main/java/aima/core/logic/fol/SubsumptionElimination.java)|
|10.1|369|Air-Cargo-Transport-Problem|[PlanningProblemFactory](/aima-core/src/main/java/aima/core/logic/planning/PlanningProblemFactory.java)|
|10.2|370|Spare-Tire-Problem|[PlanningProblemFactory](/aima-core/src/main/java/aima/core/logic/planning/PlanningProblemFactory.java)|
|10.3|371|Blocks-World|[PlanningProblemFactory](/aima-core/src/main/java/aima/core/logic/planning/PlanningProblemFactory.java)|
|10.7|380|Have-Cake-And-Eat-Cake-Too-Problem|[PlanningProblemFactory](/aima-core/src/main/java/aima/core/logic/planning/PlanningProblemFactory.java)|
|10|379|Forward-State-Space-Search|[ForwardStateSpaceSearchProblem](/aima-core/src/main/java/aima/core/logic/planning/ForwardStateSpaceSearchProblem.java)|
|10|380|Backward-State-Space-Search|[BackwardStateSpaceSearchProblem](/aima-core/src/main/java/aima/core/logic/planning/BackwardStateSpaceSearchProblem.java)|
|10|382|Max-Level-Heuristic|[MaxLevelHeuristic](/aima-core/src/main/java/aima/core/logic/planning/MaxLevelHeuristic.java)|
|10.9|383|Graphplan|[GraphPlan](/aima-core/src/main/java/aima/core/logic/planning/GraphPlanAlgorithm.java)|
|10|383|Linearize|[Linearize](/aima-core/src/main/java/aima/core/logic/planning/Linearize.java)|
|10|387|SATPlan (planning problem)|[SATPlanner](/aima-core/src/main/java/aima/core/logic/planning/SATPlanner.java)|
|10|390|CSPlan|[CSPlan](/aima-core/src/main/java/aima/core/logic/planning/CSPlan.java)|
|10.13|389|Partial-Order-Planner|[PartialOrderPlanner](/aima-core/src/main/java/aima/core/logic/planning/PartialOrderPlanner.java)|
|11.1|402|Job-Shop-Scheduling-Problem|[JobShopSchedulingProblem](/aima-core/src/main/java/aima/core/logic/planning/scheduling/JobShopSchedulingProblem.java)|
|11.4|407|Refinement-High-Level-Actions|[HighLevelAction](/aima-core/src/main/java/aima/core/logic/planning/hierarchicalsearch/HighLevelAction.java)|
|11.5|409|Hierarchical-Search|[HierarchicalSearchAlgorithm](/aima-core/src/main/java/aima/core/logic/planning/hierarchicalsearch/HierarchicalSearchAlgorithm.java)|
|11.8|414|Angelic-Search|[AngelicSearchAlgorithm](/aima-core/src/main/java/aima/core/logic/planning/hierarchicalsearch/AngelicSearchAlgorithm.java)|
|11.10|427|Doubles-Tennis-Problem|[PlanningProblemFactory](/aima-core/src/main/java/aima/core/logic/planning/PlanningProblemFactory.java)|
|11.8|414|Angelic-Search|---|
|11.10||Doubles-Tennis-Problem|[MultiagentPlanningProblemFactory](/aima-core/src/main/java/aima/core/logic/planning/MultiagentPlanningProblemFactory.java)|
|13.1|484|DT-Agent|[DT-Agent](/aima-core/src/main/java/aima/core/agent/DTAgent.java)|
|13|484|Probability-Model|[ProbabilityModel](/aima-core/src/main/java/aima/core/probability/ProbabilityModel.java)|
|13|487|Probability-Distribution|[ProbabilityDistribution](/aima-core/src/main/java/aima/core/probability/ProbabilityDistribution.java)|
|13|490|Full-Joint-Distribution|[FullJointDistributionModel](/aima-core/src/main/java/aima/core/probability/full/FullJointDistributionModel.java)|
|13|490|Enumerate-Joint-Ask|[FullJointDistribution](/aima-core/src/main/java/aima/core/probability/full/FullJointDistribution.java)|
|14|510|Bayesian Network|[BayesianNetwork](/aima-core/src/main/java/aima/core/probability/bayes/BayesianNetwork.java)|
|14.9|525|Enumeration-Ask|[EnumerationAsk](/aima-core/src/main/java/aima/core/probability/bayes/exact/EnumerationAsk.java)|
|14.11|528|Elimination-Ask|[EliminationAsk](/aima-core/src/main/java/aima/core/probability/bayes/exact/EliminationAsk.java)|
|14.13|531|Prior-Sample|[PriorSample](/aima-core/src/main/java/aima/core/probability/bayes/approx/PriorSample.java)|
|14.14|533|Rejection-Sampling|[RejectionSampling](/aima-core/src/main/java/aima/core/probability/bayes/approx/RejectionSampling.java)|
|14.15|534|Likelihood-Weighting|[LikelihoodWeighting](/aima-core/src/main/java/aima/core/probability/bayes/approx/LikelihoodWeighting.java)|
|14.16|537|GIBBS-Ask|[GibbsAsk](/aima-core/src/main/java/aima/core/probability/bayes/approx/GibbsAsk.java)|
|14||Hybrid-Bayesian-Network|[ContinuousBayesNode](/aima-core/src/main/java/aima/core/probability/bayes/hybrid/ContinuousBayesNode.java)|
|14||Read-BIF|[BIFReader](/aima-core/src/main/java/aima/core/probability/bayes/BIFReader.java)|
|15.4|576|Forward-Backward|[ForwardBackward](/aima-core/src/main/java/aima/core/probability/temporal/generic/ForwardBackward.java)|
|15|578|Hidden Markov Model|[HiddenMarkovModel](/aima-core/src/main/java/aima/core/probability/hmm/HiddenMarkovModel.java)|
|15.6|580|Fixed-Lag-Smoothing|[FixedLagSmoothing](/aima-core/src/main/java/aima/core/probability/hmm/exact/FixedLagSmoothing.java)|
|15||Viterbi|[Viterbi](/aima-core/src/main/java/aima/core/probability/hmm/exact/Viterbi.java)|
|15||Kalman-Filter|[KalmanFilter](/aima-core/src/main/java/aima/core/probability/kalman/KalmanFilter.java)|
|15||DBN-Unrolling|[DBNUnrolling](/aima-core/src/main/java/aima/core/probability/bayes/exact/DBNUnrolling.java)|
|15|590|Dynamic Bayesian Network|[DynamicBayesianNetwork](/aima-core/src/main/java/aima/core/probability/bayes/DynamicBayesianNetwork.java)|
|15.17|598|Particle-Filtering|[ParticleFiltering](/aima-core/src/main/java/aima/core/probability/bayes/approx/ParticleFiltering.java)|
|15.5 (4e)||OUPM|[CitationWorld](/aima-core/src/main/java/aima/core/probability/programming/CitationWorld.java)|
|15.6 (4e)||Net-Visa|[SeismicWorld](/aima-core/src/main/java/aima/core/probability/programming/SeismicWorld.java)|
|15.9 (4e)||Radar|[RadarWorld](/aima-core/src/main/java/aima/core/probability/programming/RadarWorld.java)|
|15.11 (4e)||Generate-Image|[GenerateImage](/aima-core/src/main/java/aima/core/probability/programming/GenerateImage.java)|
|15.15 (4e)||Generate-Markov-Letters|[GenerateMarkovLetters](/aima-core/src/main/java/aima/core/probability/programming/GenerateMarkovLetters.java)|
|16.9|632|Information-Gathering-Agent|[InformationGatheringAgent](/aima-core/src/main/java/aima/core/probability/InformationGatheringAgent.java)|
|17|647|Markov Decision Process|[MarkovDecisionProcess](/aima-core/src/main/java/aima/core/probability/mdp/MarkovDecisionProcess.java)|
|17.4|653|Value-Iteration|[ValueIteration](/aima-core/src/main/java/aima/core/probability/mdp/search/ValueIteration.java)|
|17.7|657|Policy-Iteration|[PolicyIteration](/aima-core/src/main/java/aima/core/probability/mdp/search/PolicyIteration.java)|
|17.9|663|POMDP-Value-Iteration|[POMDPValueIteration](/aima-core/src/main/java/aima/core/probability/mdp/search/POMDPValueIteration.java)|
|17||Dynamic-Decision-Network|[DynamicDecisionNetwork](/aima-core/src/main/java/aima/core/probability/mdp/search/DynamicDecisionNetwork.java)|
|18.2 (4e)||Iterated-Dominance|[NormalFormGame](/aima-core/src/main/java/aima/core/gametheory/NormalFormGame.java)|
|18.2 (4e)||Pure-Nash-Equilibria|[NormalFormGame](/aima-core/src/main/java/aima/core/gametheory/NormalFormGame.java)|
|18.2 (4e)||Zero-Sum-Game (LP)|[NormalFormGame](/aima-core/src/main/java/aima/core/gametheory/NormalFormGame.java)|
|18.3 (4e)||Shapley-Value|[CooperativeGame](/aima-core/src/main/java/aima/core/gametheory/CooperativeGame.java)|
|18.3 (4e)||Core|[CooperativeGame](/aima-core/src/main/java/aima/core/gametheory/CooperativeGame.java)|
|18.4 (4e)||Voting (plurality, Borda, Condorcet)|[SocialChoice](/aima-core/src/main/java/aima/core/gametheory/SocialChoice.java)|
|18.4 (4e)||Vickrey-Auction|[Mechanisms](/aima-core/src/main/java/aima/core/gametheory/Mechanisms.java)|
|18.4.1 (4e)||Contract-Net-Protocol|[Mechanisms](/aima-core/src/main/java/aima/core/gametheory/Mechanisms.java)|
|18.4.4 (4e)||Alternating-Offers-Bargaining|[Mechanisms](/aima-core/src/main/java/aima/core/gametheory/Mechanisms.java)|
|18.5|702|Decision-Tree-Learning|[DecisionTreeLearner](/aima-core/src/main/java/aima/core/learning/learners/DecisionTreeLearner.java)|
|18.8|710|Cross-Validation-Wrapper|[CrossValidation](/aima-core/src/main/java/aima/core/learning/inductive/CrossValidation.java)|
|18.11|717|Decision-List-Learning|[DecisionListLearner](/aima-core/src/main/java/aima/core/learning/learners/DecisionListLearner.java)|
|18.24|734|Back-Prop-Learning|[BackPropLearning](/aima-core/src/main/java/aima/core/learning/neural/BackPropLearning.java)|
|18.34|751|AdaBoost|[AdaBoostLearner](/aima-core/src/main/java/aima/core/learning/learners/AdaBoostLearner.java)|
|18||K-Nearest-Neighbors|[KNearestNeighborsLearner](/aima-core/src/main/java/aima/core/learning/numeric/KNearestNeighborsLearner.java)|
|18||Linear-Regression|[LinearRegression](/aima-core/src/main/java/aima/core/learning/numeric/LinearRegression.java)|
|18||Logistic-Regression|[LogisticRegression](/aima-core/src/main/java/aima/core/learning/numeric/LogisticRegression.java)|
|18||Perceptron|[PerceptronLearner](/aima-core/src/main/java/aima/core/learning/neural/PerceptronLearner.java)|
|18||Neural-Network-Learner (back-propagation)|[NeuralNetworkLearner](/aima-core/src/main/java/aima/core/learning/neural/NeuralNetworkLearner.java)|
|18||Support-Vector-Machine (SMO)|[SVC](/aima-core/src/main/java/aima/core/learning/numeric/SVC.java)|
|18||Support-Vector-Regression|[SVR](/aima-core/src/main/java/aima/core/learning/numeric/SVR.java)|
|18||Ensemble-Learning|[EnsembleLearner](/aima-core/src/main/java/aima/core/learning/learners/EnsembleLearner.java)|
|18||Random-Forest|[RandomForestLearner](/aima-core/src/main/java/aima/core/learning/learners/RandomForestLearner.java)|
|18||Weighted-Replicate|[ReplicatedWeightedLearner](/aima-core/src/main/java/aima/core/learning/learners/ReplicatedWeightedLearner.java)|
|19.2|771|Current-Best-Learning|[CurrentBestLearning](/aima-core/src/main/java/aima/core/learning/knowledge/CurrentBestLearning.java)|
|19.3|773|Version-Space-Learning|[VersionSpaceLearning](/aima-core/src/main/java/aima/core/learning/knowledge/VersionSpaceLearning.java)|
|19.8|786|Minimal-Consistent-Det|[MinimalConsistentDet](/aima-core/src/main/java/aima/core/learning/knowledge/MinimalConsistentDet.java)|
|19.12|793|FOIL|[FOIL](https://github.com/aimacode/aima-java/blob/master/aima-core/src/main/java/aima/core/learning/knowledge/FOIL.java)|
|20||Naive-Bayes|[NaiveBayesLearner](/aima-core/src/main/java/aima/core/learning/learners/NaiveBayesLearner.java)|
|20||Gaussian-Naive-Bayes|[GaussianNaiveBayesLearner](/aima-core/src/main/java/aima/core/learning/numeric/GaussianNaiveBayesLearner.java)|
|20||Counting-Probability-Distribution|[CountingProbDist](/aima-core/src/main/java/aima/core/probability/util/CountingProbDist.java)|
|20||EM (Mixture of Gaussians)|[GaussianMixtureEM](/aima-core/src/main/java/aima/core/learning/unsupervised/GaussianMixtureEM.java)|
|20||EM (Bayes net hidden variable)|[NaiveBayesEM](/aima-core/src/main/java/aima/core/learning/unsupervised/NaiveBayesEM.java)|
|20||Baum-Welch|[BaumWelch](/aima-core/src/main/java/aima/core/probability/hmm/learning/BaumWelch.java)|
|21.1 (4e)||Dense-Network (back-propagation)|[DenseNetwork](/aima-core/src/main/java/aima/core/learning/deep/DenseNetwork.java)|
|21 (4e)||Stochastic-Gradient-Descent|[StochasticGradientDescent](/aima-core/src/main/java/aima/core/learning/deep/StochasticGradientDescent.java)|
|21 (4e)||Adam|[Adam](/aima-core/src/main/java/aima/core/learning/deep/Adam.java)|
|21.3 (4e)||Convolution, Pooling, Batch-Normalization|[ConvLayer1D](/aima-core/src/main/java/aima/core/learning/deep/ConvLayer1D.java)|
|21.2|834|Passive-ADP-Agent|[PassiveADPAgent](/aima-core/src/main/java/aima/core/learning/reinforcement/agent/PassiveADPAgent.java)|
|21.4|837|Passive-TD-Agent|[PassiveTDAgent](/aima-core/src/main/java/aima/core/learning/reinforcement/agent/PassiveTDAgent.java)|
|21.8|844|Q-Learning-Agent|[QLearningAgent](/aima-core/src/main/java/aima/core/learning/reinforcement/agent/QLearningAgent.java)|
|21||Passive-DUE-Agent|[PassiveDUEAgent](/aima-core/src/main/java/aima/core/learning/reinforcement/agent/PassiveDUEAgent.java)|
|21||SARSA-Agent|[SARSAAgent](/aima-core/src/main/java/aima/core/learning/reinforcement/agent/SARSAAgent.java)|
|22.1|871|HITS|[HITS](/aima-core/src/main/java/aima/core/nlp/ranking/HITS.java)|
|22.1|871|HITS (aima-python)|[ConvergentHITS](/aima-core/src/main/java/aima/core/nlp/ranking/ConvergentHITS.java)|
|22||N-Gram-Word-Model|[NgramWordModel](/aima-core/src/main/java/aima/core/nlp/text/NgramWordModel.java)|
|22||N-Gram-Char-Model|[NgramCharModel](/aima-core/src/main/java/aima/core/nlp/text/NgramCharModel.java)|
|22||Viterbi-Segmentation|[ViterbiSegmentation](/aima-core/src/main/java/aima/core/nlp/text/ViterbiSegmentation.java)|
|22||IR-System|[IRSystem](/aima-core/src/main/java/aima/core/nlp/text/IRSystem.java)|
|22||Shift-Decoder|[ShiftDecoder](/aima-core/src/main/java/aima/core/nlp/text/ShiftDecoder.java)|
|22||Permutation-Decoder|[PermutationDecoder](/aima-core/src/main/java/aima/core/nlp/text/PermutationDecoder.java)|
|22||Grammar|[Grammar](/aima-core/src/main/java/aima/core/nlp/parsing/Grammar.java)|
|23||Probabilistic-Grammar|[ProbGrammar](/aima-core/src/main/java/aima/core/nlp/parsing/ProbGrammar.java)|
|22||Chart-Parse|[Chart](/aima-core/src/main/java/aima/core/nlp/parsing/Chart.java)|
|23||Parsing-As-Search (A*, beam)|[TextParsing](/aima-core/src/main/java/aima/core/nlp/parsing/TextParsing.java)|
|23.5|894|CYK-Parse|[CYK](/aima-core/src/main/java/aima/core/nlp/parsing/CYK.java)|
|23.6|895|Sentence-Tree|[Treebank](/aima-core/src/main/java/aima/core/nlp/parsing/Treebank.java)|
|24||Edge-Detection|[ImageProcessing](/aima-core/src/main/java/aima/core/perception/ImageProcessing.java)|
|24||Histogram-Of-Oriented-Gradients|[ImageProcessing](/aima-core/src/main/java/aima/core/perception/ImageProcessing.java)|
|24||Optical-Flow (sum of squared differences)|[ImageProcessing](/aima-core/src/main/java/aima/core/perception/ImageProcessing.java)|
|24||Segmentation (contours, k-means, minimum cut)|[Segmentation](/aima-core/src/main/java/aima/core/perception/Segmentation.java)|
|24||ROI-Pooling|[Segmentation](/aima-core/src/main/java/aima/core/perception/Segmentation.java)|
|25.9|982|Monte-Carlo-Localization|[MonteCarloLocalization](/aima-core/src/main/java/aima/core/robotics/MonteCarloLocalization.java)|
|29.1|1062|Powers-Of-2|[PowersOf2](/aima-core/src/main/java/aima/core/util/PowersOf2.java)|

### Index of implemented notebooks
|Chapter No|Name |Status (in 3<sup>rd</sup> edition)|Status (in 4<sup>th</sup> edition)
| -------- |:--------:| :-----| :----- |
|3| [Solving Problems by Searching](https://github.com/aimacode/aima-java/blob/master/notebooks/ClassicalSearch.ipynb)| In Progress| Not started|
|6| [Constraint Satisfaction Problems](https://github.com/aimacode/aima-java/blob/master/notebooks/ProbabilisticReasoning.ipynb) |In Progress|---|
|12| [Knowledge Representation](https://github.com/aimacode/aima-java/blob/master/notebooks/KnowledgeRepresentation.ipynb)|Done|---|
|13| [Quantifying Uncertainty](https://github.com/aimacode/aima-java/blob/master/notebooks/QuantifyingUncertainty.ipynb) |Done | --- |
|14| [Probabilistic Reasoning](https://github.com/aimacode/aima-java/blob/master/notebooks/ProbabilisticReasoning.ipynb)|In Progress| ---|


Before starting to work on a new notebook:
1. Open a new issue with the following heading: **Notebook: Chapter Name - Version **. Check that the issue is not assigned to anyone.
2. Mention a topics list of what you will be implementing in the notebook for that particular chapter. You can iteratively refine the list once you start working.
3. Start a discussion on what can go in that particular notebook.


###  "---" indicates algorithms yet to be implemented.

### Index of data structures
Here is a table of the data structures yet to be implemented.

|Fig|Page|Name (in book)|Code|
| -------- |:--------:| :-----| :----- |
|23.6|895|SENTENCE-TREE|---|
|9.8|341|Append|---|
|10.1|369|AIR-CARGO-TRANSPORT-PROBLEM|---|
|10.2|370|SPARE-TIRE-PROBLEM|---|
|10.3|371|BLOCKS-WORLD |---|
|10.7|380|HAVE-CAKE-AND-EAT-CAKE-TOO-PROBLEM|---|
|11.1|402|JOB-SHOP-SCHEDULING-PROBLEM|---|
|11.4|407|REFINEMENT-HIGH-LEVEL-ACTIONS|---|
|29.1|1062|POWERS-OF-2|---|

## Other aimacode projects

[`aima-python`](https://github.com/aimacode/aima-python) · [`aima-csharp`](https://github.com/aimacode/aima-csharp) · [`aima-scala`](https://github.com/aimacode/aima-scala) · [`aima-julia`](https://github.com/aimacode/aima-julia) · [`aima-lisp`](https://github.com/aimacode/aima-lisp) · [`aima-javascript`](https://github.com/aimacode/aima-javascript) · [`aima-pseudocode`](https://github.com/aimacode/aima-pseudocode) · [`aima-exercises`](https://github.com/aimacode/aima-exercises) · [`aima-data`](https://github.com/aimacode/aima-data) · [`aima-glossary`](https://github.com/aimacode/aima-glossary)
