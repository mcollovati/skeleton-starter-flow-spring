import { LitElement, html, unsafeCSS } from 'lit';
import styles from './ts-element.css?inline';

customElements.define('ts-element', class extends LitElement {
  static styles = unsafeCSS(styles);

  render() {
    return html`<p class="typescript">Inside the shadow root: must be red</p>`;
  }
});
