import { LitElement, html } from 'lit';
import './plain.css';

customElements.define('plain-element', class extends LitElement {
  render() {
    return html`<p>This component has no styles</p>`;
  }
});
