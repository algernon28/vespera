package io.algernon.vespera.ui;

import static io.algernon.vespera.ui.Layout.row;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.layout.VBox;

/**
 * The inclusions in the sidebar's Folders section, under its three fields: the corpus root's tree with each folder the
 * profile does not walk unticked, its outcome line, Save and Reset, and the folders not relevant (ADR-345 §2, as
 * ADR-432 §9 places them).
 */
final class InclusionsPane {

    /** How high the tree stands in the sidebar. */
    private static final double TREE_HEIGHT = 240;

    private final ControlPanelState state;
    private final WorkingFolders folders;
    private final Runnable saved;
    private final NotRelevantPane notRelevant;
    private final InclusionsTree inclusions;
    private final SelectableText.Wrapping inclusionsOutcome = SelectableText.wrapping("");
    private final List<Node> controls = new java.util.ArrayList<>();
    private List<String> notWalkedListed = List.of();
    /** What the snapshot last drawn read, which the tree's Reset draws again. */
    private Snapshot.WorkingFiles lastFiles = Snapshot.WorkingFiles.NONE;
    private Snapshot.CorpusFolders lastCorpus = Snapshot.CorpusFolders.NONE;

    /** {@code saved} runs after a Save has written the profile. */
    InclusionsPane(ControlPanelState state, Dialogs dialogs, WorkingFolders folders, Runnable saved,
            java.util.function.Consumer<String> waiting) {
        this.inclusions = new InclusionsTree(waiting);
        this.state = state;
        this.folders = folders;
        this.saved = saved;
        this.notRelevant = new NotRelevantPane(state, dialogs, folders, saved);
    }

    Node content() {
        Button save = new Button("Save");
        save.setId("inclusions-save");
        Button reset = new Button("Reset");
        reset.setId("inclusions-reset");
        inclusions.view().setId("inclusions-tree");
        save.setOnAction(event -> saveInclusions());
        reset.setOnAction(event -> {
            draw(lastFiles, lastCorpus);
            inclusionsOutcome.setText("the tree is back to profile.yaml as last saved");
        });
        inclusionsOutcome.setId("inclusions-outcome");
        // the sidebar scrolls, so the tree has a height of its own rather than the rest of one
        inclusions.view().setPrefHeight(TREE_HEIGHT);
        inclusions.captionedBy(Captions.on(inclusions.view(),
                "Untick a folder holding nothing you want. An unticked folder is never read,"
                        + " and a change makes the next walk another, so every run after it is new."));
        controls.addAll(List.of(inclusions.view(), save, reset));
        VBox content = new VBox(inclusions.view(), inclusionsOutcome, row(save, reset), notRelevant.pane());
        content.getStyleClass().add("inclusions");
        return content;
    }

    /** Draws no folder and no folder not relevant, and says nothing, as another working directory is chosen (ADR-469 §8). */
    void clear() {
        lastFiles = Snapshot.WorkingFiles.NONE;
        lastCorpus = Snapshot.CorpusFolders.NONE;
        notWalkedListed = List.of();
        inclusions.draw(Snapshot.CorpusFolders.NONE, List.of());
        inclusionsOutcome.setText("");
        notRelevant.clear();
    }

    /** Disables the tree, Save, Reset and the folders not relevant, or enables them as a snapshot of the act is drawn. */
    void disable(boolean disabled) {
        controls.forEach(control -> control.setDisable(disabled));
        notRelevant.disable(disabled);
    }

    /**
     * Draws the tree of the corpus root {@code corpus} lists, with each folder the profile's {@code foldersNotWalked}
     * lists unticked (ADR-345 §2); a value the walk cannot read is drawn as the walk reads it, every folder ticked, and
     * said. It reads and parses no file: it takes what the snapshot read (ADR-469 §9).
     */
    void draw(Snapshot.WorkingFiles files, Snapshot.CorpusFolders corpus) {
        lastFiles = files;
        lastCorpus = corpus;
        List<String> listed = InclusionsTree.listedIn(files.stated());
        if (!files.profileProblem().isEmpty()) {
            inclusionsOutcome.setText(files.profileProblem());
        } else if (InclusionsTree.unreadableIn(files.stated())) {
            inclusionsOutcome.setText(ProfileKey.FOLDERS_NOT_WALKED.key() + " in " + ProfileEdit.FILE_NAME
                    + " cannot be read, so the walk reads every folder and every folder is drawn ticked; a Save"
                    + " takes the value out");
        }
        notWalkedListed = listed;
        inclusions.draw(corpus, listed);
        notRelevant.draw(files);
    }

    /**
     * Gives the tree the listing the reader made of the folders opened, and keeps it for Reset to draw again (ADR-471
     * §2); nothing is drawn again.
     */
    void listed(Snapshot.CorpusFolders listing) {
        lastCorpus = listing;
        inclusions.listed(listing);
    }

    /**
     * Writes the profile's {@code foldersNotWalked} and nothing else (ADR-345 §2): the highest unticked folder of each
     * branch, the pieces already listed first; a value as the file states it is not written, a changed one is written
     * with the provenance filled in, and with no folder unticked and none kept the key is taken out.
     */
    private void saveInclusions() {
        Optional<Path> folder = folders.workingDirectory();
        if (folder.isEmpty()) {
            inclusionsOutcome.setText("name the working directory first");
            return;
        }
        ProfileKey key = ProfileKey.FOLDERS_NOT_WALKED;
        Map<ProfileKey, ProfileEdit.Stated> stated;
        try {
            stated = ProfileRow.statedIn(folder.get());
        } catch (IOException | IllegalArgumentException unreadable) {
            inclusionsOutcome.setText(String.valueOf(unreadable.getMessage()));
            return;
        }
        Optional<ProfileEdit.Stated> inFile = Optional.ofNullable(stated.get(key));
        List<String> pieces = inclusions.toWrite(notWalkedListed);
        String saidSo = "; the next walk is another, so every run after it is new";
        if (pieces.isEmpty()) {
            if (inFile.map(ProfileEdit.Stated::value).filter(value -> value != null && !value.isBlank()).isEmpty()) {
                inclusionsOutcome.setText("nothing was written: every folder is ticked and the profile lists none");
                return;
            }
            Optional<String> failed = state.write(folder.get(), ProfileEdit.FILE_NAME,
                    current -> ProfileEdit.without(current.orElseThrow(), key));
            inclusionsOutcome.setText(failed.orElse(key.key() + " is taken out of " + folder.get().resolve(
                    ProfileEdit.FILE_NAME) + saidSo));
            saved.run();
            return;
        }
        String value = String.join(java.io.File.pathSeparator, pieces);
        Optional<String> provenance = ProfileEdit.provenanceToSave(key, value, inFile);
        if (provenance.isEmpty()) {
            inclusionsOutcome.setText("nothing was written: the folders not walked are as " + ProfileEdit.FILE_NAME
                    + " states them");
            return;
        }
        Optional<String> refusal = ProfileEdit.refusalOfSave(key, value, provenance.get(), inFile, Optional.empty());
        if (refusal.isPresent()) {
            inclusionsOutcome.setText(refusal.get());
            return;
        }
        Optional<String> failed = state.write(folder.get(), ProfileEdit.FILE_NAME,
                current -> ProfileEdit.rewrite(current, key, value, provenance.get()));
        inclusionsOutcome.setText(failed.orElse(key.key() + " saved in " + folder.get().resolve(ProfileEdit.FILE_NAME)
                + saidSo));
        if (failed.isEmpty()) {
            saved.run();
        }
    }
}
