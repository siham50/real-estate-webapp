import DetailIcon from '../property/DetailIcon';
import React, { useState, useEffect, useLayoutEffect, useRef } from 'react';
import { Link } from 'react-router-dom';
import UserAvatarContent from '../UserAvatarContent';
import { getConversationMessages, markConversationRead, sendMessage, updateConversationPresence } from '../../services/api';

function createPresenceTabId() {
  if (globalThis.crypto.randomUUID) return globalThis.crypto.randomUUID();
  const bytes = globalThis.crypto.getRandomValues(new Uint8Array(16));
  bytes[6] = (bytes[6] & 15) | 64;
  bytes[8] = (bytes[8] & 63) | 128;
  const hex = Array.from(bytes, byte => byte.toString(16).padStart(2, '0')).join('');
  return `${hex.slice(0, 8)}-${hex.slice(8, 12)}-${hex.slice(12, 16)}-${hex.slice(16, 20)}-${hex.slice(20)}`;
}

const ChatWindow = ({ conversationId, currentUser, conversation }) => {
  const [messages, setMessages] = useState([]);
  const [newMessage, setNewMessage] = useState('');
  const [loading, setLoading] = useState(true);
  const [sending, setSending] = useState(false);
  const [error, setError] = useState(null);
  const [sendError, setSendError] = useState('');

  const messagesContainerRef = useRef(null);
  const shouldScrollToLatest = useRef(true);
  const presenceTabId = useRef(null);
  if (!presenceTabId.current) presenceTabId.current = createPresenceTabId();
  const lastReadId = useRef(0);
  const [focusVersion, setFocusVersion] = useState(0);

  // Détermination de l'interlocuteur pour l'en-tête de discussion
  const interlocutor = React.useMemo(() => {
    if (!conversation || !currentUser) return null;
    const isUser1 = Number(conversation.user1?.id) === Number(currentUser.id);
    return isUser1 ? conversation.user2 : conversation.user1;
  }, [conversation, currentUser]);

  const interlocutorName = React.useMemo(() => {
    if (!interlocutor) return 'Discussion';
    const fullName = `${interlocutor.firstName || ''} ${interlocutor.lastName || ''}`.trim();
    return fullName || interlocutor.email || 'Utilisateur';
  }, [interlocutor]);

  // Chargement des messages et polling toutes les 3 secondes
  useEffect(() => {
    if (!conversationId) return;

    let isMounted = true;

    const fetchMessages = async (showSpinner = false) => {
      if (showSpinner) setLoading(true);
      try {
        const data = await getConversationMessages(conversationId);
        if (isMounted) {
          setMessages(Array.isArray(data) ? data : []);
          setError(null);
        }
      } catch (err) {
        if (isMounted && showSpinner) {
          setError(err.message || "Impossible de charger les messages.");
        }
      } finally {
        if (isMounted && showSpinner) setLoading(false);
      }
    };

    // Chargement initial
    fetchMessages(true);

    // Polling toutes les 3 secondes pour simuler le temps réel
    const intervalId = setInterval(() => {
      fetchMessages(false);
    }, 3000);

    return () => {
      isMounted = false;
      clearInterval(intervalId);
    };
  }, [conversationId, currentUser?.id]);

  useEffect(() => {
    if (!conversationId || loading || error) return;
    const tabId = presenceTabId.current;
    let present = false;
    let requests = Promise.resolve();
    const sendPresence = (active) => {
      requests = requests.catch(() => {}).then(() => updateConversationPresence(conversationId, tabId, active));
    };
    const refreshPresence = () => {
      const active = !document.hidden && document.hasFocus();
      if (active) { present = true; sendPresence(true); }
      else if (present) { present = false; sendPresence(false); }
      setFocusVersion(version => version + 1);
    };
    refreshPresence();
    const interval = setInterval(() => { if (!document.hidden && document.hasFocus()) sendPresence(true); }, 4000);
    window.addEventListener('focus', refreshPresence);
    window.addEventListener('blur', refreshPresence);
    document.addEventListener('visibilitychange', refreshPresence);
    return () => {
      clearInterval(interval);
      window.removeEventListener('focus', refreshPresence);
      window.removeEventListener('blur', refreshPresence);
      document.removeEventListener('visibilitychange', refreshPresence);
      if (present) sendPresence(false);
    };
  }, [conversationId, loading, error]);

  useEffect(() => {
    const container = messagesContainerRef.current;
    if (loading || error || !container || document.hidden || !document.hasFocus()) return;
    const observer = new IntersectionObserver((entries) => {
      if (document.hidden || !document.hasFocus()) return;
      const visibleIds = entries.filter(entry => entry.isIntersecting)
        .map(entry => Number(entry.target.dataset.unreadId)).filter(Number.isFinite);
      const throughId = Math.max(0, ...visibleIds);
      if (throughId > lastReadId.current) {
        markConversationRead(conversationId, throughId)
          .then(() => { lastReadId.current = Math.max(lastReadId.current, throughId); })
          .catch(() => {});
      }
    }, { root: container, threshold: 0 });
    container.querySelectorAll('[data-unread-id]').forEach(element => observer.observe(element));
    return () => observer.disconnect();
  }, [messages, loading, error, conversationId, focusVersion]);

  // Défilement automatique vers le dernier message
  useLayoutEffect(() => {
    if (!loading && shouldScrollToLatest.current && messagesContainerRef.current) {
      const container = messagesContainerRef.current;
      container.scrollTop = container.scrollHeight;
    }
  }, [messages, loading]);

  // Envoi d'un message
  const handleSend = async (e) => {
    e.preventDefault();
    const trimmed = newMessage.trim();
    if (!trimmed || sending || !conversationId || !currentUser?.id) return;

    setSending(true);
    setSendError('');
    setNewMessage('');

    // Ajout optimiste immédiat dans le state local
    const tempId = `temp-${Date.now()}`;
    const optimisticMessage = {
      id: tempId,
      conversationId: Number(conversationId),
      senderId: currentUser.id,
      sender: {
        id: currentUser.id,
        firstName: currentUser.firstName,
        lastName: currentUser.lastName,
      },
      content: trimmed,
      timestamp: new Date().toISOString(),
      isRead: false,
    };

    shouldScrollToLatest.current = true;
    setMessages((prev) => [...prev, optimisticMessage]);

    try {
      const savedMessage = await sendMessage(conversationId, currentUser.id, trimmed);
      // Remplacement du message optimiste par la réponse du backend
      setMessages((prev) =>
        prev.map((msg) => (msg.id === tempId ? savedMessage : msg))
      );
    } catch (err) {
      setMessages(prev => prev.filter(msg => msg.id !== tempId));
      setNewMessage(previous => previous || trimmed);
      setSendError(err.message || "Impossible d'envoyer le message.");
    } finally {
      setSending(false);
    }
  };

  const formatMessageTime = (isoString) => {
    if (!isoString) return '';
    try {
      const d = new Date(isoString);
      return d.toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' });
    } catch {
      return '';
    }
  };

  return (
    <div className="chat-window">
      {/* En-tête de la fenêtre de discussion */}
      <div className="chat-window-header">
        <div className="chat-header-user">
          {interlocutor?.id ? <Link className="chat-avatar-circle profile-avatar-link" to={`/vendeurs/${interlocutor.id}`} aria-label={`Voir le profil de ${interlocutorName}`} title="Voir le profil"><UserAvatarContent user={interlocutor} name={interlocutorName} /></Link> : <div className="chat-avatar-circle"><UserAvatarContent user={interlocutor} name={interlocutorName} /></div>}
          <div className="chat-header-info">
            <h3 className="chat-header-name">{interlocutorName}</h3>
            {conversation?.property && (
              <span className="chat-header-property-tag">
                <DetailIcon name="home" size={18} /> {conversation.property.title || 'Bien immobilier'}
              </span>
            )}
          </div>
        </div>

        {conversation?.property?.price && (
          <div className="chat-header-price">
            {Number(conversation.property.price).toLocaleString('fr-FR')} MAD
          </div>
        )}
      </div>

      {/* Zone d'affichage des messages */}
      <div className="chat-messages" ref={messagesContainerRef} onScroll={(event) => {
        const container = event.currentTarget;
        shouldScrollToLatest.current = container.scrollHeight - container.scrollTop - container.clientHeight < 50;
      }}>
        {loading ? (
          <div className="chat-loading-state">
            <div className="urbanet-spinner-sm" />
            <span>Chargement de la conversation...</span>
          </div>
        ) : error ? (
          <div className="chat-error-state">
            <p><DetailIcon name="alert" size={18} /> {error}</p>
          </div>
        ) : messages.length === 0 ? (
          <div className="chat-empty-state">
            <div className="chat-empty-icon"><DetailIcon name="message" size={18} /></div>
            <h4>Démarrez la conversation</h4>
            <p>
              Envoyez un message pour échanger sur ce bien immobilier avec {interlocutorName}.
            </p>
          </div>
        ) : (
          messages.map((msg) => {
            // Vérification si le message a été envoyé par l'utilisateur connecté
            const isSentByMe =
              (msg.senderId && Number(msg.senderId) === Number(currentUser?.id)) ||
              (msg.sender?.id && Number(msg.sender?.id) === Number(currentUser?.id));

            return (
              <div
                key={msg.id}
                data-unread-id={!isSentByMe && !(msg.isRead ?? msg.read) ? msg.id : undefined}
                className={`message-bubble-wrapper ${
                  isSentByMe ? 'wrapper-sent' : 'wrapper-received'
                }`}
              >
                <div
                  className={`message-bubble ${
                    isSentByMe ? 'message-sent' : 'message-received'
                  }`}
                >
                  <p className="message-text">{msg.content}</p>
                  <span className="message-time">
                    {formatMessageTime(msg.timestamp)}
                    {isSentByMe && <span className="message-status-check"> {String(msg.id).startsWith('temp-') ? 'Envoi…' : (msg.isRead ?? msg.read) ? 'Vu' : 'Envoyé'}</span>}
                  </span>
                </div>
              </div>
            );
          })
        )}
      </div>

      {/* Zone de saisie en bas */}
      {sendError && <div role="alert" className="agency-alert-error" style={{ margin: '8px 16px' }}>{sendError}</div>}
      <form onSubmit={handleSend} className="chat-input-container">
        <input
          type="text"
          placeholder="Écrivez votre message..."
          value={newMessage}
          onChange={(e) => setNewMessage(e.target.value)}
          disabled={loading || sending}
          className="chat-input-field"
          maxLength={4000}
        />
        <button
          type="submit"
          disabled={!newMessage.trim() || sending}
          className="chat-send-btn"
          title="Envoyer le message"
        >
          {sending ? (
            <div className="urbanet-spinner-sm white" />
          ) : (
            <svg
              width="18"
              height="18"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              strokeWidth="2.2"
              strokeLinecap="round"
              strokeLinejoin="round"
            >
              <line x1="22" y1="2" x2="11" y2="13" />
              <polygon points="22 2 15 22 11 13 2 9 22 2" />
            </svg>
          )}
          <span>Envoyer</span>
        </button>
      </form>
    </div>
  );
};

export default ChatWindow;

