// Small presentational building blocks shared by every page.
import { h, icon } from '../lib/dom.js';
import { CATEGORIES, STATUSES } from '../domain.js';
import { toast } from './toast.js';

export function button(label, { variant, size, iconName, onClick, type = 'button', title, disabled, iconOnly } = {}) {
  return h('button', {
    type,
    title: title || (iconOnly ? label : null),
    'aria-label': iconOnly ? label : null,
    disabled,
    class: ['btn', variant && `btn-${variant}`, size && `btn-${size}`, iconOnly && 'btn-icon'],
    onClick,
  }, iconName ? icon(iconName) : null, iconOnly ? null : h('span', {}, label));
}

/**
 * Runs an async action with the button in a loading state. On success shows `success`
 * (string or function of the result); on failure shows the server's error in a toast.
 * Returns the result, or undefined if it failed.
 */
export async function withLoading(btn, run, { success, group = [] } = {}) {
  const main = btn;
  const buttons = [btn, ...group];
  buttons.forEach((b) => { if (b) b.disabled = true; });
  const spinner = h('span', { class: 'spinner', 'aria-hidden': 'true' });
  if (main) {
    main.classList.add('is-loading');
    main.append(spinner);
    main.setAttribute('aria-busy', 'true');
  }
  try {
    const result = await run();
    if (success) {
      const msg = typeof success === 'function' ? success(result) : success;
      if (Array.isArray(msg)) toast.success(...msg); else toast.success(msg);
    }
    return result;
  } catch (err) {
    toast.error(err);
    return undefined;
  } finally {
    buttons.forEach((b) => { if (b) b.disabled = false; });
    if (main) {
      main.classList.remove('is-loading');
      spinner.remove();
      main.removeAttribute('aria-busy');
    }
  }
}

export function statusBadge(status) {
  const meta = STATUSES[status] || { label: status, tone: 'neutral' };
  return h('span', { class: ['badge', 'badge-dot', `tone-${meta.tone}`] }, meta.label);
}

export function categoryBadge(category) {
  const meta = CATEGORIES[category] || { label: category, icon: 'utensils-crossed' };
  return h('span', { class: 'badge outline' }, icon(meta.icon), meta.label);
}

export function pageHeader(title, subtitle, actions = []) {
  return h('header', { class: 'page-header' },
    h('div', {}, h('h1', { class: 'page-title' }, title), subtitle ? h('p', { class: 'page-subtitle' }, subtitle) : null),
    actions.length ? h('div', { class: 'page-actions' }, actions) : null);
}

export function card({ title, iconName, actions, body, flush = false, className } = {}) {
  return h('section', { class: ['card', className] },
    title ? h('div', { class: 'card-header' },
      h('h2', { class: 'card-title' }, iconName ? icon(iconName) : null, title),
      actions ? h('div', { class: 'row' }, actions) : null) : null,
    h('div', { class: ['card-body', flush && 'flush'] }, body));
}

export function emptyState({ iconName = 'inbox', title, text, action }) {
  return h('div', { class: 'empty' },
    h('div', { class: 'empty-icon' }, icon(iconName)),
    h('div', { class: 'empty-title' }, title),
    text ? h('p', { class: 'empty-text' }, text) : null,
    action || null);
}

/** Inline error block showing an ApiError; optional retry. */
export function errorAlert(err, onRetry) {
  return h('div', { class: 'alert', role: 'alert' },
    icon('triangle-alert'),
    h('div', {},
      h('div', { class: 'alert-title' }, err?.title || 'Error'),
      h('div', { class: 'alert-message' }, err?.message || String(err))),
    onRetry ? button('Retry', { size: 'sm', iconName: 'refresh-cw', onClick: onRetry }) : null);
}

export function skeletonRows(count = 5) {
  return h('div', { class: 'skeleton-rows', 'aria-busy': 'true', 'aria-label': 'Loading' },
    Array.from({ length: count }, (_, i) => h('div', { class: 'skeleton', style: { width: `${92 - (i % 3) * 18}%` } })));
}

/** Segmented filter. options: [{ value, label, count?, iconName? }] */
export function segmented(options, value, onChange, label = 'Filter') {
  return h('div', { class: 'segmented', role: 'group', 'aria-label': label },
    options.map((opt) => h('button', {
      type: 'button',
      'aria-pressed': String(opt.value === value),
      onClick: () => onChange(opt.value),
    }, opt.iconName ? icon(opt.iconName, { size: 13 }) : null, opt.label,
    opt.count !== undefined ? h('span', { class: 'count num' }, opt.count) : null)));
}

export function switchControl({ checked, label, onToggle }) {
  const el = h('button', {
    type: 'button', role: 'switch', class: 'switch',
    'aria-checked': String(checked), 'aria-label': label,
    onClick: () => onToggle(el),
  });
  return el;
}
