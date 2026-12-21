package org.vaadin.example.stringfallback;

/**
 * What a case of {@link StringFallbackView} is expected to show after Run in
 * the current {@link Setup}.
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
 *            what the page can not see, such as the server log, or empty
 */
record Expectation(String description, String targetPattern,
        String resultPattern, String keyHint, String alsoCheck) {

    private static final String NOT_INCLUDED = " declares JavaScript that"
            + " was not included when creating the production bundle";

    /** The box shows the given text. */
    static Expectation box(String text) {
        return new Expectation("box shows «" + text + "»",
                "^" + escape(text) + "$", "", "", "");
    }

    /** The result shows the given text. */
    static Expectation result(String text) {
        return new Expectation("result shows «" + text + "»", "",
                "^" + escape(text) + "$", "", "");
    }

    /**
     * Getting the implementation threw on the server, naming the given
     * definition; the box stays as it was.
     */
    static Expectation thrown(String definition) {
        return new Expectation(
                "result shows «failed: java.lang.IllegalStateException: …"
                        + definition + " declares JavaScript that was not"
                        + " included …»; nothing runs in the browser",
                "", "^" + escape("failed: java.lang.IllegalStateException: "
                        + "com.acme.addon.unbundled." + definition
                        + NOT_INCLUDED),
                "", "");
    }

    /** Nothing happens: the box keeps its text and the result stays empty. */
    static Expectation nothing() {
        return new Expectation("nothing happens: box stays «Not run», no result",
                "^Not run$", "^$", "", "");
    }

    Expectation withBox(String text) {
        return new Expectation(description + "; box shows «" + text + "»",
                "^" + escape(text) + "$", resultPattern, keyHint, alsoCheck);
    }

    Expectation afterKeys(String keys) {
        return new Expectation("press " + keys + " in the box, then "
                + description, targetPattern, resultPattern, keys, alsoCheck);
    }

    Expectation also(String text) {
        return new Expectation(description, targetPattern, resultPattern,
                keyHint, text);
    }

    Expectation describedAs(String text) {
        return new Expectation(text, targetPattern, resultPattern, keyHint,
                alsoCheck);
    }

    /** Escapes text for a JavaScript regular expression. */
    static String escape(String text) {
        return text.replaceAll("[.*+?^${}()|\\[\\]\\\\/]", "\\\\$0");
    }
}
