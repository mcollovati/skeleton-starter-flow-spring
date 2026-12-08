// Probe connector for the /initializers view (vaadin/flow#27771). Each step
// is written to window.__initLog, which recording/initializers.mjs reads.
const log = () => (window.__initLog = window.__initLog || []);

// Installs element.$probe and returns the cleanup. Logs whether this is the
// module, as for a call through Page.executeModuleJs.
export function install(element, label) {
  const self = this && typeof this.install === 'function' ? 'module' : 'other';
  log().push(`init:${label}:${self}`);
  element.$probe = label;
  return () => {
    log().push(`cleanup:${label}`);
    delete element.$probe;
  };
}

// The same, but the cleanup arrives one second later, as a promise.
export async function installLater(element, label) {
  await new Promise((resolve) => setTimeout(resolve, 1000));
  return install.call(this, element, label);
}

// Returns something that is not a cleanup.
export function installBad(element, label) {
  log().push(`init:${label}:bad`);
  return 42;
}

// A page call (Page.executeModuleJs) that needs the connector.
export function pageCall(element, label) {
  log().push(`page:${label}:${element && element.$probe ? 'ok' : 'missing'}`);
}

// For a method that declares a result.
export function installWithResult(element) {
  return null;
}

// Logs the data it gets, to show which content of a mutable argument is sent
// when the initializer runs again.
export function installWithData(element, label, data) {
  log().push(`init:${label}:data=${data.join('|')}`);
  element.$probe = label;
  return () => {
    log().push(`cleanup:${label}`);
    delete element.$probe;
  };
}

// Logs what it gets for another element: connected, detached or a non-element.
export function installWith(element, label, other) {
  const state = other instanceof Element ? (other.isConnected ? 'connected' : 'detached') : String(other);
  log().push(`init:${label}:other=${state}`);
  element.$probe = label;
  return () => {
    log().push(`cleanup:${label}`);
    delete element.$probe;
  };
}

// Throws before it returns, so no promise is ever made.
export function installThrows(element, label) {
  log().push(`init:${label}:throws`);
  throw new Error(`probe ${label} throws`);
}

// Shows the log on the page, in the box with id init-log, for a reviewer who
// does not read the browser console. "Clear" hides the entries so far, but
// keeps window.__initLog, which recording/initializers.mjs reads.
let shownFrom = 0;
setInterval(() => {
  const box = document.getElementById('init-log');
  if (box) {
    const entries = log().slice(shownFrom);
    box.textContent = entries.length ? entries.slice(-20).join('\n') : '(empty)';
  }
}, 300);
document.addEventListener('click', (e) => {
  if (e.target instanceof Element && e.target.id === 'init-log-clear') {
    shownFrom = log().length;
  }
});
