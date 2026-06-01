import { useState, useEffect, useRef, useCallback } from 'react'
import { useSearchParams } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { getConversation, getContacts, sendMessage } from '../api/messages'
import { useWebSocket } from '../hooks/useWebSocket'
import toast from 'react-hot-toast'
import { Send, MessageSquare, Search, ArrowLeft } from 'lucide-react'

function formatTime(ts) {
  if (!ts) return ''
  const d = new Date(ts)
  return d.toDateString() === new Date().toDateString()
    ? d.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
    : d.toLocaleDateString([], { month: 'short', day: 'numeric' })
}

export default function Chat() {
  const { user } = useAuth()
  const [searchParams] = useSearchParams()

  const [contacts,        setContacts]        = useState([])
  const [contactsLoading, setContactsLoading] = useState(true)
  const [activeContact,   setActiveContact]   = useState(null)
  const [messages,        setMessages]        = useState([])
  const [msgsLoading,     setMsgsLoading]     = useState(false)
  const [text,            setText]            = useState('')
  const [sending,         setSending]         = useState(false)
  const [search,          setSearch]          = useState('')

  const bottomRef = useRef(null)
  const inputRef  = useRef(null)

  // These refs let the WS callback always read the latest values
  // without the hook needing to reconnect on every render.
  const userRef          = useRef(user)
  const activeContactRef = useRef(activeContact)
  userRef.current          = user
  activeContactRef.current = activeContact

  // ── contacts ──────────────────────────────────────────────────────────────
  const loadContacts = useCallback(() => {
    getContacts()
      .then(r => setContacts(r.data ?? []))
      .catch(() => {})
      .finally(() => setContactsLoading(false))
  }, [])

  useEffect(() => { loadContacts() }, [loadContacts])

  // ── open from URL params ───────────────────────────────────────────────────
  useEffect(() => {
    const uid  = searchParams.get('userId')
    const name = searchParams.get('userName') || uid
    // Don't open a conversation with yourself
    if (uid && uid !== user?.id) {
      setActiveContact({ userId: uid, userName: name })
    }
  }, [searchParams, user?.id])

  // ── load history ───────────────────────────────────────────────────────────
  useEffect(() => {
    if (!activeContact?.userId) return
    setMsgsLoading(true)
    setMessages([])
    getConversation(activeContact.userId)
      .then(r => setMessages(r.data ?? []))
      .catch(() => toast.error('Could not load messages'))
      .finally(() => setMsgsLoading(false))
    setTimeout(() => inputRef.current?.focus(), 80)
  }, [activeContact?.userId])

  // ── scroll to bottom ───────────────────────────────────────────────────────
  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' })
  }, [messages])

  // ── WebSocket ──────────────────────────────────────────────────────────────
  const wsUrl = user?.token ? `/ws/chat?token=${user.token}` : null

  const { send: wsSend } = useWebSocket(
    wsUrl,
    (msg) => {
      // Read current values from refs — never stale
      const me      = userRef.current
      const contact = activeContactRef.current

      if (!msg?.senderId || !msg?.receiverId) return

      // Only add to the visible conversation if it belongs here
      const inThisConversation =
        contact &&
        ((msg.senderId === me?.id      && msg.receiverId === contact.userId) ||
         (msg.senderId === contact.userId && msg.receiverId === me?.id))

      if (inThisConversation) {
        setMessages(prev =>
          prev.some(m => m.id === msg.id) ? prev : [...prev, msg]
        )
      }

      loadContacts()
    },
    !!user
  )

  // ── send ───────────────────────────────────────────────────────────────────
  const handleSend = (e) => {
    e.preventDefault()
    const trimmed = text.trim()
    if (!trimmed || !activeContact || sending) return
    if (activeContact.userId === user?.id) {
      toast.error("You can't message yourself")
      return
    }

    const payload = { receiverId: activeContact.userId, content: trimmed }

    setSending(true)
    setText('')

    // Try WebSocket first (bidirectional — server echoes back to both sides)
    const sentViaWs = wsSend(payload)

    if (sentViaWs) {
      // Message will appear when the server echoes it back via WS
      setSending(false)
      inputRef.current?.focus()
    } else {
      // WS not ready — fall back to HTTP, then add to state directly
      sendMessage(payload)
        .then(r => {
          setMessages(prev =>
            prev.some(m => m.id === r.data.id) ? prev : [...prev, r.data]
          )
          loadContacts()
        })
        .catch(err => {
          setText(trimmed)
          toast.error(err.response?.data?.error || 'Failed to send')
        })
        .finally(() => setSending(false))
    }
  }

  // ── filtered contacts ──────────────────────────────────────────────────────
  const filtered = contacts
    .filter(c => c.userId !== user?.id)
    .filter(c => c.userName?.toLowerCase().includes(search.toLowerCase()))

  // ── render ─────────────────────────────────────────────────────────────────
  return (
    <div className="max-w-6xl mx-auto px-4 sm:px-6 lg:px-8 py-6">
      <h1 className="text-2xl font-bold text-gray-900 mb-4 flex items-center gap-2">
        <MessageSquare className="w-6 h-6 text-primary-600" />
        Messages
      </h1>

      <div
        className="bg-white rounded-xl border border-gray-200 shadow-sm overflow-hidden flex"
        style={{ height: 'calc(100vh - 200px)', minHeight: 520 }}
      >
        {/* ── Sidebar ── */}
        <div className={`w-full sm:w-72 border-r border-gray-100 flex flex-col shrink-0
                         ${activeContact ? 'hidden sm:flex' : 'flex'}`}>
          <div className="p-3 border-b border-gray-100">
            <div className="relative">
              <Search className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-gray-400" />
              <input
                type="text"
                className="input-field pl-9 py-2 text-sm"
                placeholder="Search…"
                value={search}
                onChange={e => setSearch(e.target.value)}
              />
            </div>
          </div>

          <div className="flex-1 overflow-y-auto">
            {contactsLoading ? (
              <div className="p-3 space-y-2">
                {[1, 2, 3].map(i => (
                  <div key={i} className="flex gap-3 p-2 animate-pulse">
                    <div className="w-10 h-10 rounded-full bg-gray-200 shrink-0" />
                    <div className="flex-1 space-y-2 pt-1">
                      <div className="h-3 bg-gray-200 rounded w-2/3" />
                      <div className="h-2.5 bg-gray-100 rounded" />
                    </div>
                  </div>
                ))}
              </div>
            ) : filtered.length === 0 ? (
              <div className="text-center py-16 px-4 text-gray-400">
                <MessageSquare className="w-10 h-10 mx-auto mb-3 opacity-20" />
                <p className="text-sm font-medium">No conversations yet</p>
                <p className="text-xs mt-1">Start one from a product page</p>
              </div>
            ) : (
              filtered.map(c => {
                const isActive = activeContact?.userId === c.userId
                return (
                  <button
                    key={c.userId}
                    onClick={() => setActiveContact({ userId: c.userId, userName: c.userName })}
                    className={`w-full flex items-center gap-3 px-4 py-3 text-left transition-colors
                                hover:bg-gray-50
                                ${isActive ? 'bg-primary-50 border-r-2 border-primary-600' : ''}`}
                  >
                    <div className="w-10 h-10 rounded-full bg-primary-100 text-primary-700 font-semibold
                                    text-sm flex items-center justify-center shrink-0">
                      {c.userName?.charAt(0).toUpperCase()}
                    </div>
                    <div className="flex-1 min-w-0">
                      <div className="flex justify-between items-center gap-1">
                        <span className={`text-sm font-medium truncate
                                          ${isActive ? 'text-primary-700' : 'text-gray-900'}`}>
                          {c.userName}
                        </span>
                        <span className="text-xs text-gray-400 shrink-0">
                          {formatTime(c.lastMessageTime)}
                        </span>
                      </div>
                      <div className="flex justify-between items-center gap-1 mt-0.5">
                        <p className="text-xs text-gray-500 truncate">{c.lastMessage}</p>
                        {c.unreadCount > 0 && (
                          <span className="shrink-0 min-w-[20px] h-5 px-1 bg-primary-600 text-white
                                           text-xs rounded-full flex items-center justify-center">
                            {c.unreadCount > 9 ? '9+' : c.unreadCount}
                          </span>
                        )}
                      </div>
                    </div>
                  </button>
                )
              })
            )}
          </div>
        </div>

        {/* ── Conversation ── */}
        <div className={`flex-1 flex flex-col min-w-0 ${!activeContact ? 'hidden sm:flex' : 'flex'}`}>
          {!activeContact ? (
            <div className="flex-1 flex flex-col items-center justify-center text-gray-400 gap-3">
              <MessageSquare className="w-14 h-14 opacity-20" />
              <p className="font-medium">Select a conversation</p>
              <p className="text-sm">or start one from a product page</p>
            </div>
          ) : (
            <>
              {/* Header */}
              <div className="flex items-center gap-3 px-4 py-3 border-b border-gray-100 bg-white shrink-0">
                <button onClick={() => setActiveContact(null)}
                        className="sm:hidden p-1 text-gray-400 hover:text-gray-600">
                  <ArrowLeft className="w-5 h-5" />
                </button>
                <div className="w-9 h-9 rounded-full bg-primary-100 text-primary-700 font-semibold
                                text-sm flex items-center justify-center shrink-0">
                  {activeContact.userName?.charAt(0).toUpperCase()}
                </div>
                <div className="flex-1 min-w-0">
                  <p className="font-semibold text-gray-900 text-sm truncate">
                    {activeContact.userName}
                  </p>
                  <p className="text-xs text-green-500 font-medium">● Live</p>
                </div>
              </div>

              {/* Messages */}
              <div className="flex-1 overflow-y-auto px-4 py-4 space-y-2 bg-gray-50">
                {msgsLoading ? (
                  <div className="flex justify-center py-10">
                    <div className="w-6 h-6 border-2 border-primary-500 border-t-transparent rounded-full animate-spin" />
                  </div>
                ) : messages.length === 0 ? (
                  <div className="text-center text-gray-400 py-12">
                    <MessageSquare className="w-10 h-10 mx-auto mb-2 opacity-20" />
                    <p className="text-sm">No messages yet — say hello!</p>
                  </div>
                ) : (
                  messages.map((msg, i) => {
                    // user.id is the logged-in user's MongoDB _id
                    // msg.senderId is whoever sent this message
                    // Match → right side (green), no match → left side (white)
                    const isMe = msg.senderId === user?.id

                    return (
                      <div key={msg.id ?? i}
                           className={`flex items-end gap-2 ${isMe ? 'justify-end' : 'justify-start'}`}>

                        {!isMe && (
                          <div className="w-7 h-7 rounded-full bg-primary-100 text-primary-700
                                          font-semibold text-xs flex items-center justify-center
                                          shrink-0 mb-1">
                            {msg.senderName?.charAt(0).toUpperCase() ?? '?'}
                          </div>
                        )}

                        <div className={`flex flex-col gap-0.5 max-w-[70%]
                                         ${isMe ? 'items-end' : 'items-start'}`}>
                          <div className={`px-4 py-2.5 rounded-2xl text-sm leading-relaxed
                                           ${isMe
                                             ? 'bg-primary-600 text-white rounded-br-none'
                                             : 'bg-white text-gray-900 rounded-bl-none shadow-sm border border-gray-100'
                                           }`}>
                            {msg.content}
                          </div>
                          <span className="text-xs text-gray-400 px-1">
                            {formatTime(msg.timestamp)}
                          </span>
                        </div>
                      </div>
                    )
                  })
                )}
                <div ref={bottomRef} />
              </div>

              {/* Input */}
              <form onSubmit={handleSend}
                    className="flex items-center gap-2 px-4 py-3 border-t border-gray-100 bg-white shrink-0">
                <input
                  ref={inputRef}
                  type="text"
                  className="input-field flex-1 py-2.5"
                  placeholder={`Message ${activeContact.userName}…`}
                  value={text}
                  onChange={e => setText(e.target.value)}
                  onKeyDown={e => {
                    if (e.key === 'Enter' && !e.shiftKey) {
                      e.preventDefault()
                      handleSend(e)
                    }
                  }}
                  autoComplete="off"
                />
                <button
                  type="submit"
                  disabled={sending || !text.trim()}
                  className="btn-primary p-2.5 rounded-xl disabled:opacity-40 shrink-0"
                >
                  {sending
                    ? <div className="w-4 h-4 border-2 border-white border-t-transparent rounded-full animate-spin" />
                    : <Send className="w-4 h-4" />
                  }
                </button>
              </form>
            </>
          )}
        </div>
      </div>
    </div>
  )
}
