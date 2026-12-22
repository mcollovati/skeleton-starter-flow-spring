package org.vaadin.example.nobundle;

/**
 * What a case is expected to show after Run in the current {@link Setup}.
 *
 * @param description
 *            the expectation in words, shown on the row
 * @param targetPattern
 *            a JavaScript regular expression for the text of the box, or
 *            empty to not check it
 * @param resultPattern
 *            a JavaScript regular expression for the text of the result, or
 *            empty to not check it
 * @param keyHint
 *            the keys to press in the box after Run, or empty
 * @param alsoCheck
 *            what the page can not see, such as the server log or the UIDL,
 *            or empty
 */
public record Expectation(String description, String targetPattern,
        String resultPattern, String keyHint, String alsoCheck) {

    /** The box shows the given text. */
    public static Expectation box(String text) {
        return new Expectation("box shows «" + text + "»",
                "^" + escape(text) + "$", "", "", "");
    }

    /** The result shows the given text. */
    public static Expectation result(String text) {
        return new Expectation("result shows «" + text + "»", "",
                "^" + escape(text) + "$", "", "");
    }

    /** The result matches a pattern, described in words. */
    public static Expectation resultLike(String description, String pattern) {
        return new Expectation("result shows " + description, "", pattern, "",
                "");
    }

    /**
     * The box keeps its text «Not run»: the JavaScript fails in the browser.
     *
     * @param why
     *            what fails, as the browser console shows it
     */
    public static Expectation unchanged(String why) {
        return new Expectation("box stays «Not run»; " + why, "^Not run$", "",
                "", "");
    }

    /** Press the given keys in the box after Run. */
    public Expectation afterKeys(String keys) {
        return new Expectation("press " + keys + " in the box, then "
                + description, targetPattern, resultPattern, keys, alsoCheck);
    }

    /** Something to check that the page can not see. */
    public Expectation also(String text) {
        return new Expectation(description, targetPattern, resultPattern,
                keyHint, text);
    }

    /** Escapes text for a JavaScript regular expression. */
    static String escape(String text) {
        return text.replaceAll("[.*+?^${}()|\\[\\]\\\\/]", "\\\\$0");
    }
}
