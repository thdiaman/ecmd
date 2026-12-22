package com.ecmd.plugin.editors;

import org.eclipse.core.filebuffers.IDocumentSetupParticipant;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IDocumentExtension3;
import org.eclipse.jface.text.rules.FastPartitioner;

/**
 * Puts the fenced-code partitioning on Markdown documents when the file buffer creates them (registered for
 * *.md and *.markdown in plugin.xml). The editor installs it itself for documents of other names.
 */
public class MarkdownDocumentSetup implements IDocumentSetupParticipant {

	@Override
	public void setup(IDocument document) {
		install(document);
	}

	/** @return true if the partitioning was installed now, false if the document already had it (or cannot have it) */
	static boolean install(IDocument document) {
		if (document instanceof IDocumentExtension3 extension
				&& extension.getDocumentPartitioner(MarkdownSourceViewerConfiguration.PARTITIONING) == null) {
			FastPartitioner partitioner = new FastPartitioner(new MarkdownPartitionScanner(),
					new String[] { MarkdownPartitionScanner.FENCED_CODE });
			extension.setDocumentPartitioner(MarkdownSourceViewerConfiguration.PARTITIONING, partitioner);
			partitioner.connect(document);
			return true;
		}
		return false;
	}
}
