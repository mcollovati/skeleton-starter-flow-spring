// Connector of com.acme.widgets.Gauge. The element runs init as its
// JavaScript initializer (Element.addJsInitializer with GaugeConnector). init
// installs element.$acmeGauge, which the element calls of GaugeJs use, and
// returns the cleanup that removes it.
export function init(element, labelFormatter) {
  element.classList.add('acme-gauge');
  element.innerHTML =
    '<div class="acme-gauge-bar"></div><span class="acme-gauge-label"></span>';
  const format = labelFormatter || ((value) => value + ' %');
  element.$acmeGauge = {
    setValue(value) {
      element.querySelector('.acme-gauge-bar').style.width = value + '%';
      element.querySelector('.acme-gauge-label').textContent = format(value);
    }
  };
  return () => {
    delete element.$acmeGauge;
    element.innerHTML = '';
    element.classList.remove('acme-gauge');
  };
}
