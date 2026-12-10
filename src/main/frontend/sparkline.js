// Connector of org.vaadin.example.pagecalls.Sparkline. Its functions are exported and
// called through SparklineConnector (JsModuleInvokers).
export function init(element, values) {
  element.classList.add('sparkline');
  element.innerHTML =
    '<svg width="200" height="40" viewBox="0 0 200 40"><polyline fill="none" stroke="currentColor" stroke-width="2"></polyline></svg>';
  update(element, values);
}

export function update(element, values) {
  const max = Math.max(1, ...values);
  const step = values.length > 1 ? 200 / (values.length - 1) : 0;
  const points = values.map((v, i) => `${i * step},${40 - (v / max) * 38}`);
  element.querySelector('polyline').setAttribute('points', points.join(' '));
  element.dataset.points = String(values.length);
}

// Draws an empty chart without data (SafeSparklineConnector.setup)
export function setup(element) {
  init(element, []);
}
