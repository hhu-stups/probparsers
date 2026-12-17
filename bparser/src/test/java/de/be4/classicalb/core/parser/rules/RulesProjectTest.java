package de.be4.classicalb.core.parser.rules;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import de.prob.prolog.output.PrologTermStringOutput;

import org.junit.Test;

public class RulesProjectTest {

	private static RulesProject checkProject(String mainMachine, String... referencedMachines) {
		RulesProject p = new RulesProject();
		p.parseRulesMachines(mainMachine, referencedMachines);
		p.checkAndTranslateProject();
		assertEquals(0, p.getBExceptionList().size());
		return p;
	}

	private static void assertDependsOn(RulesProject p, String operation, String... computations) {
		Set<String> expected = new HashSet<>(Arrays.asList(computations));
		Set<String> actual = new HashSet<>();
		for (AbstractOperation op : p.getOperationsMap().get(operation).getRequiredDependencies()) {
			actual.add(op.getName());
		}
		assertEquals(expected, actual);
	}

	@Test
	public void testRuleDependencies() {
		String testMachine = "RULES_MACHINE Test OPERATIONS\n";
		testMachine += "COMPUTATION c1 DEPENDS_ON_RULE r1 BODY DEFINE x2 TYPE POW(INTEGER) VALUE x1 END END;\n";
		testMachine += "RULE r1 BODY VAR foo IN foo := x1 END;RULE_FAIL COUNTEREXAMPLE \"never\" END END;\n";
		testMachine += "COMPUTATION c2 BODY DEFINE x3 TYPE POW(INTEGER) VALUE x1 \\/ x2  END END;\n";
		testMachine += "COMPUTATION c3 BODY DEFINE x1 TYPE POW(INTEGER) VALUE {} END END\n";
		testMachine += "END";
		RulesProject p = checkProject(testMachine);
		AbstractOperation abstractOperation = p.getOperationsMap().get("c2");
		List<AbstractOperation> deps = abstractOperation.getSortedListOfTransitiveDependencies();
		assertEquals("c3", deps.get(0).getOriginalName());
		assertEquals("r1", deps.get(1).getOriginalName());
		assertEquals("c1", deps.get(2).getOriginalName());
	}

	@Test
	public void testUncheckedMessageCreatesImplicitDependency() {
		String testMachine = "RULES_MACHINE Test OPERATIONS\n"
				+ "COMPUTATION c BODY DEFINE v TYPE POW(INTEGER) VALUE {1} END END;\n"
				+ "RULE r BODY RULE_FORALL x WHERE x : 1..3 EXPECT x > 0 UNCHECKED v COUNTEREXAMPLE \"fail\" END END\n"
				+ "END";
		RulesProject p = checkProject(testMachine);
		assertDependsOn(p, "r", "c");
	}

	@Test
	public void testDefinitionUsingVariableOfComputationCreatesDependency() {
		RulesProject p = checkProject("RULES_MACHINE Test DEFINITIONS V_SIZE == card(v) OPERATIONS\n"
				+ "COMPUTATION c BODY DEFINE v TYPE POW(INTEGER) VALUE {1} END END;\n"
				+ "COMPUTATION c2 BODY DEFINE w TYPE POW(INTEGER) VALUE {V_SIZE} END END;\n"
				+ "RULE r BODY RULE_FAIL WHEN V_SIZE > 1 COUNTEREXAMPLE \"fail\" END END\n"
				+ "END");
		assertDependsOn(p, "r", "c");
		assertDependsOn(p, "c2", "c");
	}

	@Test
	public void testNestedDefinitionsWithParametersCreateDependency() {
		RulesProject p = checkProject("RULES_MACHINE Test DEFINITIONS\n"
				+ "WITH_V(a) == a \\/ v; WITH_V_AND_ONE == WITH_V({1}); SHADOWED(v) == v;\n"
				+ "IS_SMALL(s) == card(WITH_V_AND_ONE \\/ s) < 10\n"
				+ "OPERATIONS\n"
				+ "COMPUTATION c BODY DEFINE v TYPE POW(INTEGER) VALUE {1} END END;\n"
				+ "RULE r1 BODY RULE_FAIL WHEN not(IS_SMALL({2})) COUNTEREXAMPLE \"fail\" END END;\n"
				+ "RULE r2 BODY RULE_FAIL WHEN SHADOWED({2}) = {} COUNTEREXAMPLE \"fail\" END END;\n"
				+ "COMPUTATION c3 BODY DEFINE w TYPE POW(BOOL) VALUE {bool(IS_SMALL({}))} END END\n"
				+ "END");
		assertDependsOn(p, "r1", "c");
		assertDependsOn(p, "r2");
		assertDependsOn(p, "c3", "c");
	}

	@Test
	public void testDefinitionOfReferencedMachineUsingVariableOfComputationCreatesDependency() throws Exception {
		// DefinitionMain uses V_SIZE of DefinitionDefs, which uses the variable v of computation c in DefinitionComp
		RulesProject p = new RulesProject();
		p.parseProject(new File(getClass().getResource("/rules/project/references/definitions/DefinitionMain.rmch").toURI()));
		p.checkAndTranslateProject();
		assertEquals(0, p.getBExceptionList().size());
		assertDependsOn(p, "r", "c");
		PrologTermStringOutput pout = new PrologTermStringOutput();
		p.printProjectAsPrologTerm(pout);
		assertTrue(pout.toString().contains("equal(none,identifier(none,c),string(none,'EXECUTED'))"));
	}

	@Test
	public void testBoundIdentifierDoesNotCreateImplicitDependency() {
		String testMachine = "RULES_MACHINE Test OPERATIONS\n"
				+ "COMPUTATION c BODY DEFINE y TYPE POW(INTEGER) VALUE {1} END END;\n"
				+ "RULE r BODY RULE_FAIL y WHEN y : 1..3 COUNTEREXAMPLE \"fail\" END END\n"
				+ "END";
		RulesProject p =  checkProject(testMachine);
		assertDependsOn(p, "r");
	}

	@Test
	public void testBoundIdentifierWithNameOfLaterDefinedVariable() throws Exception {
		// the bound variable y of the set comprehension is not the variable y defined afterwards
		final String testMachine = "RULES_MACHINE Test OPERATIONS\n"
				+ "COMPUTATION c BODY DEFINE a TYPE POW(INTEGER) VALUE {y | y : 1..3} END; DEFINE y TYPE POW(INTEGER) VALUE {1} END END END";
		RulesUtil.getRulesProjectAsPrologTerm(testMachine);
	}

	@Test
	public void testOperationsMapWithReplacementChain() {
		String testMachine = "RULES_MACHINE Test OPERATIONS\n"
				+ "RULE r1 BODY RULE_FAIL COUNTEREXAMPLE \"very_old\" END END;\n"
				+ "RULE r2 REPLACES r1 BODY RULE_FAIL COUNTEREXAMPLE \"old\" END END;\n"
				+ "RULE r3 REPLACES r2 BODY RULE_FAIL COUNTEREXAMPLE \"new\" END END\n"
				+ "END";
		RulesProject p = checkProject(testMachine);
		assertEquals(1, p.getOperationsMap().size());
		RuleOperation r1 = (RuleOperation) p.getOperationsMap().get("r1");
		assertEquals("r3", r1.getOriginalName());
		assertEquals("r1_Counterexamples", r1.getCounterExampleVariableName());
	}

}
