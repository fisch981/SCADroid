package de.fisch981.scadroid

import de.fisch981.scadroid.ui.editor.OPENSCAD_SNIPPETS
import de.fisch981.scadroid.ui.editor.formatSnippetInsertion
import de.fisch981.scadroid.ui.i18n.EnglishStrings
import de.fisch981.scadroid.ui.i18n.GermanStrings
import de.fisch981.scadroid.viewmodel.ProjectViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorFixesTest {

    @Test
    fun testFormatSnippetInsertionAfterClosingBrace() {
        assertEquals(
            "\ncube([10, 10, 10]);",
            formatSnippetInsertion("}", "cube([10, 10, 10]);")
        )
    }

    @Test
    fun testFormatSnippetInsertionAfterSemicolonPreservesIndent() {
        assertEquals(
            "\n    sphere(r = 10);",
            formatSnippetInsertion("    cube(5);", "sphere(r = 10);")
        )
    }

    @Test
    fun testFormatSnippetInsertionInlineAfterModifier() {
        assertEquals(
            "cube([10, 10, 10]);",
            formatSnippetInsertion("color(\"green\") ", "cube([10, 10, 10]);")
        )
    }

    @Test
    fun testFormatSnippetInsertionOnEmptyLine() {
        assertEquals(
            "cube([10, 10, 10]);",
            formatSnippetInsertion("", "cube([10, 10, 10]);")
        )
    }

    @Test
    fun testEditorToolbarLocalizationAndSnippets() {
        assertTrue(GermanStrings.isGerman)
        assertFalse(EnglishStrings.isGerman)
        assertEquals("Rückgängig", GermanStrings.editorUndo)
        assertEquals("Wiederholen", GermanStrings.editorRedo)
        assertEquals("Befehle", GermanStrings.editorCommands)
        assertEquals("Undo", EnglishStrings.editorUndo)
        assertEquals("Redo", EnglishStrings.editorRedo)
        assertEquals("Commands", EnglishStrings.editorCommands)

        for (snippet in OPENSCAD_SNIPPETS) {
            assertTrue("Missing German desc for ${snippet.label}", snippet.desc.isNotBlank())
            assertTrue("Missing English descEn for ${snippet.label}", snippet.descEn.isNotBlank())
            assertEquals(snippet.desc, snippet.description(true))
            assertEquals(snippet.descEn, snippet.description(false))
        }
    }

    @Test
    fun testSampleCodeUsesProperUmlaut() {
        val sample = ProjectViewModel.DEFAULT_SAMPLE_CODE
        assertTrue(sample.contains("/* [Qualität] */"))
        assertFalse(sample.contains("Qualitaet"))
    }
}
