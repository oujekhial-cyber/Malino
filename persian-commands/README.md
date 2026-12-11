# Persian command intents (standalone Kotlin/JVM)

An offline rule-based intent classifier, independent of Android, Vosk, financial
storage, navigation, and network APIs. Include this module in another Gradle
project or compile the sources as a Kotlin/JVM library. When copying this module
into another Gradle build, replace the version-catalog plugin and test dependency
aliases with that build's Kotlin JVM plugin and JUnit configuration. Use
`PersianCommandEngine` and inspect `CommandResult.Matched`, `Ambiguous`, or `Unsupported`.
`PersianCommandEngine(customRules)` accepts an application-specific catalog.
The bundled catalog combines explicit subject and action phrases; it is not an
LLM and its output is not a guarantee of meaning. `Matched.original` preserves
input for a separate slot/amount/date/account parser. Do not infer currencies,
dates, direction, identity or account from the intent ID. Never silently perform
financial, destructive or settings changes: the host must validate slots and
ask for confirmation. The classifier does not execute, persist, or send anything.

The KharjYar adapter currently connects navigation, a subset of settings and
supported feature drafts to existing app workflows. Other intents, including
checks and loans without an explicit direction, are classified but not newly
executed by this adapter. Explicit check, debt, loan, and installment intents
can open the existing draft workflows; missing amounts still require user input. Existing transaction and setting parsers remain in use.
Test with target users, accents, false positives and negations before deployment;
rule matches and the available catalog are not a measure of accuracy.

Example:

```kotlin
val engine = PersianCommandEngine()
when (val result = engine.interpret("چک ها رو نشون بده")) {
    is CommandResult.Matched -> println(result.intent.id) // navigate.checks
    is CommandResult.Ambiguous -> println("لطفاً دقیق‌تر بگویید")
    CommandResult.Unsupported -> println("این فرمان شناخته نشد")
}
```

## Safety and evaluation

`Matched.evidence` records the normalized subject and action which triggered a
match. It is not a probability or a confidence score. Negated, hypothetical,
question-form, multi-action and overlapping intent inputs are conservatively
rejected or require clarification. These checks cannot understand all Persian
constructions and must not be used as a security boundary. Each host must apply
safety checks before its own legacy and remote fallbacks as well.

`src/test/resources/persian-command-regression.tsv` contains hand-labelled
positive, negative and ambiguous examples used for repeatable regression tests;
it is not a representative held-out user dataset. Do not report a real-world
accuracy percentage from it. Evaluate separately on consented, representative
speech transcripts and devices, measure unsafe false positives and abstentions,
and review financial values and directions before executing any transaction.
In KharjYar, recognised settings changes now show a confirmation dialog. The
AI-assisted transaction analysis now requires a review and explicit confirmation
in KharjYar; the library itself does not implement the host app's persistence.
