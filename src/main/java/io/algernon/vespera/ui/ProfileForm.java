package io.algernon.vespera.ui;

import static io.algernon.vespera.ui.Layout.row;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.function.Consumer;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** The Profile window's form: a row for each key of profile.yaml, the Save and Reset of the form, and the repair offered for a file not in the form the jar writes (ADR-344 §1). */
final class ProfileForm {

    private final ControlPanelState state;
    private final Dialogs dialogs;
    private final WorkingFolders folders;
    private final Consumer<ProfileKey> pointTo;
    private final Consumer<String> openReport;
    private final Runnable reload;
    private final VBox profileBody = new VBox();
    private final SelectableText.Wrapping profileOutcome = SelectableText.wrapping("");
    private final List<ProfileRow> profileRows = new ArrayList<>();
    private final ProfileRow.OpenKeys open;
    private final ProfileRow.TitleColumn titles = new ProfileRow.TitleColumn();

    /**
     * {@code pointTo} takes the operator to where a key not edited in the form is edited, {@code openReport} opens a
     * report, {@code reload} runs after the form has written the file, and {@code open} holds the keys whose rows are
     * open.
     */
    ProfileForm(ControlPanelState state, Dialogs dialogs, WorkingFolders folders, Consumer<ProfileKey> pointTo,
            Consumer<String> openReport, Runnable reload, ProfileRow.OpenKeys open) {
        this.state = state;
        this.dialogs = dialogs;
        this.folders = folders;
        this.pointTo = pointTo;
        this.openReport = openReport;
        this.reload = reload;
        this.open = open;
    }

    private Node content;
    private boolean saving;
    private boolean disabled;
    private Button saveButton;
    private Button resetButton;
    private Runnable afterDraw = () -> { };

    /** The keys the next invocation wants, whose rows are outlined (ADR-461 section 7). */
    private java.util.Set<String> asked = java.util.Set.of();

    /**
     * Outlines the row of each key in {@code wanted}, the values the next invocation wants, and no other, and scrolls
     * the form so that the first such row stands inside it (ADR-461 section 7).
     */
    void ask(java.util.Collection<String> wanted) {
        asked = java.util.Set.copyOf(wanted);
        profileRows.forEach(row -> row.ask(asked.contains(row.key().key())));
        showTheAsked();
    }

    /** Scrolls the form so that the first row outlined stands inside it, where one is. */
    void showTheAsked() {
        profileRows.stream().filter(ProfileRow::asked).findFirst()
                .ifPresent(row -> ProfileRow.scrollIntoView(row.node()));
    }
    private Optional<Path> loadedFrom = Optional.empty();

    /** The form's one node, drawn once: the Profile window's scene holds it while the window is open. */
    Node content() {
        if (content == null) {
            content = drawnContent();
        }
        return content;
    }

    /**
     * Whether a Save would write a key: some row's value differs from what the file stated as it was loaded (ADR-389 §4).
     * It is false while the form is disabled, which shows values the file already states or will state at the redraw
     * (ADR-473 §3).
     */
    boolean unsaved() {
        return !saving && !disabled && profileRows.stream().anyMatch(row -> row.provenanceToSave().isPresent());
    }

    /** What the form's Save does: saves, says the line in the form's outcome, and loads the files again where it wrote. */
    ProfileRow.Saved saveNow() {
        ProfileRow.Saved saved = ProfileRow.save(state, folders.workingDirectory(), profileRows);
        profileOutcome.setText(saved.line());
        if (saved.written()) {
            // the rows still hold the edit just written until the load draws them again: it is not asked about
            saving = true;
            try {
                reload.run();
            } finally {
                saving = false;
            }
        }
        return saved;
    }

    /** The working directory the form was last loaded from, empty where none was named. */
    Optional<Path> loadedFrom() {
        return loadedFrom;
    }

    /**
     * Saves into the working directory the form was last loaded from, not the one now named, and loads nothing again
     * (ADR-389 §4: the working directory changed under an edit unsaved).
     */
    ProfileRow.Saved saveWhereLoaded() {
        return ProfileRow.save(state, loadedFrom, profileRows);
    }

    /** What the form's Reset does: the rows back to the file as last loaded. */
    void discardNow() {
        profileRows.forEach(ProfileRow::reset);
        profileOutcome.setText("the form is back to profile.yaml as last saved");
    }

    private Node drawnContent() {
        profileBody.setId("profile-form");
        Button save = new Button("Save");
        save.setId("profile-save");
        Button reset = new Button("Reset");
        reset.setId("profile-reset");
        saveButton = save;
        resetButton = reset;
        // ADR-473 §1: a window opened during the wait shows Save and Reset disabled
        save.setDisable(disabled);
        reset.setDisable(disabled);
        save.setOnAction(event -> saveNow());
        reset.setOnAction(event -> discardNow());
        profileOutcome.setId("profile-outcome");
        ScrollPane scroll = new ScrollPane(profileBody);
        scroll.setFitToWidth(true);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        VBox content = new VBox(profileOutcome, scroll, row(save, reset));
        content.getStyleClass().add("tab-content");
        return content;
    }

    /**
     * How much wider the form's rows, as laid out now, must be for the titles' column to hold every row's title whole
     * with {@code spare} pixels to spare (ADR-389 section 3): zero where they already are, empty where no row is laid out.
     */
    OptionalDouble rowWidthLacking(double spare) {
        return titles.rowWidthLacking(spare);
    }

    /** Offers {@code models} in each model's choice drawn, keeping what each reads (ADR-440 §7). */
    void offerModels(List<String> models) {
        profileRows.forEach(row -> row.offerModels(models));
    }

    /**
     * Draws a row for each key from {@code stated}, after the problem with the file where it has one: the working
     * directory not named, {@code problem} where it could not be read, or {@code notInForm}'s repair of {@code text}.
     */
    void draw(Map<ProfileKey, ProfileEdit.Stated> stated, String problem, Optional<ProfileRepair.Analysis> notInForm,
            String text, Map<String, Boolean> written) {
        Optional<EffectiveValues> effective = folders.effectiveValues(state);
        List<String> models = state.lastCheck().map(DockerCheck::ollamaModels).orElse(List.of());
        loadedFrom = folders.workingDirectory();
        profileRows.clear();
        titles.clear();
        profileBody.getChildren().clear();
        if (folders.workingDirectory().isEmpty()) {
            profileBody.getChildren().add(SelectableText.line("Name the working directory: profile.yaml lies in it."));
        }
        if (notInForm.isPresent()) {
            profileBody.getChildren().add(formProblem(text, notInForm.get()));
        }
        if (!problem.isEmpty()) {
            profileBody.getChildren().add(SelectableText.wrapping(problem));
        }
        for (ProfileKey key : ProfileKey.values()) {
            Optional<EffectiveValues.Value> beneath = key.hasAValueBeneath()
                    ? effective.flatMap(said -> said.named(key.key())) : Optional.empty();
            ProfileRow row = new ProfileRow(key, "profile-", models, beneath, dialogs, pointTo, openReport, written,
                    open, titles);
            row.load(Optional.ofNullable(stated.get(key)));
            row.ask(asked.contains(key.key()));
            profileRows.add(row);
            profileBody.getChildren().add(row.node());
        }
        showTheAsked();
        afterDraw.run();
    }

    /** Runs after each draw of the rows: the window measures its titles once rows are laid out to measure. */
    void afterDraw(Runnable hook) {
        afterDraw = hook;
    }

    /** Shows which reports are written on each row. */
    void showReports(Map<String, Boolean> written) {
        profileRows.forEach(each -> each.showReports(written));
    }

    /** Empties the form: the rows of the working directory read before are drawn no more (ADR-469 §8). */
    void clear() {
        profileRows.clear();
        titles.clear();
        profileBody.getChildren().clear();
    }

    /**
     * Disables the form, or enables it: it is disabled between the choice of another working directory and that
     * directory's first snapshot (ADR-469 §8), and from a load that will redraw it until its snapshot is drawn
     * (ADR-473 §1, §4), Save and Reset with it.
     */
    void disable(boolean disabled) {
        this.disabled = disabled;
        profileBody.setDisable(disabled);
        if (saveButton != null) {
            saveButton.setDisable(disabled);
            resetButton.setDisable(disabled);
        }
    }

    private Node formProblem(String text, ProfileRepair.Analysis analysis) {
        VBox box = new VBox();
        box.getStyleClass().add("repair");
        box.setId("profile-problem");
        box.getChildren().add(SelectableText.wrapping(ProfileEdit.FILE_NAME + " is not in the form the jar writes it: the first line"
                + " that is not is line " + analysis.firstLine() + "."
                + (analysis.repairable() ? " The changes below put it in form and lose no value or provenance."
                        : " The repair cannot put it right; it is left to you.")));
        if (analysis.repairable()) {
            analysis.changes().forEach(change -> box.getChildren().add(
                    SelectableText.line("line " + change.line() + ": " + change.words())));
            Button repair = new Button("Repair");
            repair.setId("profile-repair");
            String digest = ProfileEdit.digestOf(text);
            repair.setOnAction(event -> repair(digest));
            box.getChildren().add(repair);
        }
        return box;
    }

    private void repair(String drawn) {
        Optional<Path> folder = folders.workingDirectory();
        if (folder.isEmpty()) {
            return;
        }
        String[] copy = {""};
        Optional<String> refusal = state.write(folder.get(), ProfileEdit.FILE_NAME, current -> {
            String text = current.orElseThrow(() -> new IllegalArgumentException(
                    ProfileEdit.FILE_NAME + " is not there, so there is nothing to repair"));
            if (!ProfileEdit.digestOf(text).equals(drawn)) {
                throw new IllegalArgumentException(
                        ProfileEdit.FILE_NAME + " has changed since it was shown, so it was not repaired");
            }
            ProfileRepair.Analysis analysis = ProfileRepair.analyse(text).filter(ProfileRepair.Analysis::repairable)
                    .orElseThrow(() -> new IllegalArgumentException(ProfileEdit.FILE_NAME
                            + " is in no form that the repair can put right, so it was not repaired"));
            copy[0] = WorkingDirectoryWrite.keepCopyBeforeRepair(folder.get(), ProfileEdit.FILE_NAME);
            return analysis.repaired();
        });
        profileOutcome.setText(refusal.orElse("profile.yaml is repaired; the file as it stood is kept as " + copy[0]));
        reload.run();
    }
}
