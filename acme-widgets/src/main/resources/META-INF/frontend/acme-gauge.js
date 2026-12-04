// Connector of com.acme.widgets.Gauge, called through GaugeConnector.
export function init(element, labelFormatter) {
  element.classList.add('acme-gauge');
  element.innerHTML =
    '<div class="acme-gauge-bar"></div><span class="acme-gauge-label"></span>';
  element.$acmeFormat = labelFormatter || ((value) => value + ' %');
}

export function setValue(element, value) {
  element.querySelector('.acme-gauge-bar').style.width = value + '%';
  element.querySelector('.acme-gauge-label').textContent =
    element.$acmeFormat(value);
}
