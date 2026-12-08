package io.algernon.vespera.ui;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import javafx.scene.control.CheckBoxTreeItem;
import javafx.scene.control.Tooltip;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.control.cell.CheckBoxTreeCell;

/**
 * The folders to include, as a tree of the corpus root's folders each with a box (ADR-344 §1), which writes the profile's
 * {@code foldersNotWalked} (ADR-345 §2, ADR-340 §8): every one
 * ticked at first, an unticked folder standing unticked with every folder below it, and a folder with one below it
 * unticked half-ticked. A folder's subfolders are listed when it is first opened and never before, so a corpus root is
 * never walked to draw it, and no file's name is listed. What is written is the highest unticked folder of each branch,
 * each as occurrences' paths spell one (relative to the corpus root, {@code /} between its elements).
 */
final class InclusionsTree {

    private static final boolean NAMES_IGNORE_CASE =
            System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows");

    /** Set while the tree moves boxes itself, so that a box it moves is not read as the operator's tick. */
    private static boolean adjusting;

    /**
     * A folder of the tree, whose subfolders are read the first time it is opened. Each item is independent, because
     * JavaFX's dependent mode marks a parent unticked once every child is, and that would write the parent: a tick or
     * untick here is copied down to the folders loaded below by this class, and each folder above is half-ticked while
     * any below it is unticked, and never unticked because of what is below it.
     */
    private static final class Folder extends CheckBoxTreeItem<String> {

        private final Path path;
        private final String relative;
        private final InclusionsTree tree;
        private boolean loaded;
        private boolean handedOn;

        Folder(Path path, String relative, boolean selected, InclusionsTree tree) {
            super(path.getFileName() == null ? path.toString() : path.getFileName().toString());
            this.path = path;
            this.relative = relative;
            this.tree = tree;
            setIndependent(true);
            setSelected(selected);
            selectedProperty().addListener((observed, was, now) -> ticked(now));
            // once per folder, here: opens it the first time the operator expands it
            expandedProperty().addListener((observed, was, now) -> {
                if (now) {
                    load();
                }
            });
        }

        private void ticked(boolean now) {
            if (adjusting) {
                return;
            }
            adjusting = true;
            try {
                setIndeterminate(false);
                copyDown(this, now);
                for (TreeItem<String> up = getParent(); up instanceof Folder above; up = up.getParent()) {
                    if (!now) {
                        above.setIndeterminate(true);
                    } else {
                        boolean oneBelowUnticked = above.getChildren().stream()
                                .map(child -> (Folder) child).anyMatch(child -> !child.isSelected() || child.isIndeterminate());
                        above.setSelected(true);
                        above.setIndeterminate(oneBelowUnticked);
                    }
                }
            } finally {
                adjusting = false;
            }
        }

        private static void copyDown(Folder from, boolean now) {
            for (TreeItem<String> child : from.getChildren()) {
                Folder folder = (Folder) child;
                folder.setSelected(now);
                folder.setIndeterminate(false);
                copyDown(folder, now);
            }
        }

        @Override
        public boolean isLeaf() {
            return loaded && super.isLeaf();
        }

        /**
         * Gives the subfolders once, each ticked as this folder is, from the tree's latest listing; lists nothing (ADR-471
         * §2). Where the listing holds none for this folder it stays not loaded, keeps its arrow and is handed on, waiting.
         */
        void load() {
            if (loaded) {
                return;
            }
            List<String> names = tree.listing.subfolders().get(relative);
            if (names == null) {
                if (!handedOn && tree.handing) {
                    handedOn = true;
                    tree.waiting.add(this);
                    tree.handed.accept(relative);
                }
                return;
            }
            fill(names);
        }

        /** Gives the subfolders {@code names}, each ticked as this folder is, and marks it loaded. */
        private void fill(List<String> names) {
            loaded = true;
            List<Folder> found = new ArrayList<>();
            for (String name : names) {
                found.add(new Folder(path.resolve(name), relative.isEmpty() ? name : relative + "/" + name,
                        isSelected() && !isIndeterminate(), tree));
            }
            getChildren().setAll(found);
        }
    }

    /** The names of the folders directly under {@code path}, sorted as the tree sorts them; none where it cannot be listed. */
    static List<String> subfoldersOf(Path path) {
        List<String> found = new ArrayList<>();
        try (DirectoryStream<Path> entries = Files.newDirectoryStream(path, Files::isDirectory)) {
            for (Path entry : entries) {
                found.add(entry.getFileName().toString());
            }
        } catch (IOException | RuntimeException unreadable) {
            // a folder that cannot be listed has none to show
        }
        found.sort(String::compareToIgnoreCase);
        return found;
    }

    /** The name among {@code names} that {@code element} spells, without regard to case on Windows; null where none. */
    static String matching(List<String> names, String element) {
        if (names == null) {
            return null;
        }
        for (String name : names) {
            if (NAMES_IGNORE_CASE ? name.equalsIgnoreCase(element) : name.equals(element)) {
                return name;
            }
        }
        return null;
    }

    /** The folders {@code stated} lists as not walked, none where it lists none or the value cannot be read (ADR-345 §2). */
    static List<String> listedIn(Map<ProfileKey, ProfileEdit.Stated> stated) {
        ProfileEdit.Stated value = stated.get(ProfileKey.FOLDERS_NOT_WALKED);
        if (value == null || value.value() == null || value.value().isBlank()
                || !ProfileEdit.isReadable(ProfileKey.FOLDERS_NOT_WALKED, value.value())) {
            return List.of();
        }
        return List.of(value.value().split(java.util.regex.Pattern.quote(java.io.File.pathSeparator))).stream()
                .map(String::strip).filter(piece -> !piece.isEmpty()).toList();
    }

    /** Whether {@code stated} gives a value of the folders not walked that the walk cannot read. */
    static boolean unreadableIn(Map<ProfileKey, ProfileEdit.Stated> stated) {
        ProfileEdit.Stated value = stated.get(ProfileKey.FOLDERS_NOT_WALKED);
        return value != null && value.value() != null && !value.value().isBlank()
                && !ProfileEdit.isReadable(ProfileKey.FOLDERS_NOT_WALKED, value.value());
    }

    private final TreeView<String> view = new TreeView<>();
    private Tooltip caption;
    private Folder root;
    private List<String> unresolved = List.of();
    /** The latest listing the tree was given, and the folders waiting for one (ADR-471 §2). */
    private Snapshot.CorpusFolders listing = Snapshot.CorpusFolders.NONE;
    private final List<Folder> waiting = new ArrayList<>();
    private final Consumer<String> handed;
    private boolean handing = true;

    /** {@code handed} is handed the path of each folder opened that the listing does not hold (ADR-471 §2). */
    InclusionsTree(Consumer<String> handed) {
        this.handed = handed;
        view.setShowRoot(false);
        view.setCellFactory(tree -> new CheckBoxTreeCell<>() {
            @Override
            public void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                // ADR-462 §3: the tick box this row draws carries the tree's caption, as a row drawn later does
                if (caption != null && getGraphic() != null) {
                    Captions.onEveryControlUnder(getGraphic(), caption);
                }
            }
        });
    }

    /** The tree's caption, which each tick box a row draws carries as well (ADR-462 §3). */
    void captionedBy(Tooltip tooltip) {
        caption = tooltip;
    }

    TreeView<String> view() {
        return view;
    }

    /**
     * Draws the tree of the corpus root {@code listed} holds, with each folder of {@code notWalked} unticked, listing
     * nothing itself. A folder listed that is no longer there, or where no tree can be drawn, is kept for the next save as
     * it stands.
     */
    void draw(Snapshot.CorpusFolders listed, List<String> notWalked) {
        root = null;
        unresolved = List.of();
        listing = listed;
        waiting.clear();
        view.setRoot(null);
        if (listed.corpusRoot().isEmpty() || !listed.isFolder()) {
            unresolved = List.copyOf(notWalked);
            return;
        }
        // drawing asks the reader for nothing: a folder not listed is kept for the next save as it stands
        handing = false;
        try {
            root = new Folder(listed.corpusRoot().get(), "", true, this);
            root.load();
            root.setExpanded(true);
            List<String> missing = new ArrayList<>();
            for (String piece : notWalked) {
                if (!untick(root, piece.split("/"), 0)) {
                    missing.add(piece);
                }
            }
            unresolved = missing;
        } finally {
            handing = true;
        }
        view.setRoot(root);
    }

    /**
     * Gives each folder waiting that {@code latest} now holds its subfolders, ticked as the folder stands, and marks it
     * loaded; no other box moves and nothing is drawn again (ADR-471 §2).
     */
    void listed(Snapshot.CorpusFolders latest) {
        listing = latest;
        for (Folder folder : List.copyOf(waiting)) {
            List<String> names = latest.subfolders().get(folder.relative);
            if (names != null) {
                waiting.remove(folder);
                folder.fill(names);
            }
        }
    }

    /** Loads down the elements of a listed folder, only along its own path, and unticks it; false where it is not there. */
    private static boolean untick(Folder from, String[] elements, int at) {
        from.load();
        for (TreeItem<String> child : from.getChildren()) {
            String name = child.getValue();
            if (NAMES_IGNORE_CASE ? name.equalsIgnoreCase(elements[at]) : name.equals(elements[at])) {
                Folder next = (Folder) child;
                if (at == elements.length - 1) {
                    next.setSelected(false);
                    return true;
                }
                return untick(next, elements, at + 1);
            }
        }
        return false;
    }

    /**
     * What a save writes (ADR-345 §2): the highest unticked folder of each branch and each folder {@code listed} that
     * names no folder there, kept as stated; the pieces already {@code listed} come first, in their order, and the others
     * after them, in the tree's order.
     */
    List<String> toWrite(List<String> listed) {
        List<String> unticked = new ArrayList<>();
        if (root != null) {
            collect(root, unticked);
        }
        List<String> written = new ArrayList<>();
        for (String piece : listed) {
            boolean kept = unresolved.contains(piece) || unticked.stream().anyMatch(each -> same(each, piece));
            if (kept && !written.contains(piece)) {
                written.add(piece);
            }
        }
        for (String each : unticked) {
            if (listed.stream().noneMatch(piece -> same(each, piece))) {
                written.add(each);
            }
        }
        return written;
    }

    /** Whether the two spell one folder, element by element and without regard to case on Windows (ADR-340 §8.2). */
    private static boolean same(String a, String b) {
        return NotRelevantFolders.lies(a, b) && NotRelevantFolders.lies(b, a);
    }

    private static void collect(Folder from, List<String> into) {
        for (TreeItem<String> child : from.getChildren()) {
            Folder folder = (Folder) child;
            if (folder.isIndeterminate()) {
                collect(folder, into);
            } else if (!folder.isSelected()) {
                into.add(folder.relative);
            }
        }
    }

    /** Whether the tree holds a folder, so that the operator has something to untick. */
    boolean isDrawn() {
        return root != null;
    }

    /** Whether {@code spelling} can be held by a path the system reads (a guard for the corpus root field). */
    static Optional<Path> pathOf(String spelling) {
        try {
            return spelling.isBlank() ? Optional.empty() : Optional.of(Path.of(spelling.stripTrailing()));
        } catch (InvalidPathException cannotBeHeld) {
            return Optional.empty();
        }
    }
}
