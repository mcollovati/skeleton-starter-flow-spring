import { LitElement, html, unsafeCSS } from 'lit';
import styles from './plain-then-inline.css?inline';

customElements.define('plain-then-inline', class extends LitElement {
  static styles = unsafeCSS(styles);

  render() {
    return html`<p class="plain-then-inline">Inside the shadow root: must be red</p>`;
  }
});
