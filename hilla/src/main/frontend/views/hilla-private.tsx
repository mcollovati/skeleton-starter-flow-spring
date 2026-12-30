import type { ViewConfig } from '@vaadin/hilla-file-router/types.js';
import { HelloService } from 'Frontend/generated/endpoints';
import { useEffect, useState } from 'react';

export const config: ViewConfig = { title: 'Hilla private', loginRequired: true };

export default function HillaPrivateView() {
  const [user, setUser] = useState('');

  useEffect(() => {
    HelloService.userName().then((name) => setUser(name ?? ''));
  }, []);

  return (
    <div id="hilla-private">
      <h1>Hilla private view</h1>
      <p id="user">{user}</p>
    </div>
  );
}
