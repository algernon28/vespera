package io.algernon.vespera.ui;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javafx.geometry.Bounds;
import javafx.scene.Parent;
import javafx.scene.layout.Region;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** #998 diagnostic, not for merge: prints what each Profile title measures at the first size, 20 openings. Asserts nothing. */
class ProfileTitlesMeasuredOnThisPlatformDiagnosticTest {

    @Test
    void printsTheTitlesMeasures(@TempDir Path folder) throws Exception {
        List<String> out = new ArrayList<>();
        out.add("os=" + System.getProperty("os.name") + " javafx=" + System.getProperty("javafx.runtime.version"));
        for (int n = 0; n < 20; n++) {
            Path f = Files.createDirectories(folder.resolve("r" + n));
            ControlPanelState state = WindowForTests.aState(f, SleepingJar.runtime());
            state.hold(new LaunchValues(Files.createDirectories(f.resolve("corpus")).toString(),
                    Files.createDirectories(f.resolve("working")).toString(), "", "", "", "", "", ""));
            try (WindowForTests window = WindowForTests.shown(state)) {
                window.openProfile();
                Stage profile = window.profileWindow();
                int at = n;
                out.add(window.readProfile(root -> measured(root, profile, at == 0)));
            }
        }
        System.out.println("DIAG998-BEGIN\n" + String.join("\n", out) + "\nDIAG998-END");
        throw new AssertionError("#998 diagnostic: fails on purpose so CI uploads its output");
    }

    private static String measured(Parent root, Stage stage, boolean everyTitle) {
        StringBuilder b = new StringBuilder(String.format("stage %.1f scene %.1f renderScale %.2f%n", stage.getWidth(),
                stage.getScene().getWidth(), stage.getRenderScaleX()));
        double least = Double.MAX_VALUE;
        String leastAt = "";
        List<String> cut = new ArrayList<>();
        for (ProfileKey key : ProfileKey.values()) {
            var found = HeadlessToolkit.nodeWithId(root, "profile-" + key.key() + ".title");
            if (found.isEmpty()) {
                b.append("  no title for ").append(key.key()).append('\n');
                continue;
            }
            SelectableText.Line t = (SelectableText.Line) found.get();
            Text drawn = (Text) t.lookup(".text");
            Bounds tb = t.sceneToLocal(drawn.localToScene(drawn.getLayoutBounds()));
            double right = t.getWidth() - t.getInsets().getRight();
            double room = right + 1 - tb.getMaxX();
            Region titles = (Region) t.getParent();
            Region row = (Region) titles.getParent().getParent();
            if (room < least) {
                least = room;
                leastAt = key.key();
            }
            if (t.ellipsis().isVisible()) {
                cut.add(key.key());
            }
            if (everyTitle || t.ellipsis().isVisible()) {
                b.append(String.format("  %-34s font=%s %.2f text=%.3f pref=%.3f line=%.3f insets=%s textMinX=%.3f"
                                + " textMaxX=%.3f right=%.3f room=%.3f titles=%.3f titlesPref=%.3f row=%.3f cap=%.3f"
                                + " ellipsis=%s%n", key.key(), t.getFont().getName(), t.getFont().getSize(),
                        drawn.getLayoutBounds().getWidth(), t.prefWidth(-1), t.getWidth(), t.getInsets(),
                        tb.getMinX(), tb.getMaxX(), right, room, titles.getWidth(), titles.prefWidth(-1),
                        row.getWidth(), row.getWidth() * 0.45, t.ellipsis().isVisible()));
            }
        }
        b.append(String.format("  least room %.3f at %s; cut %s", least, leastAt, cut));
        return b.toString();
    }
}
