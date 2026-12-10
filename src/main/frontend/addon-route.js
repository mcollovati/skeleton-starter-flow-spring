// An add-on module that compiles strings while it loads. Its component is in
// MainView, the route, not in the layout that has csp-overrides.js.
import { run } from './addon.js';
document.documentElement.dataset.addonRoute = run();
