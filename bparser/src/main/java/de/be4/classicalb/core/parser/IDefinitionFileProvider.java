package de.be4.classicalb.core.parser;

public interface IDefinitionFileProvider extends IFileContentProvider {
	/**
	 * Returns already parsed definitions for the parameter (file reference) if
	 * available. If the definition file has not yet been parsed or the
	 * definitions are not available for other reasons, <code>null</code> is
	 * returned.
	 * 
	 * @param fileName key of the definition file; the parser passes the canonical path
	 *        of the resolved file (or the file name as written if it cannot be resolved)
	 * @return the already parsed definitions
	 */
	IDefinitions getDefinitions(String fileName);

	/**
	 * Stores the definitions for this file name in chache.
	 * 
	 * @param fileName key of the definition file, see {@link #getDefinitions(String)}
	 * @param definitions	the definitions to be stored
	 */
	void storeDefinition(final String fileName, final IDefinitions definitions);
}
