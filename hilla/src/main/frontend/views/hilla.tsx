import type { ViewConfig } from '@vaadin/hilla-file-router/types.js';
import { HelloService } from 'Frontend/generated/endpoints';
import { useEffect, useState } from 'react';

export const config: ViewConfig = { title: 'Hilla public', loginRequired: false };

export default function HillaView() {
  const [hello, setHello] = useState('Not called');
  const [ticks, setTicks] = useState<string[]>([]);

  useEffect(() => {
    const subscription = HelloService.ticks().onNext((tick) => setTicks((all) => [...all, tick ?? '']));
    return () => subscription.cancel();
  }, []);

  return (
    <div id="hilla-public">
      <h1>Hilla public view</h1>
      <button id="call" onClick={async () => setHello((await HelloService.sayHello('Hilla')) ?? '')}>
        Call the service
      </button>
      <p id="hello">{hello}</p>
      <p id="ticks">{ticks.join(', ')}</p>
      <a href="hilla-private">Hilla private view</a>
    </div>
  );
}
