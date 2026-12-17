package de.be4.classicalb.core.parser.util;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class TopologicalOrderTest {
	private static Set<String> deps(String... names) {
		return new HashSet<>(Arrays.asList(names));
	}

	private static void assertTopologicallySorted(Map<String, Set<String>> dependencies, List<String> sorted) {
		for (int i = 0; i < sorted.size(); i++) {
			for (String dep : dependencies.get(sorted.get(i))) {
				int depIndex = sorted.indexOf(dep);
				assertTrue(dep + " must come before " + sorted.get(i), depIndex >= 0 && depIndex < i);
			}
		}
	}

	@Test
	public void testDiamond() {
		Map<String, Set<String>> dependencies = new HashMap<>();
		dependencies.put("top", deps("left", "right"));
		dependencies.put("left", deps("bottom"));
		dependencies.put("right", deps("bottom"));
		dependencies.put("bottom", deps());
		List<String> sorted = Utils.sortByTopologicalOrder(dependencies);
		assertEquals(4, sorted.size());
		assertTopologicallySorted(dependencies, sorted);
	}

	@Test
	public void testCyclesAndTheirDependentsAreOmitted() {
		Map<String, Set<String>> dependencies = new HashMap<>();
		dependencies.put("a", deps("b"));
		dependencies.put("b", deps("a"));
		dependencies.put("self", deps("self"));
		dependencies.put("usesCycle", deps("a", "ok"));
		dependencies.put("ok", deps());
		assertEquals(Collections.singletonList("ok"), Utils.sortByTopologicalOrder(dependencies));
	}

	@Test
	public void testDependencyOnUnknownElementIsNotSortable() {
		Map<String, Set<String>> dependencies = new HashMap<>();
		dependencies.put("a", deps("unknown"));
		dependencies.put("b", deps());
		assertEquals(Collections.singletonList("b"), Utils.sortByTopologicalOrder(dependencies));
	}

	@Test(timeout = 10_000)
	public void testLongChainIsFast() {
		final int n = 20_000;
		Map<String, Set<String>> dependencies = new HashMap<>();
		dependencies.put("d0", deps());
		for (int i = 1; i < n; i++) {
			dependencies.put("d" + i, deps("d" + (i - 1)));
		}
		List<String> sorted = Utils.sortByTopologicalOrder(dependencies);
		assertEquals(n, sorted.size());
		for (int i = 0; i < n; i++) {
			assertEquals("d" + i, sorted.get(i));
		}
	}
}
