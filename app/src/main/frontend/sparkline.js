// Connector of org.vaadin.example.Sparkline. The element runs init as its
// JavaScript initializer (Element.addJsInitializer with SparklineConnector),
// each time the browser creates its DOM element. init installs
// element.$sparkline, which the element calls of SparklineJs use, and returns
// the cleanup that removes it.
export function init(element) {
  element.classList.add('sparkline');
  element.innerHTML =
    '<svg width="200" height="40" viewBox="0 0 200 40"><polyline fill="none" stroke="currentColor" stroke-width="2"></polyline></svg>';
  element.$sparkline = { setValues: (values) => draw(element, values) };
  return () => {
    delete element.$sparkline;
    element.innerHTML = '';
    element.classList.remove('sparkline');
  };
}

function draw(element, values) {
  const max = Math.max(1, ...values);
  const step = values.length > 1 ? 200 / (values.length - 1) : 0;
  const points = values.map((v, i) => `${i * step},${40 - (v / max) * 38}`);
  element.querySelector('polyline').setAttribute('points', points.join(' '));
  element.dataset.points = String(values.length);
}
