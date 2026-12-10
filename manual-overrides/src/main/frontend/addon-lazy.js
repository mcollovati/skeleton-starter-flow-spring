// An add-on module that compiles strings while it loads. Its component is
// only in LazyView, so it is in the chunk of that route.
import { run } from './addon.js';
document.documentElement.dataset.addonLazy = run();
