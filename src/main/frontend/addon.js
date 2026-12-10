// Stands for the frontend file of an add-on that compiles JavaScript from a
// string when it runs. The server never sees these strings.
export function compute() {
  const out = [];
  try {
    out.push('Function=' + new Function('a', 'return a * 2')(21));
  } catch (e) {
    out.push('Function blocked: ' + e.name);
  }
  try {
    out.push('eval=' + eval('6 * 7'));
  } catch (e) {
    out.push('eval blocked: ' + e.name);
  }
  return out.join('; ');
}
