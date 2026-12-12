import { h, icon } from '../lib/dom.js';

let region;

function container() {
  if (!region) {
    region = h('div', { class: 'toasts', role: 'region', 'aria-live': 'polite', 'aria-label': 'Notifications' });
    document.body.append(region);
  }
  return region;
}

function show(kind, title, message, timeout) {
  const close = () => {
    if (!el.isConnected) return;
    el.classList.add('leaving');
    el.addEventListener('animationend', () => el.remove(), { once: true });
  };
  const el = h('div', { class: ['toast', kind], role: kind === 'error' ? 'alert' : 'status' },
    icon(kind === 'error' ? 'triangle-alert' : 'circle-check'),
    h('div', { class: 'toast-body' },
      h('div', { class: 'toast-title' }, title),
      message ? h('div', { class: 'toast-message' }, message) : null),
    h('button', { class: 'btn btn-ghost btn-sm btn-icon toast-close', 'aria-label': 'Dismiss', onClick: close }, icon('x')));
  container().append(el);
  setTimeout(close, timeout);
}

export const toast = {
  success: (title, message) => show('success', title, message, 3500),
  /** Shows an ApiError as "409 Conflict" + the server's message. */
  error: (err, fallbackTitle = 'Something went wrong') =>
    show('error', err?.title || fallbackTitle, err?.message || String(err), 7000),
};
