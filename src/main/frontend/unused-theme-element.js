import { LitElement, html } from 'lit';
// Not used on purpose: Vite removes the CSS from the bundle
import unused from './themes/foo/themed.css?inline';

customElements.define('unused-theme-element', class extends LitElement {
  render() {
    return html`<p>This component has no styles</p>`;
  }
});
