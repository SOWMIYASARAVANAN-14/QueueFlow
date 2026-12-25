import { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react';
import { Client } from '@stomp/stompjs';
import { resolveWsUrl } from '../api/client';

const WebSocketContext = createContext({ connected: false, subscribe: () => () => {} });

export function WebSocketProvider({ children }) {
  const [connected, setConnected] = useState(false);
  const clientRef = useRef(null);
  const pendingRef = useRef([]);

  useEffect(() => {
    const client = new Client({
      brokerURL: resolveWsUrl(),
      reconnectDelay: 5000,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      debug: () => {},
      onConnect: () => {
        setConnected(true);
        const pending = pendingRef.current;
        pendingRef.current = [];
        pending.forEach((item) => {
          if (!item.cancelled) {
            item.sub = client.subscribe(item.destination, (msg) => {
              try {
                item.handler(JSON.parse(msg.body));
              } catch {
                item.handler(msg.body);
              }
            });
          }
        });
      },
      onDisconnect: () => setConnected(false),
      onWebSocketClose: () => setConnected(false),
      onStompError: () => setConnected(false),
    });

    clientRef.current = client;
    try {
      client.activate();
    } catch {
      setConnected(false);
    }

    return () => {
      try {
        client.deactivate();
      } catch {
        // ignore cleanup error
      }
    };
  }, []);

  const subscribe = useCallback((destination, handler) => {
    const client = clientRef.current;
    const handle = { destination, handler, cancelled: false, sub: null };

    if (client?.connected) {
      handle.sub = client.subscribe(destination, (msg) => {
        try {
          handler(JSON.parse(msg.body));
        } catch {
          handler(msg.body);
        }
      });
    } else {
      pendingRef.current.push(handle);
    }

    return () => {
      handle.cancelled = true;
      try {
        handle.sub?.unsubscribe();
      } catch {
        // ignore
      }
      pendingRef.current = pendingRef.current.filter((p) => p !== handle);
    };
  }, []);

  return (
    <WebSocketContext.Provider value={{ connected, subscribe }}>
      {children}
    </WebSocketContext.Provider>
  );
}

export function useWebSocket() {
  return useContext(WebSocketContext);
}
