// Loses messages of the push WebSocket, as a bad connection does. The "lose"
// query parameter is a comma separated list of:
//   push      the 6th message from the server
//   click     the first message with a click that the client sends after that
//   response  the first response from the server after that (not a push)
// Without the parameter nothing is lost.
//
// window.lossyPush.log lists what happened after the loss of the push message.
(function () {
  const lose = new Set((new URLSearchParams(location.search).get('lose') ?? '').split(',').filter(Boolean));
  const state = { pushLost: false, log: [] };
  window.lossyPush = state;

  const PUSH_TO_LOSE = 6;
  let received = 0;
  const start = performance.now();
  const log = (what, message) => {
    const seconds = ((performance.now() - start) / 1000).toFixed(2);
    const entry = `${seconds.padStart(6)}s ${what} ${message}`;
    state.log.push(entry);
    console.info('lossy-push.js:', entry);
  };
  const loseOnce = (what) => lose.delete(what);

  function keepReceived(data) {
    if (!data.includes('"syncId"')) {
      return true; // Atmosphere heartbeat or handshake
    }
    received++;
    const isResponse = !data.includes('"async"');
    const summary = `syncId=${/"syncId":(\d+)/.exec(data)[1]} clientId=${/"clientId":(\d+)/.exec(data)?.[1]}`
      + (data.includes('"resynchronize":true') ? ' RESYNC' : '');
    if (received >= PUSH_TO_LOSE && !isResponse && loseOnce('push')) {
      state.pushLost = true;
      log('LOST server push    ', summary);
      return false;
    }
    if (state.pushLost && isResponse && loseOnce('response')) {
      log('LOST server response', summary);
      return false;
    }
    if (state.pushLost && isResponse) {
      log('     server response', summary);
    }
    return true;
  }

  function keepSent(data) {
    if (typeof data !== 'string' || !data.includes('"rpc"')) {
      return true;
    }
    const isClick = data.includes('"click"');
    const summary = `clientId=${/"clientId":(\d+)/.exec(data)?.[1]}`
      + (isClick ? ' CLICK' : '')
      + (data.includes('"resynchronize":true') ? ' RESYNC' : '');
    if (state.pushLost && isClick && loseOnce('click')) {
      log('LOST client message ', summary);
      return false;
    }
    if (state.pushLost) {
      log('     client message ', summary);
    }
    return true;
  }

  const NativeWebSocket = window.WebSocket;
  const onmessage = Object.getOwnPropertyDescriptor(NativeWebSocket.prototype, 'onmessage');
  window.WebSocket = class extends NativeWebSocket {
    #isPush;

    constructor(url, protocols) {
      super(url, protocols ?? []);
      this.#isPush = String(url).includes('VAADIN/push');
    }

    get onmessage() {
      return onmessage.get.call(this);
    }

    set onmessage(handler) {
      onmessage.set.call(this, !this.#isPush || !handler ? handler : (event) => {
        if (keepReceived(String(event.data))) {
          handler.call(this, event);
        }
      });
    }

    send(data) {
      if (!this.#isPush || keepSent(data)) {
        super.send(data);
      }
    }
  };
})();
