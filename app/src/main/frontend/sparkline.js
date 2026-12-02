// Connector of org.vaadin.example.Sparkline, reached through a global variable.
window.Acme = window.Acme || {};
window.Acme.sparkline = {
  init(element, values) {
    element.classList.add('sparkline');
    element.innerHTML =
      '<svg width="200" height="40" viewBox="0 0 200 40"><polyline fill="none" stroke="currentColor" stroke-width="2"></polyline></svg>';
    this.update(element, values);
  },
  update(element, values) {
    const max = Math.max(1, ...values);
    const step = values.length > 1 ? 200 / (values.length - 1) : 0;
    const points = values.map((v, i) => `${i * step},${40 - (v / max) * 38}`);
    element.querySelector('polyline').setAttribute('points', points.join(' '));
    element.dataset.points = String(values.length);
  }
};
