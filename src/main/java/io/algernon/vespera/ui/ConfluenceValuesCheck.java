package io.algernon.vespera.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The window's copy of the rule {@code ConfluenceSite} refuses a publish by (ADR-487 §1): which of the Confluence values
 * a profile leaves missing, in the jar's order and words, and whether it names the parent both by id and by title. The
 * window links no jar class (ADR-285), so the rule is held here and a test holds the two alike.
 *
 * @param missing the keys not set, blank counting as not set
 * @param parentNamedTwice true where the parent is named by both confluenceFolderId and confluenceFolderTitle
 */
public record ConfluenceValuesCheck(List<String> missing, boolean parentNamedTwice) {

    public ConfluenceValuesCheck {
        missing = List.copyOf(missing);
    }

    /** The check of five values, any of which may be null. */
    public static ConfluenceValuesCheck of(String baseUrl, String spaceKey, String folderId, String folderTitle,
            String email) {
        List<String> missing = new ArrayList<>();
        if (blank(baseUrl)) {
            missing.add("confluenceBaseUrl");
        }
        if (blank(spaceKey)) {
            missing.add("confluenceSpaceKey");
        }
        if (blank(folderId) && blank(folderTitle)) {
            missing.add("confluenceFolderId or confluenceFolderTitle");
        }
        if (blank(email)) {
            missing.add("confluenceEmail");
        }
        return new ConfluenceValuesCheck(missing, !blank(folderId) && !blank(folderTitle));
    }

    /** The check of the values a profile states. */
    static ConfluenceValuesCheck of(Map<ProfileKey, ProfileEdit.Stated> stated) {
        return of(value(stated, ProfileKey.CONFLUENCE_BASE_URL), value(stated, ProfileKey.CONFLUENCE_SPACE_KEY),
                value(stated, ProfileKey.CONFLUENCE_FOLDER_ID), value(stated, ProfileKey.CONFLUENCE_FOLDER_TITLE),
                value(stated, ProfileKey.CONFLUENCE_EMAIL));
    }

    /** True where the box of Confluence cannot be ticked: the site, the space or the parent is missing, or the parent is named twice. */
    boolean boxCannotBeTicked() {
        return parentNamedTwice || missing.stream().anyMatch(key -> !key.equals("confluenceEmail"));
    }

    /** True where only the email is missing. */
    boolean onlyTheEmailIsMissing() {
        return !parentNamedTwice && missing.equals(List.of("confluenceEmail"));
    }

    /** The line that says why the box cannot be ticked. */
    String line() {
        List<String> keys = missing.stream().filter(key -> !key.equals("confluenceEmail")).toList();
        if (keys.isEmpty()) {
            return "Confluence cannot be ticked: the parent is named both by confluenceFolderId and by"
                    + " confluenceFolderTitle. Clear one in the Profile window.";
        }
        return "Confluence cannot be ticked: " + String.join(", ", keys)
                + (keys.size() == 1 ? " is not set. Set it" : " are not set. Set each key") + " in the Profile window.";
    }

    private static String value(Map<ProfileKey, ProfileEdit.Stated> stated, ProfileKey key) {
        ProfileEdit.Stated held = stated.get(key);
        return held == null ? null : held.value();
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }
}
