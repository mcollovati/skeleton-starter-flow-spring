// The Function and eval() overrides of the manual approach that the 25.3
// documentation described, unchanged except for the switch below: they are
// installed only when the page has <meta name="repro-overrides">, so that one
// build can run with and without them.
if (document.querySelector('meta[name="repro-overrides"]')) {
  const functions = new Map();
  // add-on frontend file (addon.js)
  functions.set('a,return a * 2', function (a) { return a * 2; });
  // Case A (off mode): the executeJs() string, as the override logged it
  functions.set("$0,$1,$2,$3,try{Promise.resolve((async function(){return (async function() { return 'executeJs ok ' + $0}).apply($1)})()).then($2,function(error){$3(''+error)})}catch(error){$3(''+error)}",
    function($0,$1,$2,$3) {try{Promise.resolve((async function(){return (async function() { return 'executeJs ok ' + $0}).apply($1)})()).then($2,function(error){$3(''+error)})}catch(error){$3(''+error)}
  });

  const evalCalls = new Map();
  evalCalls.set('6 * 7', 6 * 7);

  const originalFunction = window.Function;
  window.Function = function (...args) {
    const key = args.join(',');
    if (functions.has(key)) {
      return functions.get(key);
    }
    const code = args[args.length - 1];
    console.warn(`functions.set(${JSON.stringify(key)},\n  function(${args.slice(0, -1).join(',')}) {${code}\n});`);
    return originalFunction.apply(null, args);
  };

  const originalEval = window.eval;
  window.eval = function (script) {
    const originalArg = script;
    if (script.length > 1 && script.startsWith('(') && script.endsWith(')')) {
      script = script.substring(1, script.length - 1);
    }
    if (evalCalls.has(script)) {
      return evalCalls.get(script);
    }
    console.warn(`evalCalls.set(${JSON.stringify(script)}, ...)`);
    return originalEval(originalArg);
  };
  window.reproOverridesInstalled = true;
}
