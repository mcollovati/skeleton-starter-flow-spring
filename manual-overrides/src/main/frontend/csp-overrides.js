// REPRODUCER ONLY: skip the script when the page has
// <meta name="repro-no-overrides">, so one build covers the baseline too.
// Everything inside the block is the script as the documentation shows it.
if (!document.querySelector('meta[name="repro-no-overrides"]')) {

// The strings that the add-on compiles, mapped to functions written in advance
const functions = new Map();
functions.set('value,return value.toFixed(2)',
  function (value) { return value.toFixed(2); });

const evalResults = new Map();
evalResults.set('(function (x) { return x * 2; })',
  function (x) { return x * 2; });

const originalFunction = window.Function;
window.Function = function (...args) {
  const key = args.join(',');
  if (functions.has(key)) {
    return functions.get(key);
  }
  console.warn('No entry for new Function(): ' + JSON.stringify(key));
  return originalFunction.apply(null, args);
};
// Keeps `instanceof Function` working
window.Function.prototype = originalFunction.prototype;

const originalEval = window.eval;
window.eval = function (script) {
  if (evalResults.has(script)) {
    return evalResults.get(script);
  }
  console.warn('No entry for eval(): ' + JSON.stringify(script));
  return originalEval(script);
};

}
