import { useCallback, useEffect, useMemo, useState, type FormEvent } from 'react'
import {
  Activity, ArrowDownRight, ArrowUpRight, BarChart3, Bot, Check,
  ChevronRight, Clock3, Database, History, LayoutDashboard,
  LoaderCircle, LogOut, MessageSquare, Plus, RefreshCw, Send, Server, Sparkles,
  Zap,
} from 'lucide-react'
import './App.css'

type Page = 'overview' | 'playground' | 'history'

type Analytics = {
  namespace: string
  totalQueries: number
  cacheHits: number
  cacheMisses: number
  modelCalls: number
  hitRatePercentage: number
  averageHitLatencyMs: number
  averageMissLatencyMs: number
  overallAverageLatencyMs: number
}

type QueryResult = {
  status: 'HIT' | 'MISS' | 'ERROR'
  namespace?: string
  answer?: string
  similarity?: number
  cacheId?: string
  provider?: string
  message?: string
}

type HistoryItem = {
  id: number
  namespace: string
  prompt: string
  answer: string
  cacheStatus: string
  similarityScore: number | null
  latencyMs: number | null
  modelCalled: boolean
  provider: string | null
  inputTokens: number | null
  outputTokens: number | null
  totalTokens: number | null
  createdAt: string
}

const DEFAULT_NAMESPACE = 'project-alpha'
const TOKEN_KEY = 'cachewise_access_token'

function getStoredToken() {
  return sessionStorage.getItem(TOKEN_KEY)
}

function formatNumber(value: number | null | undefined) {
  return new Intl.NumberFormat('en-US').format(value ?? 0)
}

function formatLatency(value: number | null | undefined) {
  if (value == null) return '—'
  return value >= 1000 ? `${(value / 1000).toFixed(2)} s` : `${value} ms`
}

function formatDate(value: string) {
  if (!value) return '—'
  return new Date(value).toLocaleString()
}

function App() {
  const [token, setToken] = useState<string | null>(() => getStoredToken())
  const [page, setPage] = useState<Page>('overview')
  const [namespace, setNamespace] = useState(DEFAULT_NAMESPACE)
  const [analytics, setAnalytics] = useState<Analytics | null>(null)
  const [history, setHistory] = useState<HistoryItem[]>([])
  const [loadingDashboard, setLoadingDashboard] = useState(false)
  const [apiError, setApiError] = useState('')
  const [prompt, setPrompt] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const [result, setResult] = useState<QueryResult | null>(null)
  const [lastDuration, setLastDuration] = useState<number | null>(null)

  const apiFetch = useCallback(async (input: RequestInfo | URL, init: RequestInit = {}) => {
    const headers = new Headers(init.headers)
    if (token) headers.set('Authorization', `Bearer ${token}`)
    const response = await fetch(input, { ...init, headers })
    if (response.status === 401) {
      sessionStorage.removeItem(TOKEN_KEY)
      setToken(null)
      throw new Error('Your session has expired. Please sign in again.')
    }
    return response
  }, [token])

  const handleLogin = async (username: string, password: string) => {
    const response = await fetch('/api/v1/auth/login', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ username, password }),
    })
    const data = await response.json() as { token?: string; message?: string; detail?: string; fieldErrors?: Record<string, string> }
    if (!response.ok || !data.token) throw new Error(data.detail || data.message || Object.values(data.fieldErrors || {})[0] || 'Sign-in failed. Check your credentials.')
    sessionStorage.setItem(TOKEN_KEY, data.token)
    setToken(data.token)
    setApiError('')
  }

  const handleRegister = async (fullName: string, username: string, email: string, password: string, confirmPassword: string) => {
    const response = await fetch('/api/v1/auth/register', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ fullName, username, email, password, confirmPassword }),
    })
    const data = await response.json() as { token?: string; detail?: string; message?: string; fieldErrors?: Record<string, string> }
    if (!response.ok || !data.token) throw new Error(data.detail || data.message || Object.values(data.fieldErrors || {})[0] || 'Account creation failed.')
    sessionStorage.setItem(TOKEN_KEY, data.token)
    setToken(data.token)
    setApiError('')
  }

  const handleLogout = () => {
    sessionStorage.removeItem(TOKEN_KEY)
    setToken(null)
    setAnalytics(null)
    setHistory([])
    setResult(null)
    setPage('overview')
  }

  const loadDashboard = useCallback(async () => {
    setLoadingDashboard(true)
    setApiError('')
    try {
      const [analyticsResponse, historyResponse] = await Promise.all([
        apiFetch(`/api/v1/analytics?namespace=${encodeURIComponent(namespace)}`),
        apiFetch(`/api/v1/history?namespace=${encodeURIComponent(namespace)}`),
      ])
      if (!analyticsResponse.ok) throw new Error(`Analytics API returned ${analyticsResponse.status}`)
      if (!historyResponse.ok) throw new Error(`History API returned ${historyResponse.status}`)
      const analyticsData = await analyticsResponse.json() as Analytics
      const historyData = await historyResponse.json() as HistoryItem[]
      setAnalytics(analyticsData)
      setHistory(historyData)
    } catch (error) {
      setApiError(error instanceof Error ? error.message : 'Could not connect to CacheWise API')
    } finally {
      setLoadingDashboard(false)
    }
  }, [apiFetch, namespace])

  useEffect(() => {
    if (token) void loadDashboard()
  }, [loadDashboard, token])

  const submitQuery = async () => {
    if (!prompt.trim() || submitting) return
    setSubmitting(true)
    setResult(null)
    setApiError('')
    const started = performance.now()
    try {
      const response = await apiFetch('/api/v1/query', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ query: prompt.trim(), namespace }),
      })
      const data = await response.json() as QueryResult
      if (!response.ok) throw new Error(data.message || `Query API returned ${response.status}`)
      setResult(data)
      setLastDuration(performance.now() - started)
      setPrompt('')
      await loadDashboard()
    } catch (error) {
      setResult({
        status: 'ERROR',
        message: error instanceof Error ? error.message : 'Request failed',
      })
    } finally {
      setSubmitting(false)
    }
  }

  const pageTitle = useMemo(() => ({
    overview: 'Overview',
    playground: 'AI Playground',
    history: 'Query History',
  })[page], [page])

  if (!token) return <LoginScreen onLogin={handleLogin} onRegister={handleRegister} />

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand">
          <div className="brand-mark"><Zap size={21} fill="currentColor" /></div>
          <div><strong>CacheWise</strong><span>SEMANTIC CACHE PLATFORM</span></div>
        </div>

        <div className="nav-label">WORKSPACE</div>
        <nav className="nav-list" aria-label="Main navigation">
          <button className={page === 'overview' ? 'nav-item active' : 'nav-item'} onClick={() => setPage('overview')}>
            <LayoutDashboard size={18} /> Overview
          </button>
          <button className={page === 'playground' ? 'nav-item active' : 'nav-item'} onClick={() => setPage('playground')}>
            <MessageSquare size={18} /> AI Playground
          </button>
          <button className={page === 'history' ? 'nav-item active' : 'nav-item'} onClick={() => setPage('history')}>
            <History size={18} /> Query History
          </button>
        </nav>

        <div className="sidebar-bottom">
          <div className="engine-card">
            <div className="engine-heading"><span className="status-dot" /> ENGINE STATUS</div>
            <strong>Cache engine</strong>
            <span>Connected through API</span>
          </div>
          <div className="sidebar-foot"><span className="mini-mark">C</span> CacheWise Capstone <span className="version">v1.0</span></div>
        </div>
      </aside>

      <main className="main-area">
        <header className="topbar">
          <div className="breadcrumb"><span>CacheWise</span><ChevronRight size={14} /><strong>{pageTitle}</strong></div>
          <div className="topbar-actions">
            <label className="namespace-control">
              <span>PROJECT NAMESPACE</span>
              <input value={namespace} onChange={(event) => setNamespace(event.target.value)} maxLength={128} aria-label="Project namespace" />
            </label>
            <button className="icon-button" onClick={() => void loadDashboard()} title="Refresh data" disabled={loadingDashboard}>
              {loadingDashboard ? <LoaderCircle className="spin" size={18} /> : <RefreshCw size={18} />}
            </button>
            <button className="logout-button" onClick={handleLogout} title="Sign out"><LogOut size={15} /> Sign out</button>
            <div className="avatar">CW</div>
          </div>
        </header>

        <div className="content">
          <div className="page-heading">
            <div>
              <div className="eyebrow">AI INFRASTRUCTURE / CAPSTONE</div>
              <h1>{pageTitle}</h1>
              <p>{page === 'overview' ? 'Monitor semantic cache performance and AI usage.' : page === 'playground' ? 'Test prompts and observe semantic cache behaviour.' : 'Inspect recent requests processed by CacheWise.'}</p>
            </div>
            {page !== 'playground' && <button className="primary-button" onClick={() => setPage('playground')}><Plus size={17} /> New query</button>}
          </div>

          {apiError && <div className="alert error"><Server size={17} /><div><strong>Backend connection issue</strong><span>{apiError}. Make sure the Spring Boot backend is running on port 8080.</span></div></div>}

          {page === 'overview' && (
            <Overview analytics={analytics} history={history} onOpenHistory={() => setPage('history')} />
          )}
          {page === 'playground' && (
            <Playground
              prompt={prompt}
              setPrompt={setPrompt}
              submitting={submitting}
              result={result}
              lastDuration={lastDuration}
              onSubmit={() => void submitQuery()}
              namespace={namespace}
            />
          )}
          {page === 'history' && <HistoryPage history={history} />}
          <footer className="footer"><span>CacheWise · AI-powered semantic caching</span><span>Capstone Edition</span></footer>
        </div>
      </main>
    </div>
  )
}

function LoginScreen({ onLogin, onRegister }: {
  onLogin: (username: string, password: string) => Promise<void>
  onRegister: (fullName: string, username: string, email: string, password: string, confirmPassword: string) => Promise<void>
}) {
  const [mode, setMode] = useState<'login' | 'register'>('login')
  const [fullName, setFullName] = useState('')
  const [username, setUsername] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (submitting) return
    setSubmitting(true)
    setError('')
    try {
      if (mode === 'register') {
        if (password !== confirmPassword) throw new Error('Passwords do not match.')
        await onRegister(fullName.trim(), username.trim(), email.trim(), password, confirmPassword)
      } else {
        await onLogin(username.trim(), password)
      }
    } catch (authError) {
      setError(authError instanceof Error ? authError.message : 'Unable to continue')
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <main className="login-screen">
      <form className="login-card" onSubmit={(event) => void submit(event)}>
        <div className="login-brand-mark"><Zap size={23} fill="currentColor" /></div>
        <div className="login-eyebrow">CACHEWISE CAPSTONE</div>
        <h1>{mode === 'login' ? 'Welcome back' : 'Create your account'}</h1>
        <p>{mode === 'login' ? 'Sign in to access your semantic cache workspace.' : 'Create a private workspace for your semantic cache queries.'}</p>
        {error && <div className="login-error" role="alert">{error}</div>}
        {mode === 'register' && <>
          <label htmlFor="register-fullname">FULL NAME</label>
          <input id="register-fullname" autoComplete="name" value={fullName} onChange={(event) => setFullName(event.target.value)} required minLength={2} maxLength={100} />
        </>}
        <label htmlFor="login-username">{mode === 'login' ? 'USERNAME OR EMAIL' : 'USERNAME'}</label>
        <input id="login-username" autoComplete="username" value={username} onChange={(event) => setUsername(event.target.value)} required minLength={mode === 'register' ? 3 : undefined} maxLength={mode === 'register' ? 50 : 150} />
        {mode === 'register' && <>
          <label htmlFor="register-email">EMAIL ADDRESS</label>
          <input id="register-email" type="email" autoComplete="email" value={email} onChange={(event) => setEmail(event.target.value)} required maxLength={150} />
        </>}
        <label htmlFor="login-password">PASSWORD</label>
        <input id="login-password" type="password" autoComplete={mode === 'login' ? 'current-password' : 'new-password'} value={password} onChange={(event) => setPassword(event.target.value)} required minLength={mode === 'register' ? 8 : undefined} maxLength={72} />
        {mode === 'register' && <>
          <label htmlFor="register-confirm-password">CONFIRM PASSWORD</label>
          <input id="register-confirm-password" type="password" autoComplete="new-password" value={confirmPassword} onChange={(event) => setConfirmPassword(event.target.value)} required maxLength={72} />
          <span className="login-footnote">Use at least 8 characters with uppercase, lowercase, a number and a special character.</span>
        </>}
        <button className="login-submit" type="submit" disabled={submitting}>{submitting ? 'Please wait…' : mode === 'login' ? 'Sign in' : 'Create account'}</button>
        <button className="auth-mode-toggle" type="button" onClick={() => { setMode(mode === 'login' ? 'register' : 'login'); setError('') }}>
          {mode === 'login' ? "Don't have an account? Create one" : 'Already have an account? Sign in'}
        </button>
        {mode === 'login' && <span className="login-footnote">Your session is protected with a signed access token.</span>}
      </form>
    </main>
  )
}

function Overview({ analytics, history, onOpenHistory }: {
  analytics: Analytics | null
  history: HistoryItem[]
  onOpenHistory: () => void
}) {
  const metrics = [
    { label: 'TOTAL QUERIES', value: formatNumber(analytics?.totalQueries), icon: Activity, note: 'Requests processed' },
    { label: 'CACHE HIT RATE', value: `${(analytics?.hitRatePercentage ?? 0).toFixed(1)}%`, icon: Zap, note: `${formatNumber(analytics?.cacheHits)} cache hits`, accent: true },
    { label: 'CACHE MISSES', value: formatNumber(analytics?.cacheMisses), icon: ArrowDownRight, note: 'AI generation required' },
    { label: 'AI MODEL CALLS', value: formatNumber(analytics?.modelCalls), icon: Bot, note: 'Provider requests' },
  ]

  return (
    <>
      <section className="metric-grid">
        {metrics.map((metric) => {
          const Icon = metric.icon
          return <article className="metric-card" key={metric.label}>
            <div className="metric-top"><span>{metric.label}</span><div className={metric.accent ? 'metric-icon green' : 'metric-icon'}><Icon size={18} /></div></div>
            <strong className="metric-value">{metric.value}</strong>
            <span className="metric-note">{metric.note}</span>
          </article>
        })}
      </section>

      <section className="overview-grid">
        <article className="panel performance-panel">
          <div className="panel-heading"><div><h2>Cache performance</h2><p>Live metrics from your selected namespace</p></div><span className="live-pill"><span className="status-dot" /> API DATA</span></div>
          <div className="performance-stats">
            <div><span>Average HIT latency</span><strong>{formatLatency(analytics?.averageHitLatencyMs)}</strong><small><ArrowDownRight size={13} /> Cached response</small></div>
            <div><span>Average MISS latency</span><strong>{formatLatency(analytics?.averageMissLatencyMs)}</strong><small><ArrowUpRight size={13} /> AI generation path</small></div>
            <div><span>Overall average</span><strong>{formatLatency(analytics?.overallAverageLatencyMs)}</strong><small><Clock3 size={13} /> All requests</small></div>
          </div>
          <div className="cache-bar-label"><span>HIT / MISS distribution</span><strong>{analytics?.totalQueries ? `${analytics.cacheHits} / ${analytics.cacheMisses}` : 'No data yet'}</strong></div>
          <div className="stacked-bar">
            <div className="hit-segment" style={{ width: `${analytics?.totalQueries ? (analytics.cacheHits / analytics.totalQueries) * 100 : 0}%` }} />
            <div className="miss-segment" style={{ width: `${analytics?.totalQueries ? (analytics.cacheMisses / analytics.totalQueries) * 100 : 0}%` }} />
          </div>
          <div className="legend"><span><i className="legend-hit" /> Cache hits</span><span><i className="legend-miss" /> Cache misses</span></div>
        </article>

        <article className="panel quick-panel">
          <div className="panel-heading"><div><h2>System components</h2><p>Technology powering CacheWise</p></div></div>
          <div className="component-row"><div className="component-icon purple"><Database size={17} /></div><div><strong>Redis Vector Search</strong><span>Semantic similarity lookup</span></div><span className="component-state">CORE</span></div>
          <div className="component-row"><div className="component-icon blue"><Server size={17} /></div><div><strong>Spring Boot API</strong><span>Java 21 backend</span></div><span className="component-state">API</span></div>
          <div className="component-row"><div className="component-icon orange"><BarChart3 size={17} /></div><div><strong>MySQL Database</strong><span>Query history and metrics</span></div><span className="component-state">DB</span></div>
          <div className="component-row"><div className="component-icon green-bg"><Bot size={17} /></div><div><strong>AI Providers</strong><span>Gemini and Groq fallback</span></div><span className="component-state">AI</span></div>
        </article>
      </section>

      <section className="panel recent-panel">
        <div className="panel-heading"><div><h2>Recent queries</h2><p>Latest requests recorded by the backend</p></div><button className="text-button" onClick={onOpenHistory}>View all <ChevronRight size={15} /></button></div>
        <HistoryTable items={history.slice(0, 5)} />
      </section>
    </>
  )
}

function Playground({ prompt, setPrompt, submitting, result, lastDuration, onSubmit, namespace }: {
  prompt: string
  setPrompt: (value: string) => void
  submitting: boolean
  result: QueryResult | null
  lastDuration: number | null
  onSubmit: () => void
  namespace: string
}) {
  return (
    <div className="playground-layout">
      <section className="panel playground-panel">
        <div className="panel-heading"><div><h2>Ask CacheWise</h2><p>Submit a question to the semantic cache engine.</p></div><span className="live-pill"><Sparkles size={13} /> AI POWERED</span></div>
        <label className="field-label" htmlFor="query-input">YOUR PROMPT</label>
        <textarea id="query-input" value={prompt} onChange={(event) => setPrompt(event.target.value)} onKeyDown={(event) => {
          if (event.key === 'Enter' && (event.ctrlKey || event.metaKey)) onSubmit()
        }} placeholder="e.g. What is Java programming language?" maxLength={2000} rows={5} />
        <div className="prompt-footer"><span>{prompt.length}/2000 characters · Ctrl + Enter to submit</span><button className="primary-button" onClick={onSubmit} disabled={!prompt.trim() || submitting}>{submitting ? <LoaderCircle className="spin" size={16} /> : <Send size={16} />}{submitting ? 'Processing...' : 'Run query'}</button></div>
        <div className="namespace-note"><Database size={15} /> Query will be processed in namespace <strong>{namespace || '—'}</strong></div>
        <div className="suggestion-row"><span>Try an example:</span><button onClick={() => setPrompt('What is Java programming language?')}>What is Java?</button><button onClick={() => setPrompt('Explain object-oriented programming.')}>Explain OOP</button></div>
      </section>

      <section className="panel response-panel">
        <div className="panel-heading"><div><h2>Response</h2><p>Cache result and generated answer</p></div>{result?.status === 'HIT' && <span className="status-badge hit"><Check size={13} /> CACHE HIT</span>}{result?.status === 'MISS' && <span className="status-badge miss"><ArrowDownRight size={13} /> CACHE MISS</span>}</div>
        {!result && <div className="empty-response"><div className="empty-icon"><MessageSquare size={24} /></div><strong>Your response will appear here</strong><span>Submit a prompt to see whether CacheWise finds a semantic match or calls an AI provider.</span></div>}
        {result?.status === 'ERROR' && <div className="alert error"><Server size={17} /><span>{result.message}</span></div>}
        {(result?.status === 'HIT' || result?.status === 'MISS') && <>
          <div className="response-meta">
            <div><span>RESULT</span><strong className={result.status === 'HIT' ? 'green-text' : 'orange-text'}>{result.status}</strong></div>
            <div><span>PROVIDER</span><strong>{result.provider || (result.status === 'HIT' ? 'Not called' : '—')}</strong></div>
            <div><span>ROUND TRIP</span><strong>{lastDuration == null ? '—' : formatLatency(lastDuration)}</strong></div>
          </div>
          <div className="answer-content"><div className="answer-label"><Sparkles size={15} /> ANSWER</div>{result.answer}</div>
          {result.similarity != null && result.status === 'HIT' && <div className="similarity-note">Semantic similarity: <strong>{(result.similarity * 100).toFixed(1)}%</strong></div>}
        </>}
      </section>
    </div>
  )
}

function HistoryPage({ history }: { history: HistoryItem[] }) {
  return <section className="panel history-panel">
    <div className="panel-heading"><div><h2>Request log</h2><p>{history.length} most recent records from MySQL</p></div><span className="live-pill"><Database size={13} /> PERSISTED DATA</span></div>
    <HistoryTable items={history} expanded />
  </section>
}

function HistoryTable({ items, expanded = false }: { items: HistoryItem[]; expanded?: boolean }) {
  if (items.length === 0) return <div className="empty-table">No query records yet. Open the AI Playground and submit your first question.</div>
  return <div className="table-wrap"><table>
    <thead><tr><th>QUERY</th><th>STATUS</th><th>PROVIDER</th>{expanded && <th>TOKENS</th>}<th>LATENCY</th><th>TIME</th></tr></thead>
    <tbody>{items.map((item) => <tr key={item.id}>
      <td className="query-cell"><span>{item.prompt}</span><small>#{item.id} · {item.namespace}</small></td>
      <td><span className={item.cacheStatus === 'HIT' ? 'status-badge hit' : 'status-badge miss'}>{item.cacheStatus}</span></td>
      <td>{item.provider || (item.modelCalled ? 'AI provider' : 'Cache')}</td>
      {expanded && <td className="token-cell">{formatNumber(item.totalTokens)}</td>}
      <td>{formatLatency(item.latencyMs)}</td>
      <td className="date-cell">{formatDate(item.createdAt)}</td>
    </tr>)}</tbody>
  </table></div>
}

export default App
