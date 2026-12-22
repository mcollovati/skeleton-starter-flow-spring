package org.vaadin.example.nobundle;

import com.vaadin.flow.dom.Element;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

/**
 * Shows on each row of a page whether what happened is what the current
 * setup expects. It runs in the browser, because the box is changed by
 * JavaScript that the server does not see.
 * <p>
 * It is a definition of the application like the add-on's, and has no
 * import, so it gets to the browser the same way: as a string in development
 * mode with CSP off and no bundle of the project, from the bundle otherwise.
 * It has no marker comment, so NoBundleIT does not look for it.
 * <p>
 * The verdict is "not run yet" until Run is pressed. Then it is "as
 * expected" when the box and the result match the patterns, "waiting" for up
 * to two seconds after Run or a key press (or until a key is pressed, when
 * the row needs one), and "differs" after that. It follows later changes too,
 * so a row that should stay unchanged turns red if something arrives late.
 */
@JsDefinition
public interface VerdictJs extends JsInvokers {

    @JsExpression("""
            const [target, result, run, verdict] = [$0, $1, $2, $3];
            const targetPattern = $4 ? new RegExp($4) : null;
            const resultPattern = $5 ? new RegExp($5) : null;
            const keyHint = $6;
            let actedAt = 0;
            let keyed = false;
            let timer;
            const show = (state, text) => {
              verdict.textContent = text;
              verdict.dataset.state = state;
              verdict.style.color = state === 'ok' ? 'green'
                  : state === 'bad' ? 'crimson' : 'gray';
              verdict.style.fontWeight = state === 'idle' ? 'normal' : 'bold';
            };
            const matches = () =>
                (!targetPattern || targetPattern.test(target.textContent))
                && (!resultPattern || resultPattern.test(result.textContent));
            const evaluate = () => {
              if (!actedAt) {
                show('idle', 'not run yet');
              } else if (matches()) {
                show('ok', 'PASS: as expected');
              } else if (keyHint && !keyed) {
                show('wait', 'now press ' + keyHint + ' in the box');
              } else if (Date.now() - actedAt < 2000) {
                show('wait', '\\u2026 waiting');
              } else {
                show('bad', 'FAIL: differs, box \\u00ab' + target.textContent
                    + '\\u00bb, result \\u00ab' + result.textContent + '\\u00bb');
              }
            };
            const act = () => {
              actedAt = Date.now();
              evaluate();
              clearTimeout(timer);
              timer = setTimeout(evaluate, 2100);
            };
            run.addEventListener('click', act);
            target.addEventListener('keydown', () => {
              if (actedAt) {
                keyed = true;
                act();
              }
            });
            const observer = new MutationObserver(evaluate);
            const options = { childList: true, characterData: true, subtree: true };
            observer.observe(target, options);
            observer.observe(result, options);
            evaluate();
            """)
    void watch(Element target, Element result, Element run, Element verdict,
            String targetPattern, String resultPattern, String keyHint);
}
