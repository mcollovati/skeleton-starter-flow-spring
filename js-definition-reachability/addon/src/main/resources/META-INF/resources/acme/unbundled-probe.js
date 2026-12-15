// A static file, served at /acme/unbundled-probe.js and not processed by the
// build. UnbundledJs.absoluteImport (S15) imports it by its absolute path.
export function probe() {
  return 'probe';
}
