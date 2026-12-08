package inf2py;

import inf2py.core.Quotes;

/** D134: a quote copied from what a document shows is found in the file that holds it, whatever the markup. */
public class QuotesTest {

    static final String HTML = "<html><head><style>p { color: red }</style></head><body><!-- note --><p>The <b>job</b>&nbsp;name is stored in "
            + "<code>PER_JOBS_F_TL</code>.<br>Jobs &amp; grades are date&#8209;effective&mdash;see &ldquo;Workforce&rdquo; (page&#xA0;4).</p>"
            + "<table><tr><td>JOB_ID</td><td>Primary\n   key</td></tr></table><ul><li>First</li><li>Second</li></ul></body></html>";

    public void testAQuoteIsFoundAcrossTagsEntitiesAndTypography() {
        Check.that(Quotes.holds(HTML, true, "The job name is stored in PER_JOBS_F_TL."), "inline tags and a non-breaking space");
        Check.that(Quotes.holds(HTML, true, "Jobs & grades are date-effective-see \"Workforce\" (page 4)."), "entities, dashes and curly quotes");
        Check.that(Quotes.holds(HTML, true, "Jobs & grades are date‑effective—see “Workforce”"), "the same, copied with its typography");
        Check.that(Quotes.holds(HTML, true, "JOB_ID Primary key"), "table cells are apart, not glued");
        Check.that(Quotes.holds(HTML, true, "First Second"), "list items are apart");
        Check.that(Quotes.holds("Line one\r\n   line  two", false, "one line two"), "plain text: white space only");
    }

    public void testWhatIsNotInTheFileIsNotFound() {
        Check.that(!Quotes.holds(HTML, true, "The job name is held in PER_JOBS_F_TL."), "another word");
        Check.that(!Quotes.holds(HTML, true, "name job"), "another order");
        Check.that(!Quotes.holds(HTML, true, "color: red"), "a style sheet is not the document's text");
        Check.that(!Quotes.holds(HTML, true, "  "), "an empty quote");
        Check.that(!Quotes.holds(HTML, false, "The job name is stored in"), "an HTML file read as plain text keeps its tags");
    }
}
