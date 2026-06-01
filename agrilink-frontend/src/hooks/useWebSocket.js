import { useEffect, useRef } from 'react'

/**
 * Rock-solid WebSocket hook.
 *
 * - Connects ONCE when (url + enabled) first become truthy.
 * - Never reconnects due to re-renders — all callbacks are stored in refs.
 * - Auto-reconnects after 3 s on unexpected close.
 * - Cleans up properly on unmount.
 *
 * @param {string|null}  url        ws path or full ws:// URL
 * @param {function}     onMessage  called with parsed JSON (or raw string)
 * @param {boolean}      enabled    connect only when true
 */
export function useWebSocket(url, onMessage, enabled = true) {
  // Store latest callback in a ref — never causes reconnect
  const cbRef        = useRef(onMessage)
  cbRef.current      = onMessage

  // Stable refs for connection management
  const wsRef        = useRef(null)
  const timerRef     = useRef(null)
  const deadRef      = useRef(false)   // true after unmount

  useEffect(() => {
    if (!enabled || !url) return

    deadRef.current = false

    function buildUrl(raw) {
      if (raw.startsWith('ws://') || raw.startsWith('wss://')) return raw
      const proto = window.location.protocol === 'https:' ? 'wss' : 'ws'
      return `${proto}://${window.location.host}${raw}`
    }

    function connect() {
      if (deadRef.current) return

      const ws = new WebSocket(buildUrl(url))
      wsRef.current = ws

      ws.onopen    = () => { clearTimeout(timerRef.current) }

      ws.onmessage = (evt) => {
        try       { cbRef.current(JSON.parse(evt.data)) }
        catch (_) { cbRef.current(evt.data) }
      }

      ws.onclose = (evt) => {
        if (deadRef.current) return
        // Reconnect unless it was a clean intentional close (code 1000)
        if (evt.code !== 1000) {
          timerRef.current = setTimeout(connect, 3000)
        }
      }

      ws.onerror = () => { /* onclose fires right after */ }
    }

    connect()

    return () => {
      deadRef.current = true
      clearTimeout(timerRef.current)
      if (wsRef.current) {
        wsRef.current.onclose = null   // prevent reconnect loop
        wsRef.current.close(1000, 'unmount')
        wsRef.current = null
      }
    }
  // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [url, enabled])   // only reconnect when url or enabled actually changes

  // Expose a send function so callers can push messages over the socket
  return {
    send(data) {
      const ws = wsRef.current
      if (ws && ws.readyState === WebSocket.OPEN) {
        ws.send(typeof data === 'string' ? data : JSON.stringify(data))
        return true
      }
      return false
    }
  }
}
