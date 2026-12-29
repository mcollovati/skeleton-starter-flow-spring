import { LitElement, html, unsafeCSS } from 'lit';
import styles from './inline-then-plain.css?inline';

customElements.define('inline-then-plain', class extends LitElement {
  static styles = unsafeCSS(styles);

  render() {
    return html`<p class="inline-then-plain">Inside the shadow root: must be red</p>`;
  }
});
