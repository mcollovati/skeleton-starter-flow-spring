// Stands for the frontend file of an add-on that compiles strings when its
// function is called. The server never sees these strings.
export function compute() {
  return run();
}

export function run() {
  const out = [];
  try {
    out.push('Function=' + new Function('value', 'return value.toFixed(2)')(3.14159));
  } catch (e) {
    out.push('Function blocked: ' + e.name);
  }
  try {
    out.push('eval=' + eval('(function (x) { return x * 2; })')(21));
  } catch (e) {
    out.push('eval blocked: ' + e.name);
  }
  out.push('instanceof=' + ((() => {}) instanceof Function));
  return out.join('; ');
}
