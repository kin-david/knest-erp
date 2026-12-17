/**
 * BOX OF ART — Shared portal API client.
 * The public website and the admin workspace both talk to this Java Spring Boot backend.
 * Set window.BOA_API_BASE before loading this file when the API is hosted elsewhere.
 */
(function (global) {
  const configured = (global.BOA_API_BASE || '').replace(/\/$/, '');
  const base = configured || (location.protocol === 'file:' ? 'http://localhost:8080' : '');
  const CHANNEL = 'boa_messaging_channel_v1';
  const THREADS_KEY = 'boa_messaging_threads_v1';

  async function request(path, options = {}) {
    const response = await fetch(base + path, {
      credentials: 'same-origin',
      headers: { 'Content-Type': 'application/json', ...(options.headers || {}) },
      ...options
    });
    const contentType = response.headers.get('content-type') || '';
    const data = contentType.includes('json') ? await response.json() : await response.text();
    if (!response.ok) {
      throw new Error((data && (data.message || data.code)) || ('API request failed: ' + response.status));
    }
    return data;
  }

  function broadcast() {
    if (typeof BroadcastChannel !== 'undefined') {
      new BroadcastChannel(CHANNEL).postMessage({ type: 'threads_updated' });
    }
  }

  function readLocalThreads() {
    try {
      const list = JSON.parse(localStorage.getItem(THREADS_KEY) || '[]');
      return Array.isArray(list) ? list : [];
    } catch (_) {
      return [];
    }
  }

  function threadShape(threadKey, records) {
    const sorted = (records || []).slice().sort((a, b) =>
      new Date(a.createdAt) - new Date(b.createdAt));
    const first = sorted[0] || {};
    const last = sorted[sorted.length - 1] || {};
    const adminReplies = sorted.filter(m => m.senderType === 'ADMIN');
    return {
      id: threadKey,
      ownerId: first.userEmail || 'website-visitor',
      userName: first.userName || 'Website Visitor',
      userEmail: first.userEmail || '',
      userPhone: first.userPhone || '',
      subject: first.subject || 'Website enquiry',
      status: 'open',
      createdAt: first.createdAt || new Date().toISOString(),
      updatedAt: last.createdAt || new Date().toISOString(),
      unreadByAdmin: 0,
      unreadByUser: adminReplies.length,
      assignedTo: last.assignedTo || '',
      messages: sorted.map(m => ({
        id: String(m.id),
        sender: m.senderType === 'ADMIN' ? 'admin' : 'user',
        senderName: m.senderName || (m.senderType === 'ADMIN' ? 'BOX OF ART' : first.userName),
        text: m.body,
        timestamp: m.createdAt
      }))
    };
  }

  function storeThread(shaped) {
    const threads = readLocalThreads();
    const index = threads.findIndex(t => t.id === shaped.id);
    if (index >= 0) {
      const existing = threads[index];
      shaped.unreadByUser = Math.max(0, adminRepliesCount(shaped) - adminRepliesCount(existing));
      threads[index] = shaped;
    } else {
      threads.unshift(shaped);
    }
    localStorage.setItem(THREADS_KEY, JSON.stringify(threads));
    broadcast();
    return shaped;
  }

  function adminRepliesCount(thread) {
    return (thread.messages || []).filter(m => m.sender === 'admin').length;
  }

  const api = {
    base,
    request,

    health: () => request('/api/public/health'),

    content(kind) {
      return request('/api/public/content' + (kind ? '?kind=' + encodeURIComponent(kind) : ''));
    },

    orders(payload) {
      return request('/api/public/orders', { method: 'POST', body: JSON.stringify(payload) });
    },

    sendMessage(payload) {
      return request('/api/public/messages', { method: 'POST', body: JSON.stringify(payload) });
    },

    thread(threadId) {
      return request('/api/public/messages/' + encodeURIComponent(threadId));
    },

    syncThread(threadId) {
      return api.thread(threadId)
        .then(records => storeThread(threadShape(threadId, records)))
        .catch(() => null);
    },

    /** Pull admin replies for every thread this browser already knows about. */
    async syncIncomingMessages() {
      const threads = readLocalThreads();
      if (!threads.length) return 0;
      const results = await Promise.allSettled(threads.map(t => api.syncThread(t.id)));
      return results.filter(r => r.status === 'fulfilled' && r.value).length;
    },

    admin: {
      login: (username, password) => request('/api/admin/login', {
        method: 'POST', body: JSON.stringify({ username, password })
      }),
      session: () => request('/api/admin/session'),
      logout: () => request('/api/admin/logout', { method: 'POST' }),
      dashboard: () => request('/api/admin/dashboard'),
      content: (kind) => request('/api/admin/content/' + encodeURIComponent(kind)),
      saveContent: (kind, key, payload) => request(
        '/api/admin/content/' + encodeURIComponent(kind) + '/' + encodeURIComponent(key),
        { method: 'POST', body: JSON.stringify(payload) }
      ),
      deleteContent: (kind, key) => request(
        '/api/admin/content/' + encodeURIComponent(kind) + '/' + encodeURIComponent(key),
        { method: 'DELETE' }
      ),
      orders: () => request('/api/admin/orders'),
      orderStatus: (id, status) => request('/api/admin/orders/' + encodeURIComponent(id) + '/status', {
        method: 'PATCH', body: JSON.stringify({ status })
      }),
      messages: () => request('/api/admin/messages'),
      markRead: (threadId) => request('/api/admin/messages/' + encodeURIComponent(threadId) + '/read', {
        method: 'POST'
      }),
      assign: (threadId, assignee) => request('/api/admin/messages/' + encodeURIComponent(threadId) + '/assign', {
        method: 'POST', body: JSON.stringify({ assignee })
      }),
      reply: (threadId, text) => request('/api/admin/messages/' + encodeURIComponent(threadId) + '/reply', {
        method: 'POST', body: JSON.stringify({ text })
      }),
      activity: () => request('/api/admin/activity')
    }
  };

  global.BoaPortalApi = api;
})(window);
