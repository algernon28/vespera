# Running Vespera, stage by stage, and resuming it

[`README.md`](../README.md) tells you how to drive the tool: one invocation, the values it computes where you set none, and where it still stops. This page goes one level down. For each stage it says what you run, what has to be in place, what the stage leaves behind, where it stops, and what happens when you run the command again after a stop, a crash or a change of mind.

Read the README first if you have not set the tool up. The containers, the models and the build are described there and not repeated here.

## The one rule

**To resume, run the same command again.** There is no resume flag, no stage selector and no "start from stage N" option.

```
vespera run <root>
```

Every invocation starts at the first step and goes through all fifteen in order. A step whose work is already recorded does nothing and says so in one line. A step that was interrupted picks its work up or does it again, as its section below describes. A value a step needs and you have not set is computed there where it can be (ADR-455), written into `profile.yaml` with a provenance beginning `computed by Vespera`. A step whose input is missing and cannot be computed says it is gated and does nothing. The invocation then ends with one line that says, in plain words, what is wanted.

So you never choose where to resume. The ledger in `vespera.db` records what is done, and the command reads it.

Three things follow, and they hold at every stage:

- **Stopping is safe.** Ctrl-C, a closed terminal, a killed process and a power cut all leave a working directory the next invocation can continue from. What is lost is the work since the last commit of the step that was running.
- **Nothing is forced to run again.** There is no "do it anyway" option. A step runs again only when something it depends on has changed. See [Going back](#going-back-making-a-stage-run-again).
- **Do not edit `vespera.db`.** Deleting rows to make a stage run again is never the way. Change the value the stage reads.

## How to tell where you are

You do not need to know the stage to continue. To find out anyway:

- **The last line of the output** names every value the next invocation wants, or says nothing is left to set.
- **A gated step logs why**, in a line containing `is gated:`. The first such line of an invocation is where the run stopped being able to go further.
- **A finished step logs** `was already recorded under run <id>` and does nothing.
- **`logs/vespera.log`** in the working directory holds every line Vespera and the libraries it uses log, for every invocation, with dates, a few library lines the console leaves out among them. What `vespera label` prints, and a refusal's one line, are on the console only. Older ones roll into `logs/vespera.<date>.<n>.log` beside it.

## The steps, in the order they run

One invocation runs these fifteen steps. The names are the ones the log prints.

| Stage | Step | Needs | Leaves |
|---|---|---|---|
| 0 | `census` | the archive root | the list of files seen |
| 1 | `byte-level-reduction` | a finished census | `format-mix.html` |
| 2 | `extraction` | the document converter running | extracted text, `extraction-failures.html` |
| 3 | `content-census` | stage 2 finished | `document-frequency.html`, `confidence-distribution.html`, `word-count-distribution.html` |
| 4a | `redundancy-signature` | `boilerplateDocumentFrequencyFloor`, yours or computed | a signature for each document |
| 4b | `content-redundancy` | the same | near-duplicates removed |
| 5a | `seed-extraction` | `seedFolder`, stage 4 done | your exemplars' text |
| 5b | `seed-corpus-comparison` | exemplars that produced text | `seed-corpus-comparison.html` |
| 5c | `embedding-scoring` | the embedding model (`hf.co/Qwen/Qwen3-Embedding-8B-GGUF:Q4_K_M` unless `embeddingModel` names another), served by Ollama | a vector for each piece of text |
| 5d | `relevance-scoring` | the embedding model (`hf.co/Qwen/Qwen3-Embedding-8B-GGUF:Q4_K_M` unless `embeddingModel` names another), served by Ollama | the topics, a score for each document and the topic it is placed under |
| 5e | `relevance-floor` | `relevanceScoreFloor`, or nothing | documents below the floor removed |
| 5f | `clustering` | scores | the subtopics and the groups, `cluster-sizes.html` |
| 5 | `relevance-report` | scores | `relevance-labelling.html`, `relevance-labels.yaml` |
| 6a | `arrangement` | groups, the naming model served by Ollama | the topics' names, `topics.html`, `arrangement.html` |
| 6b | `generation` | `arrangementApproved`, yours or computed as `auto`, the generation model served by Ollama | `deliverable/<run>/`, or the folder `vespera.deliverable-root` names, its Confluence rendering under `confluence/`, its website rendering under `website/` and, where `outputs` names `retrieval`, `retrieval/records.jsonl`, and `cluster-page-sizes.html` |

`vespera label` is a second command, not a step. It runs between two invocations of `vespera run` and is described under [stage 5](#stage-5--relevance).

## Before the first invocation

1. Build the jar, start the containers and give Ollama its models, as the README's "Running it" describes.
2. Create the working directory and write `seedFolder` into `profile.yaml` in it, as the README's "Step 0" describes.
3. Decide where the working directory is, and name it with `--db-dir=<path>`, or with `VESPERA_WORKING_DIR` or `vespera.working-dir` in `application.yaml` beside the jar. Nothing names one for you: a command naming none refuses in one line and starts nothing. **Pass the same `--db-dir` on every invocation**, to `vespera label` too. A different working directory is a different, empty ledger, and the run starts from nothing there.

## Stage 0 — census

**Run:** `vespera run <root>`

**What it does.** Walks the archive root and records every file it sees. It reads no file's content and judges nothing. If `seedFolder` is set, it walks that folder too, as a walk of its own.

**Where it stops.** It does not stop for a value. It fails if the root cannot be walked.

**Resume.** The walk commits its place about every thousand entries.

- **Interrupted mid-walk:** the next invocation continues the same walk and skips the folders it had finished. Entries seen after the last commit are walked again. Run the same command, with the same root.
- **The archive changed while the walk was stopped:** the walk fails and says the tree no longer agrees with where it left off. It does not carry on over a tree it cannot trust.
- **Finished, and the archive is unchanged:** the next invocation still walks the root, compares what it saw with the previous finished walk, finds them the same and discards the new one. Every later step then finds its own work already recorded. This is why re-running over an unchanged archive is cheap.
- **Finished, and the archive changed:** the new walk is kept, and it is a new observation. Every later stage runs again over it. See [the archive changed](#the-archive-changed).

A walk that has not finished is never used by a later stage. Nothing downstream runs over part of an archive.

## Stage 1 — byte-level reduction

**Run:** the same command; it follows census in the same invocation.

**What it does.** Removes what can be judged from bytes and names alone: broken files, exact duplicates, superseded copies, and the formats Vespera does not convert. It keeps code apart from the documents, gathered into code sets the deliverable copies whole, so no later stage converts, scores or groups it. It writes `format-mix.html`, which also counts the code it kept and how much of each text file is settings.

**Optional values.** `logTimestampShareFloor` (left unset, no logs are removed), `codeNameEndings` (left unset, a file is code only by a documentation generator's mark), `configurationSettingShareFloor` (left unset, no file is a configuration file) and `outOfScopeNameEndings` (left unset, nothing is left out for its name). Setting or changing any of them makes stage 1 and every later stage run again.

**Where it stops.** It does not stop for a value.

**Resume.** If the step did not finish, the next invocation discards what the step wrote and does it again from the start. It is quick next to extraction. If it finished, it is skipped.

## Stage 2 — extraction

**Run:** the same command. The document converter has to be running.

**What it does.** Sends every surviving file to the document converter and stores the text, with measurements of how well it came out. A file the converter cannot read is marked, skipped and listed in `extraction-failures.html`. A file that converts to no text, or to text only in page headers and footers, is removed as holding nothing to read, and the reason recorded says which. This is the long stage: on a large archive it runs for hours or days.

**Optional values.** `degenerateOutputConfidenceFloor` (left unset, nothing is removed for extracting badly), `degenerateOutputWordFloor` (left unset, nothing is removed for having too few words; set, a file whose text holds fewer words is removed as holding nothing to read, whatever its kind) and `extractionAttempt` (see below).

**Where it stops.** It does not stop for a value. It stops if the converter is not there, runs a different image from the one Vespera was told, or stays away for more than three minutes. The message says which. Fix the converter and run the same command again.

**Resume.** Extraction commits a small batch of files at a time, and a committed batch is final.

- **Interrupted:** the next invocation keeps every file already recorded and reads only the rest. One line at the start of the step says how many were already recorded. At most the batch that was open when the process stopped is converted again.
- **Files the converter refused for its own reasons** (busy, failing, too slow) are asked about again on a resume, mostly from the answer already stored, not by a second conversion.
- **Conversions are never paid for twice.** The converted text is stored by the file's content and by the converter that made it, not by the run. Even when the whole stage has to run again, a file already converted by the same converter image is read back from the store.
- **Finished:** skipped.

**Asking the converter again.** If `extraction-failures.html` lists files that were not read because the converter was busy or too slow, write `2` into `extractionAttempt` with why in `provenance`, and run again. Files it already answered about are not converted again. Everything after extraction is done again. Nothing from the first attempt is deleted, and removing the value goes back to it. The README's section on `extractionAttempt` has the detail.

**Do not update Vespera in the middle of this stage.** A new build can change what the stage is recorded under, and the stage then starts again from the first file, reading its conversions back from the store. Let a long extraction finish on the build it started on.

## Stage 3 — content census

**Run:** the same command.

**What it does.** One pass over what extraction stored: how many documents share each passage, how the conversion quality is spread, and how many words each kind of file kept holds. It writes `document-frequency.html`, which the boilerplate floor is read off, `confidence-distribution.html`, and `word-count-distribution.html`, which the word floor is read off, and points `profile.yaml` at all three. It removes nothing.

**Where it stops.** It does not stop for a value.

**Resume.** Interrupted, it discards its own rows and does the pass again. Finished, it is skipped, and its three pages are left as they are; `document-frequency.html` and `word-count-distribution.html` each name the run they were written for.

**After this stage the first invocation ends**, because the next stage wants a value read off what this one measured. The last line names it, and the page it is read off.

## Stage 4 — content redundancy

**Set first:** `seedFolder`, if it is not there yet. `boilerplateDocumentFrequencyFloor` is yours to set, read off `document-frequency.html` as the README says under the table of values to decide; left unset, or Vespera's, it is computed at the start of `redundancy-signature` from the rows of that page: the share after the largest drop between two rows next to each other, where that drop is more than twice, held between 0.2 and 0.8, and 0.5 where no drop is clear. Set `embeddingModel` only to score under a model other than `hf.co/Qwen/Qwen3-Embedding-8B-GGUF:Q4_K_M`.

**Run:** `vespera run <root>`

**What it does.** Two steps. `redundancy-signature` computes a compact signature for each document, leaving out the passages the floor calls boilerplate. `content-redundancy` compares the signatures and removes near-duplicates.

**Where it stops.** With a floor you wrote that is not a number, both steps are gated, the log says `stage 4 (content redundancy) is gated`, and nothing after them can run. Set the value and run again.

**Resume.** Each of the two steps is recorded on its own. Interrupted, a step discards its own rows and does its work again; the other step's finished work stays. The signatures are recomputed from the stored text, with no call to Docling or Ollama.

**Disk space.** The second step builds an index and sorts a great many rows. The drive that holds the working directory needs free space while it runs; the README's "Where things live" says how the temporary files behave.

## Stage 5 — relevance

Stage 5 is eight steps and spans three invocations, with `vespera label` between them.

### 5a and 5b — your exemplars

**Needs:** `seedFolder`, and stage 4 finished.

**What they do.** `seed-extraction` converts the documents in your seed folder, with the same converter. An exemplar that converts to no text, or to text only in page headers and footers, is recorded as unusable: nothing is scored against it, and the others are used. `seed-corpus-comparison` measures how far they resemble the archive and writes `seed-corpus-comparison.html`. It reports and enforces nothing.

**Where they stop.** They are gated when no seed folder is named, the folder could not be walked, no exemplar produced any text outside page headers and footers, or an exemplar would not open. The gated line says which. A converter failure on one of your exemplars stops the command and names the file.

**Resume.** Interrupted, each discards its own rows and does its work again, reading conversions back from the store. Seed extraction is not recorded as finished while an exemplar will not open, so it is tried again on every invocation until the file opens or you take it out of the folder.

### 5c and 5d — scoring

**Needs:** Ollama running, and serving the embedding model, `hf.co/Qwen/Qwen3-Embedding-8B-GGUF:Q4_K_M` unless `embeddingModel` names another: where it does not, `embedding-scoring` pulls it into Ollama first, 4.7 GB for that one, showing the megabytes pulled, unless `VESPERA_MODELS_PULL=false`.

**What they do.** `embedding-scoring` turns each piece of text into a vector. `relevance-scoring` first finds the topics your exemplars' passages fall into, across all of them rather than one for each file, and drops a topic too narrow to keep; then it scores every surviving document against your exemplars and places it under the topic it is nearest to, which every other topic it also speaks of links to. The score decides what is kept, the topic only where it is arranged.

**Where they stop.** Gated with `no embedding model is named` only where the shipped default has been blanked and `embeddingModel` names none, or for the same exemplar reasons as above. A model Ollama does not serve, and that the step could not pull or was told not to, stops the command with a line naming it, before anything is sent; a failed pull's line quotes what Ollama said, and the next pull carries on from what Ollama kept. `embedding-scoring` stops the command if the embedding model was pulled again, and changed, while it was computing vectors: the step is not recorded as finished and nothing is scored. Run the same command again: it embeds again, storing the vectors that are missing under the model as it is now, and scores from those. `relevance-scoring` fails if one of your usable exemplars has no vector under the model this scoring uses; the message gives the exemplar's number in the database, not its path.

**Resume.** Vectors are stored by content and by model, not by the run, so vectors already computed are kept across a stop, across a change of floor, and across a new walk of a changed archive. A pull that changes the embedding model is the exception: Vespera treats it as another model, does not use the vectors computed before the pull, and computes every vector again. The earlier vectors stay in the database, and are used again only if Ollama serves the earlier model again. Interrupted, `relevance-scoring` discards its own scores and computes them again from the stored vectors. Ollama has to be running whenever these two steps do work, even when every vector is already stored.

### 5e — the floor

**Needs:** nothing. With `relevanceScoreFloor` unset it removes nothing, and that is the state of a first pass before the relevance report computes the floor.

**What it does.** Once `relevanceScoreFloor` is set, removes the documents scoring below it. This is the first step that removes anything for being irrelevant.

**Resume.** This step is never recorded as finished. On every invocation it withdraws the removals it made under this scoring and decides again, because the labels you recorded with `vespera label` can change what it should do without changing anything else. It calls neither Docling nor Ollama. When a label changes what it removes, the groups are formed again (5f) and the arrangement is a different one (6a).

### 5f — the groups

**What it does.** `clustering` groups the survivors within each topic, first dividing a topic of 300 documents or more into subtopics where they form two communities or more and grouping within each subtopic, and writes `cluster-sizes.html`, a row for each topic and each subtopic.

**Resume.** Interrupted, it discards its own groups and forms them again from the stored vectors. Finished, it checks that its groups still hold exactly the documents the floor leaves. If they do, it is skipped. If the floor has since removed a grouped document, or brought back one that has no group, it forms every group again from the stored vectors and writes `cluster-sizes.html` again.

### The documents to label

**What it does.** `relevance-report` writes `relevance-labelling.html` and `relevance-labels.yaml`: sixty documents drawn across the score range, each waiting for your label.

**Then, where `relevanceScoreFloor` is unset or Vespera's,** it labels the file and computes the floor, as `vespera label --auto` does: the label model (`qwen3:8b`, unless `vespera.label.model` names another) is pulled where Ollama does not serve it, each document no label is recorded for is put to it, its answers are recorded as the model's, and the floor is the rule that loses no documentation, the lowest score among the documents labelled relevant. Where that floor is not the one the documents were scored under, the steps after this one do nothing and the invocation goes on once more from embedding scoring, under the floor written, without walking the archive again. It stops, wanting `relevanceScoreFloor`, where Ollama does not answer, the labeller refuses, or no label says relevant; and, wanting `vespera label`, where the file holds labels typed and not recorded, which it does not overwrite. A floor you wrote is never computed over.

**Resume.** Like the floor, this step is never recorded as finished, so both files are written anew on every invocation that reaches it, from the labels recorded so far. **Record your labels with `vespera label` before you run `vespera run` again**, so that the new file starts from them.

### Between invocations — `vespera label`

**Run:** `vespera label`, with the same `--db-dir` as `vespera run`.

**What it does.** Reads `relevance-labels.yaml` and records every `true` or `false` you wrote. It runs no stage and removes nothing.

**Resume.** Labelling is built to be stopped. Label some, run `vespera label`, label more another day, run it again. The same run always draws the same documents. Your labels are kept by document, not by run, so they survive a new embedding model, a new floor and a new walk.

**It refuses, and records nothing,** when there is no label file, when the file was written for another seed folder, or when it names a run this working directory does not hold. The message says which. Run `vespera run` again to have a current file written, then label that one.

**`vespera label --auto`** has the local model label the documents in the label file and then sets `relevanceScoreFloor` by a rule that loses no document labelled relevant. It never replaces a label a person set, and it leaves a floor a person wrote as it is. It takes no file argument, and it refuses while the file holds labels you have not recorded: run `vespera label` first.

### Setting the floor

To set your own instead of the one computed, read a number off `relevance-labelling.html`, write it into `relevanceScoreFloor` with how you arrived at it, and run `vespera run <root>` again. A scoring under a different floor is a different scoring: the documents are scored again from the vectors already stored, the floor is applied, and the groups are formed again over what is left. Stages 0 to 4 are skipped.

## Stage 6a — arrangement

**Needs:** groups from stage 5, and Ollama running and serving the naming model.

**What it does.** Has the naming model (`qwen3:8b`, unless `vespera.naming.model` names another) name each topic and subtopic, pulling it into Ollama first where Ollama does not serve it, unless `VESPERA_MODELS_PULL=false`; a name, once given, is kept for this arrangement and never asked for again. Then it names each group after its highest-scoring document, puts the topics and the groups in order, and writes `topics.html`, what feeds each topic, the topics no document was placed under and the exemplars feeding none, and `arrangement.html`, the groups under their topics and subtopics, whose names are shown and not approved. It judges nothing and removes nothing. The last line of the output gives you a twelve-character name for this arrangement.

**Where it stops.** Where `arrangementApproved` is unset, or Vespera's, and `relevanceScoreFloor` is set, it writes `auto` into `arrangementApproved`, *computed by Vespera: no arrangement was approved, so every arrangement is written over unread*, and generation goes on. To read the arrangement first, write the name from the last line into `arrangementApproved` yourself, with what you checked in `provenance`: an approval you wrote that names another arrangement stops the invocation, offering this one's name or `auto`. It also stops, before any topic is named, when Ollama does not serve the naming model and the step could not pull it or was told not to, with a line naming it; and when the naming model gives no answer, the names already given kept, so the next invocation asks only for the rest.

**Resume.** Interrupted, it discards its own rows and arranges again. Finished, it is not arranged again.

**An approval is for one arrangement.** If anything upstream changes afterwards (the archive, the embedding model, the floor, an extraction attempt), the groups are formed again, the arrangement has a new name, and the old approval opens nothing, unless it is `auto`. The last line says the approval does not match and gives you the new name. Read the page again before you copy it. The same holds when your labels change what the floor removes without the floor itself changing: the arrangement with those removals and the one without are two arrangements, each with its own name, approval and written groups, and going back to the earlier labels arrives at the earlier one again.

## Stage 6b — generation

**Needs:** `arrangementApproved` naming the arrangement this invocation arrived at, or `auto`, and Ollama running. The generation model (`qwen3:8b`, unless you set `generationModel`) is pulled into Ollama at this step if Ollama does not serve it, unless `VESPERA_MODELS_PULL=false`.

**Run:** `vespera run <root>`

**What it does.** Asks the model once for each group, checks every answer before believing it, then once for each topic, an overview over its groups' writing that cites them by number, asked once more where its citations fail, and writes the tree of HTML pages under `deliverable/<run>/`, with a folder for each topic holding its page, its overview above its groups, and, where the topic is divided, a folder for each subtopic holding its page, and with a folder for each group holding its page and a checked copy of each of its documents under the document's own file name, made safe to open on Windows and cut to 100 UTF-16 code units, an emoji or another character outside Unicode's Basic Multilingual Plane counting as two, and cut further where the name with `.part` after it, as a copy is called while it is being made, would pass 255 bytes in UTF-8. Where two documents of one group would share a name, case aside, and whichever way an accented letter is written, the one with the lowest `occurrence_id` keeps it and each of the others takes `~` and its `occurrence_id` before its extension; one named as the page, as one of its pictures or as another's copy with `.part` after it takes that suffix whatever its `occurrence_id`. A copy whose original changed or went since it was converted, that the drive had no room for, whose name this computer will not take, or whose name, with every suffix it took, would still pass 255 bytes with `.part`, is not copied, and its entry says why. Before the first copy a line counts every document listed and the bytes they hold, and a copy already standing moves the count of documents copied on. After the last copy, where any copy stands at an absolute path longer than 259 characters, which some programs on Windows cannot open, a warning line of its own says how many and names none: name a folder with a shorter path in `vespera.deliverable-root`. With none, there is no such line. Where `vespera.deliverable-root` (`VESPERA_DELIVERABLE_ROOT`) names a folder, the tree is drawn in that folder instead, `index.html` at its top, as README's "Where things live" describes. An answer that is turned down leaves its group in place with a note that nothing was written over it. Each time it draws the tree it writes `cluster-page-sizes.html` beside the other reports: how large each group's page is written whole, in bytes, in numbers only. Where `clusterPageByteCeiling` is set, a group whose page would be larger has it split at the end of a document's entry into `index.html` and `index-2.html` on, as the README's section on it says. The same drawing writes the Confluence rendering under `confluence/`, a storage-format body for the root page, each topic, each subtopic and each group, the pictures' files and `pages.json`, and `drawing.txt`, which says `drawing` while it is drawn, `drawn` once it is finished and `failed` where it could not be; it is sent nowhere until you run `vespera publish`, as the README's "Publishing to Confluence" says. A Confluence rendering that cannot be drawn stops alone: the HTML tree is drawn whole, the step and the invocation end as they would have, the last line names the rendering that could not be drawn and the kind of error, and `vespera publish` refuses it, sending nothing, until a later drawing finishes. The same drawing writes the website rendering under `website/` too: a page for each topic and each subtopic, a page for each group split where its HTML page is, `index.html`, `documents.csv`, the search's `search-index.js` of each group's title, label and writing, its topic's and subtopic's names and its documents' names, the script and theme shipped in the jar, `files.json`, which names each copy where it stands in the tree rather than copying it again, and its own `drawing.txt`; it carries no code set and no `code.csv`. It is read by `vespera publish --to website`, which copies it into the working directory's `website/`, as the README's "Publishing the website" says, and it stops alone where it cannot be drawn, as the Confluence rendering does. **What is drawn is the profile's `outputs`**: `tree` for the HTML pages and `confluence`, `website` and `retrieval` for the renderings, separated by commas, the tree, Confluence and the website where it is unset. Confluence and the website are drawn from the HTML pages, so `vespera run` stops at its start, nothing walked, where either is named without `tree`, or where a name is no output. Where `outputs` does not name `tree`, the drawing writes no page, no copy, no `documents.csv` and no `cluster-page-sizes.html`, only the marker and the folders of the renderings named. Where it names `retrieval`, the drawing writes `retrieval/records.jsonl`: a JSON line for each group's writing, each topic's overview and each passage of each group's documents, with its vector under the embedding model the scoring run used, each writing embedded once and kept, for a store of yours to import; `vespera publish --to retrieval` sends nothing and says where the file is. Changing `outputs` makes no run again: the next invocation that reaches this step draws what it then names.

**Where it stops.** Gated when the approval names another arrangement, or none is approved because the relevance floor could not be computed. It also stops if the model keeps failing, and, with what it wrote kept, when the folder named for the tree holds another run's tree: name a new, empty folder and run again.

**Resume.** Generation is recorded group by group, because each group costs a model call.

- **Interrupted:** the next invocation skips every group already written and asks only about the rest.
- **Finished with some groups unwritten:** the last line says how many. Run the same command again: it asks again about exactly those groups and leaves the written ones alone. The stage counts as finished only when every group is written.
- **Finished with every group written:** no group is asked about again, but the tree is drawn again from what was written, and any copy still missing is made; a tree an earlier version drew, with its copies in `documents/`, is drawn again in this layout and every document copied again. The last line says nothing is left to set, where the tree's `index.html` is and how many documents were not copied; where an earlier drawing left folders in the tree, it names a `documents/` folder and counts the others, each of which can be deleted by hand.

## Going back: making a stage run again

A stage runs again when something it was computed from changes. What it was computed from is the value you set, the archive as walked, and the build of Vespera. Everything downstream of a changed stage runs again too, because it was computed from that stage.

| You change | Runs again | Kept |
|---|---|---|
| `logTimestampShareFloor`, `outOfScopeNameEndings`, `codeNameEndings`, `configurationSettingShareFloor` | stage 1 onward | conversions, vectors, your labels |
| `degenerateOutputConfidenceFloor` | stage 2 onward | conversions, vectors, your labels |
| `degenerateOutputWordFloor` | stage 2 onward | conversions, vectors, your labels |
| `extractionAttempt` | stage 2 onward | conversions already answered, vectors, your labels |
| `boilerplateDocumentFrequencyFloor` | stage 4 onward | extraction, vectors, your labels |
| `seedFolder` | stage 5 onward | extraction, stage 4; the labels set for the old folder stay with the old folder |
| `embeddingModel` | stage 5 scoring onward | extraction, stage 4, your labels |
| `relevanceScoreFloor` | stage 5 scoring onward, from the stored vectors | extraction, stage 4, vectors, your labels |
| `arrangementApproved` | generation only | everything before it |
| `generationModel`, `generationContextWindow`, `deliverableLanguage` | generation | everything before it |
| `clusterPageByteCeiling` | no stage: the next invocation that reaches generation draws the tree again | everything |
| `outputs` | no stage: the next invocation that reaches generation draws what it names | everything |

Three things to know about this table:

- **Any change above stage 6a ends in a new arrangement to approve.** That is the cost of going back, and it is deliberate: an approval never outlives what it approved.
- **Nothing is deleted when you change a value.** The old stage's results stay recorded beside the new ones. Put the old value back and the next invocation finds that work already recorded and continues from it at no cost. So trying a stricter floor and returning to the looser one is cheap in both directions.
- **The two expensive things are kept across almost everything**: a converted document, as long as the converter image is the same, and a vector, as long as the embedding model is the same. Pulling the embedding model again can make it another model under the same name: Vespera then embeds and scores every document again, the relevance threshold removes nothing until you label the sample again from the new label file, and the arrangement has to be approved again.

### The archive changed

A file added, removed, moved or modified makes the next walk a new observation. Every stage runs again over it, and the arrangement has to be approved again. It costs far less than the first time: unchanged files are read back from the conversion store and their vectors from the vector store, so only new or changed content reaches Docling or Ollama. Your recorded labels still apply.

### The build changed

After you update Vespera and rebuild the jar, the stages whose code changed run again, and everything after them. Stages whose code did not change are skipped as usual. Conversions and vectors are kept unless the converter image or the model changed with it.

## When a command is refused or fails

Run the same command again once the cause is fixed. Nothing recorded is lost.

| What you see | What to do |
|---|---|
| a refusal naming a `profile.yaml` key | write the key as `value` and `provenance`, as the README shows |
| `named no root` | give the root as the argument |
| a refusal naming `--db-dir` | pass the working directory this command actually opened, or none |
| a line naming the command that holds the working directory | another `vespera` is running there; wait for it or stop it |
| the database file is held by another process | close whatever else has `vespera.db` open |
| the converter runs another image | set `VESPERA_DOCLING_IMAGE`, or start the containers with the other files |
| the converter did not come back | bring the converter back, then run again; extraction continues where it stopped |
| the model did not answer | check Ollama is up and the model is pulled, then run again |
| the embedding model was pulled again while its vectors were being computed | run again; do not pull the model while the command runs |
| a walk that no longer agrees with its checkpoint | the archive changed while a walk was unfinished; Vespera will not continue that walk, and running again gives the same refusal until the tree is as the walk left it |

## Copying or moving a working directory mid-run

Copy it only when no command is running and `vespera.db-wal` is gone. If you must copy while one runs, copy `vespera.db`, `vespera.db-wal` and `vespera.db-shm` together. Then pass the new location as `--db-dir` on every invocation. The ledger records the archive by its root, so keep the archive where it was.
