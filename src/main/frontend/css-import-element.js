import { LitElement, html, unsafeCSS } from 'lit';
import styles from './css-import.css?inline';

customElements.define('css-import-element', class extends LitElement {
  static styles = unsafeCSS(styles);

  render() {
    return html`<p class="css-import">Inside the shadow root: must be red</p>`;
  }
});
