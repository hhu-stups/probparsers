package de.be4.classicalb.core.parser.definitions;

import org.junit.Test;

import util.Helpers;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class DefinitionFileIdentityTest {
	private static final String PATH = "definitions/definitionFiles/";

	@Test
	public void testSameFileNameInDifferentDirectoriesForDifferentMachines() throws Exception {
		// Main.mch and sub/Sub.mch both include "Defs.def", which are two different files.
		String result = Helpers.parseFile(PATH + "sameNameInSubdirectories/Main.mch");
		assertTrue(result, result.contains("'MAXV',[],integer(none,100))"));
		assertTrue(result, result.contains("'MAXV',[],integer(none,5))"));
	}

	@Test
	public void testSameFileNameInDifferentDirectoriesForNestedDefinitionFiles() throws Exception {
		// a/A.def and b/B.def both include "Common.def", which are two different files.
		String result = Helpers.parseFile(PATH + "sameNameNested/Main.mch");
		assertTrue(result, result.contains("'A_BASE',[],integer(none,1))"));
		assertTrue(result, result.contains("'B_LIMIT',[],integer(none,10))"));
		assertFalse("B_LIMIT must be a definition call, not an identifier: " + result, result.contains("identifier(none,'B_LIMIT')"));
	}
}
