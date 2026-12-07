# ADR-462 — A caption opens over the control it explains, enabled or disabled

- **Date**: 2026-12-07
- **Status**: accepted on 2026-12-07.
- **Release**: patch
- **Decided**: in [#970](https://github.com/algernon28/vespera/issues/970): that every caption of the cockpit opens with the pointer resting on the control it explains while the control is enabled, as it does while the control is disabled, by the means [ADR-458](0458-a-profile-rows-caption-is-its-short-description-and-its-full-explanation-is-behind-its-toggle.md) §2 gives the Profile window's rows, the caption set also on the controls under the node that carries it (§1). This record's own: that the control carries the node's tooltip itself and not a copy (§1); the nodes and the controls under each (§2); the tree's tick boxes, set as each row draws one (§3); one walk, `Captions.onEveryControlUnder`, which `ProfileRow` uses in place of its own (§4); and the tests.
- **Amends**: [ADR-430](0430-the-control-panel-checks-docker-the-containers-and-the-models-and-starts-nothing-until-start-docker-is-pressed.md) §8, *"its caption is installed on the wrapper"*, and §12's wrapper: the caption is installed on the wrapper and also set on the button it holds (§1, §2); its table of the texts that become a caption, the field's box `field-<property>` and `docling-images`: their caption is also set on every control under them (§2); and `inclusions-tree`'s caption, which [ADR-432](0432-each-step-has-a-chart-beneath-its-legs-bars-the-output-spans-the-column-above-the-legs-and-the-cockpit-holds-no-tabs.md) §9 keeps in the Folders section: it is also set on each folder's tick box (§3). [ADR-456](0456-the-output-panel-holds-its-last-ten-thousand-lines-opens-its-output-file-and-the-window-never-waits-on-its-child.md) §5, *Open the output file*'s caption on its wrapper `open-output-file-captioned`: also on the button (§2). [ADR-435](0435-the-profile-may-list-the-topics-by-name-a-survivor-going-to-the-name-its-chunks-are-nearest-and-none-listed-infers-them.md) §9, a refused topic's row *"with §3's reason as its tooltip"*: also on the row's name and its *Remove* (§2). None of these records is edited; this one is read with them.
- **Read with**: ADR-458 §2: the same rule for the Profile window's rows, and the measurement it rests on; its walk becomes this record's §4.
- **Keeps**: ADR-430 §8, every caption's words, which elements carry one, and the wrappers, their ids, never disabled; §12, a wrapper of its control's size with the control at its top left corner; Run's caption saying what holds it and Auto Label's naming the label model, each changing as before. ADR-456 §5's button and words. ADR-435 §3's reasons. ADR-458 §2's remove button keeping *Remove ‹item›*, and §6, every tooltip made by `Captions.of`. ADR-364 §8: a tooltip's text is not copied.
- **Settles**: [#970](https://github.com/algernon28/vespera/issues/970).

## Context

**What ADR-430 §8 installs.** A control that can be disabled stands on a wrapper, `<id>-captioned`, holding it alone and never disabled, and the caption is installed on the wrapper, since a disabled control receives no mouse event. `Cockpit.captioned` makes seven: Run, Stop, *Start Docker*, *Shut down Docker*, Save my labels and Auto Label (ADR-430 §8) and *Open the output file* (ADR-456 §5). The hint of each of the six launch fields is installed on its box, `field-<property>`, which holds the field's name, its input or the list of working directories with *New…*, *Browse* and *Remove* and the earlier deliverables' heading, list and *Clear the choice* (ADR-439), its *Browse* where it has one, and its status and starting lines; the converter's image's hint is installed on `docling-images`, holding the GPU, CPU and *Another image* choices and the two images' names. The tree of the Folders section carries its caption itself, and each row it draws for a folder holds a tick box. A refused topic's row in `topic-list` carries its reason, installed on the row, which holds the topic's name and *Remove* (ADR-435 §9).

**What the pointer does, measured** on the Headless platform with its own pointer, moved by `Robot` to the middle of each node, the window drawn as the tests draw it:

| Resting on | With the cockpit as it is | With the node's tooltip also set on the control |
| --- | --- | --- |
| Run, enabled | no caption opens | *Starts vespera run.* |
| Run, disabled | *Starts vespera run.*, from the wrapper | the same, one tooltip and no second beside it |
| the corpus root's field, enabled | no caption opens | the caption set on it |
| a row of the list of working directories, enabled | no caption opens | the caption set on the list |
| a folder's name in the tree | the tree's caption | — |
| a folder's tick box in the tree | no caption opens | — |

**An enabled control takes the pointer's moves itself, and they reach no node above it**, as ADR-458 §2 measured of the Profile window's controls: a caption installed on a node holding a control opens over the control only while it is disabled, and over the node's own edges, which a wrapper hugging its button hardly has. A row of a list or a tree passes the moves to its list or tree, which carries the caption: the row's name opens the tree's; a tick box the row holds is a control of its own and takes them.

## Decision

### 1. The caption is also set on every control under the node that carries it

**Where the cockpit installs a caption on a node holding controls, it also sets that caption on every control under the node that carries none of its own**: the node itself where it is a control, each control beneath it, and a choice's and a number's editor. **It sets the node's tooltip itself, not a copy**, so a caption whose words change, Run's saying what holds it and Auto Label's naming the label model, reads alike over the node and over each control at every moment; and a disabled control under the node, the moves passing it to the node, opens that one tooltip, never two. **A control that carries a caption of its own keeps it**, and its caption opens there, the moves stopping at it.

**The wrapper stays** (ADR-430 §8, §12): never disabled, it carries the caption over its control while the control is disabled; the control carries it while enabled. The wrapper's id, size and place are unchanged, and so is every caption's text.

### 2. The nodes, and the controls under each

| Node | Its caption | The controls under it that carry it |
| --- | --- | --- |
| `run-captioned`, `stop-captioned`, `start-docker-captioned`, `shut-down-docker-captioned`, `label-captioned`, `label-auto-captioned` | ADR-430 §8's and ADR-413 §3's words | its button |
| `open-output-file-captioned` | ADR-456 §5's words | its button |
| `field-vespera.corpus-root`, `field-vespera.deliverable-root` | the field's hint, `LaunchValues.hintOf` | the field's name, its input, *Browse*, its status line and its starting line |
| `field-vespera.working-dir` | the field's hint | the field's name, its input, hidden, the list of working directories, *New…*, *Browse* and *Remove*, the earlier deliverables' heading, list and *Clear the choice*, its status line and its starting line |
| `field-vespera.docling.base-url`, `field-spring.ai.ollama.base-url` | the field's hint | the field's name, its input, its status line, empty, and its starting line |
| `field-vespera.label.model` | the field's hint | the field's name, its input, its status line, empty, its starting line and the line of the model in use beneath it, `in-use-vespera.label.model` |
| `docling-images` | the converter's image's hint | the GPU, CPU and *Another image* choices and the two images' names |
| a refused topic's row in `topic-list` | its reason, ADR-435 §3's | the topic's name and its *Remove* |

A list's rows pass the moves to the list (Context), so the list of working directories and the earlier deliverables' list, carrying the caption, open it over every row they draw, a row drawn later included, with nothing set on the rows. A refused topic's row is drawn again with the list: its controls are given its reason as it is drawn.

### 3. The tree's tick boxes

**`inclusions-tree` carries its caption itself, and each tick box a row of the tree draws carries the same tooltip**, set as the row draws it, so a row drawn later, as the tree scrolls, a folder opens or the tree is drawn again for another corpus root, is given it too. A tick box carrying a caption of its own would keep it; none does. The rows' names need nothing, passing the moves to the tree. `not-relevant-list`, whose rows hold text alone, carries its caption as before and needs nothing.

### 4. One walk

**`Captions.onEveryControlUnder(Node node, Tooltip caption)`** sets `caption` on `node` where it is a control carrying none, and on every control beneath it carrying none, a `ComboBox`'s and a `Spinner`'s editor included; it walks into a control that keeps its own, and changes nothing that carries one. It is the walk `ProfileRow` made for ADR-458 §2, which calls it in its place. The cockpit calls it for each node of §2 once the node holds its controls, a control added after, the label model's line in use, included, and for a refused topic's row as it is drawn.

### 5. The modules, and run ids

**In `io.algernon.vespera.ui`**: `Captions`, `Cockpit`, `ProfileRow`, `InclusionsTree` and `TopicsPane`. The control panel lies in no module of the jar's twelve, so **no run id moves**.

## Alternatives refused

- **The caption on the control alone, the wrapper gone.** A disabled control takes no moves and would show nothing, which is why ADR-430 §8 made the wrapper.
- **A copy of the tooltip on each control.** Run's and Auto Label's words change; every copy would have to be kept in step, and a disabled control and its wrapper would carry two tooltips that differ for a moment.
- **A filter on the wrapper opening its tooltip by hand as the moves pass down to the control.** A second way of opening a caption beside the one every other caption of both windows uses, with its own delays to keep alike.
- **Controls made to let the moves pass to the node above them.** A skin of the window's own for every kind of control, and the clicks and drags a control needs reaching the nodes above it.

## Consequences

- **Resting on a control the cockpit explains opens its caption whether the control is enabled or not**: Run's *Starts vespera run.*, Stop's *Stops the running invocation. Asks first.*, a field's hint over its input, *Browse* or lines, the converter's image's over each choice, the tree's over a tick box, a refused topic's reason over its name.
- **The words over a control and over its wrapper are one tooltip's**, so Run's caption over the button says what holds it as the wrapper's does.

## Known limits

- **A control a list or a tree draws inside itself**, its scroll bars, carries no caption: resting on one opens nothing.

## Tests

| Method | What it holds |
| --- | --- |
| `ui.ACaptionOpensOverTheControlItExplainsTest.withEveryRowOkAndNothingRunningEachButtonOpensItsCaption` | §1, §2: every row of the check *OK* and nothing running, the platform's pointer resting on Run, *Shut down Docker*, Save my labels and Auto Label, enabled, and on Stop, *Start Docker* and *Open the output file*, disabled, opens each one's caption; Auto Label's names the label model typed after the window opened |
| `ui.ACaptionOpensOverTheControlItExplainsTest.withTheDockerDaemonAndOllamaDownEachButtonOpensItsCaption` | §1, §2: the daemon and Ollama *KO*, resting on *Start Docker*, enabled, and on Run, *Shut down Docker* and Auto Label, disabled, opens each one's caption, Run's *Off until Docker daemon and Ollama show OK.* |
| `ui.ACaptionOpensOverTheControlItExplainsTest.whileAnInvocationRunsEachButtonOpensItsCaption` | §1, §2: the window's child running and its output file shown, resting on Stop and *Open the output file*, enabled, and on Run, *New…*, Save my labels and Auto Label, disabled, opens each one's caption, *New…* the working directory's hint |
| `ui.ACaptionOpensOverTheControlItExplainsTest.inTheSidebarEachControlOpensTheCaptionOfWhatHoldsIt` | §2, §3: resting on the corpus root's field, *Browse* and status line, a working directory's row and *New…*, the output folder's field, a folder's tick box and name in the tree, the GPU and CPU choices, the converter's and Ollama's addresses, the label model's field, and a refused topic's name and *Remove*, each enabled, opens the caption of the box, tree or row it lies in |
| `ui.ACaptionOpensOverTheControlItExplainsTest.aControlWithACaptionOfItsOwnKeepsIt` | §1, §4: `Captions.onEveryControlUnder` gives the node's tooltip itself to a field, a tick box, a choice and its editor and a number and its editor under it, and leaves a button's own caption as it was |
| `ui.AProfileRowsCaptionIsItsShortDescriptionTest.restingThePointerOnAnEnabledControlOpensTheCaption`, `restingThePointerOnATagsRemoveButtonOpensItsOwnCaption` | §4: ADR-458 §2's rows, `ProfileRow` walking through `Captions.onEveryControlUnder`, unchanged |
| `ui.ExplanationsAreCaptionsOnMouseOverTest.eachButtonOfTheActionRowStandsOnAWrapperThatCarriesItsCaption` | §1: the wrappers, their ids, sizes and captions, never disabled, unchanged |

The pointer the two first classes rest is `ui.RestingPointer`, which both share.

## What the implementation owes

- `Captions.onEveryControlUnder(Node, Tooltip)`, §4's walk; the class's javadoc says a caption on a node holding controls is set on them too. Both cite this record.
- `Cockpit.captioned`: the wrapper's tooltip, as `Captions.on` answers it, given to `Captions.onEveryControlUnder(wrapper, …)`, so the seven buttons carry it, `runCaption` and `labelAutoCaption` staying that one tooltip.
- `Cockpit.fieldBox`, `workingDirectoryBox` and `servicesPane`'s `docling-images`: the box's tooltip, as `Captions.on` answers it, given to `Captions.onEveryControlUnder(box, …)` once the box holds its controls; `labelModelBox` gives `fieldBox` the line `in-use-vespera.label.model`, which it adds to the box before that one walk.
- `InclusionsTree`: the tree's cells, `CheckBoxTreeCell`s as before, each giving the tick box it draws, its graphic, the tree's caption where it carries none, as it draws it; `InclusionsPane` passes the tooltip `Captions.on` answers for `inclusions-tree`.
- `TopicsPane.draw`: a refused row's tooltip given to `Captions.onEveryControlUnder(row, …)` as the row is drawn.
- `ProfileRow`: `captionControlsUnder` gone, `Captions.onEveryControlUnder(…, caption)` called where it was, a tag drawn later included.
- Every citation of this record in the code naming it ADR-462, and the tests above passing.
