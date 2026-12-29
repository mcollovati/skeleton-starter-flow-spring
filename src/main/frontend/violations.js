// Each function violates Vaadin's strict policy once, except where noted. The
// id makes the origin unique, since the server logs an origin only once.

const otherOrigin = (id) => `https://${id}.blocked.invalid/a.png?token=secret`;

function createImage(id) {
  const image = document.createElement('img');
  image.alt = '';
  image.src = otherOrigin(id);
  return image;
}

const violations = {
  image: (id) => document.body.append(createImage(id)),

  shadowImage: (id) => {
    const host = document.createElement('div');
    host.attachShadow({ mode: 'closed' }).append(createImage(id));
    document.body.append(host);
  },

  detachedImage: (id) => void createImage(id),

  fetchOtherOrigin: (id) => void fetch(otherOrigin(id)).catch(() => {}),

  frame: (id) => {
    const frame = document.createElement('iframe');
    frame.src = otherOrigin(id);
    document.body.append(frame);
  },

  // No violation: 'strict-dynamic' allows a script that a script adds
  inlineScript: () => {
    const script = document.createElement('script');
    script.textContent = 'window.inlineScriptRan = true;';
    document.body.append(script);
  },

  inlineHandler: () => {
    const element = document.createElement('span');
    element.setAttribute('onclick', 'window.inlineHandlerRan = true');
    document.body.append(element);
    // Firefox reports the handler when it is set, Chrome when it runs
    element.click();
  },

  evalString: () => void window.eval('1 + 1'),

  // On a line of its own: the server logs each place once
  evalForSample: () => void window.eval('"text of the sample"'),

  newFunction: () => void new Function('return 1'),

  blobWorker: () => {
    const url = URL.createObjectURL(new Blob([''], { type: 'text/javascript' }));
    new Worker(url).terminate();
  },

  sameImageTwice: (id) => {
    for (let i = 0; i < 5; i++) {
      document.body.append(createImage(id));
    }
  },

  twoEvalsSamePlace: () => {
    for (const code of ['"first string"', '"second string"']) {
      window.eval(code);
    }
  },

  srcdocFrame: (id) => {
    const frame = document.createElement('iframe');
    frame.srcdoc = `<img alt="" src="${otherOrigin(id)}">`;
    document.body.append(frame);
  },

  flood: (id) => {
    for (let i = 0; i < 150; i++) {
      document.body.append(createImage(`${id}-${i}`));
    }
  },

  manyFromOneOrigin: (id) => {
    for (let i = 0; i < 150; i++) {
      const image = createImage(id);
      image.src = otherOrigin(id).replace('a.png', `${i}.png`);
      document.body.append(image);
    }
  },

  manyFromOneOriginThenEval: (id) => {
    violations.manyFromOneOrigin(id);
    setTimeout(() => new Function('return "after the flood"'), 1000);
  },

  // Not a violation: what a client can send on its own
  forgedLineBreak: (id) => sendForged({ blockedURI: `${id}\n2026-01-01 ERROR forged entry` }),

  forgedUnicodeLineBreak: (id) =>
    sendForged({ blockedURI: `${id}\u0085NEL\u2028LS forged entry` }),

  forgedNull: () => dispatchReports([null])
};

function sendForged(values) {
  const report = {
    effectiveDirective: 'img-src',
    blockedURI: '',
    sourceFile: '',
    lineNumber: 0,
    columnNumber: 0,
    sample: '',
    ...values
  };
  dispatchReports([report]);
}

function dispatchReports(detail) {
  document.body.dispatchEvent(
    new CustomEvent('vaadin-content-security-policy-violations', { detail })
  );
}

document.addEventListener('click', (event) => {
  const name = event.target.dataset?.violation;
  if (name) {
    violations[name](`${name}-${crypto.randomUUID()}`);
  }
});

// For BrowserReportsIT
window.violations = violations;
