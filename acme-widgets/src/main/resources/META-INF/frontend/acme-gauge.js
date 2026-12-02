// Connector of com.acme.widgets.Gauge, reached through a global variable.
window.acmeGauge = {
  init(element, labelFormat) {
    element.classList.add('acme-gauge');
    element.innerHTML =
      '<div class="acme-gauge-bar"></div><span class="acme-gauge-label"></span>';
    // The label format is a JavaScript expression from the server
    element.$acmeFormat = new Function('value', 'return ' + labelFormat + ';');
  },
  setValue(element, value) {
    element.querySelector('.acme-gauge-bar').style.width = value + '%';
    element.querySelector('.acme-gauge-label').textContent =
      element.$acmeFormat(value);
  }
};
