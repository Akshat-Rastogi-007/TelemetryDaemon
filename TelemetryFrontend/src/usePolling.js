import { useCallback, useEffect, useRef, useState } from 'react'

/**
 * Polls an async loader on an interval, exposing data/error/loading and a
 * manual refresh. Pauses while the tab is hidden so we do not burn requests in
 * the background.
 */
export default function usePolling(loader, intervalMs, deps = []) {
  const [data, setData] = useState(null)
  const [error, setError] = useState(null)
  const [loading, setLoading] = useState(true)
  const [refreshing, setRefreshing] = useState(false)
  const aliveRef = useRef(true)
  const loaderRef = useRef(loader)
  loaderRef.current = loader

  const run = useCallback(async (isRefresh = false) => {
    if (isRefresh) setRefreshing(true)
    try {
      const result = await loaderRef.current()
      if (!aliveRef.current) return
      setData(result)
      setError(null)
    } catch (err) {
      if (!aliveRef.current) return
      setError(err)
    } finally {
      if (aliveRef.current) {
        setLoading(false)
        setRefreshing(false)
      }
    }
  }, [])

  useEffect(() => {
    aliveRef.current = true
    setLoading(true)
    run()

    if (!intervalMs) {
      return () => { aliveRef.current = false }
    }

    const tick = () => {
      if (document.visibilityState === 'visible') run()
    }

    const timer = setInterval(tick, intervalMs)
    const onVisible = () => { if (document.visibilityState === 'visible') run() }
    document.addEventListener('visibilitychange', onVisible)

    return () => {
      aliveRef.current = false
      clearInterval(timer)
      document.removeEventListener('visibilitychange', onVisible)
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, deps)

  return { data, error, loading, refreshing, refresh: () => run(true), setData }
}
