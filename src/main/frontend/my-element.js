import { LitElement, html, unsafeCSS } from 'lit';
import styles from './my-element.css?inline';

customElements.define('my-element', class extends LitElement {
  static styles = unsafeCSS(styles);

  render() {
    return html`<p class="issue">Inside the shadow root: must be red</p>`;
  }
});
