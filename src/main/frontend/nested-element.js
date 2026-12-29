import { LitElement, html } from 'lit';
import { styles } from './nested-styles.js';

customElements.define('nested-element', class extends LitElement {
  static styles = styles;

  render() {
    return html`<p class="nested">Inside the shadow root: must be red</p>`;
  }
});
