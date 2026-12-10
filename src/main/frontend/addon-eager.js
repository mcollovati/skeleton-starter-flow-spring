// An add-on module that compiles strings while it loads. Its component is in
// the main layout, so it is in the same chunk as csp-overrides.js.
import { run } from './addon.js';
document.documentElement.dataset.addonEager = run();
