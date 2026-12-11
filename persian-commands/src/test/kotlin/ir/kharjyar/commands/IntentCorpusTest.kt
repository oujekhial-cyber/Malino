package ir.kharjyar.commands

import org.junit.Assert.assertEquals
import org.junit.Test

/** Fixed, hand-labelled regression cases. Not an independent accuracy benchmark. */
class IntentCorpusTest {
    @Test fun frozenAdversarialExamples() {
        val engine = PersianCommandEngine()
        val stream = requireNotNull(javaClass.classLoader?.getResourceAsStream("persian-command-regression.tsv"))
        val rows = stream.bufferedReader().useLines { lines -> lines.filter { it.isNotBlank() && !it.startsWith('#') }.toList() }
        require(rows.size >= 50)
        rows.forEach { row ->
            val (expected, text) = row.split('\t', limit = 2)
            val actual = when (val result = engine.interpret(text)) {
                is CommandResult.Matched -> result.intent.id
                is CommandResult.Ambiguous -> "AMBIGUOUS"
                CommandResult.Unsupported -> "UNSUPPORTED"
            }
            assertEquals(text, expected, actual)
        }
    }
}
