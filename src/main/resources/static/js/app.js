// Entry point: icons in the static shell, hash routing, API health indicator.
import { icon } from './lib/dom.js';
import { api } from './api.js';
import * as dashboard from './pages/dashboard.js';
import * as menu from './pages/menu.js';
import * as newOrder from './pages/new-order.js';
import * as orders from './pages/orders.js';
import * as orderDetail from './pages/order-detail.js';

// "#/orders/12" -> { page: orderDetail, params: { id: '12' }, nav: 'orders' }
const routes = [
  { pattern: /^\/dashboard$/, page: dashboard, nav: 'dashboard', title: 'Dashboard' },
  { pattern: /^\/menu$/, page: menu, nav: 'menu', title: 'Menu' },
  { pattern: /^\/new-order$/, page: newOrder, nav: 'new-order', title: 'New order' },
  { pattern: /^\/orders$/, page: orders, nav: 'orders', title: 'Orders' },
  { pattern: /^\/orders\/(?<id>\d+)$/, page: orderDetail, nav: 'orders', title: 'Order' },
];

const view = document.getElementById('view');
let current = { cleanup: null, token: 0 };

function resolve(hash) {
  const [path, queryString = ''] = hash.replace(/^#/, '').split('?');
  for (const route of routes) {
    const match = path.match(route.pattern);
    if (match) return { route, params: { ...match.groups }, query: new URLSearchParams(queryString) };
  }
  return null;
}

function render() {
  const resolved = resolve(location.hash);
  if (!resolved) {
    location.replace('#/dashboard');
    return;
  }
  const { route, params, query } = resolved;

  if (typeof current.cleanup === 'function') current.cleanup();
  const token = ++current.token;

  document.querySelectorAll('.nav-link').forEach((a) => {
    const active = a.dataset.route === route.nav;
    a.classList.toggle('active', active);
    if (active) a.setAttribute('aria-current', 'page'); else a.removeAttribute('aria-current');
  });
  document.title = `${route.title} · Restaurant Order Manager`;

  const container = document.createElement('div');
  container.className = 'page';
  view.replaceChildren(container);
  view.scrollTop = 0;
  window.scrollTo(0, 0);

  // Pages use ctx.alive() to drop late responses after the user navigated away.
  const ctx = { params, query, alive: () => token === current.token, navigate: (to) => { location.hash = to; } };
  current.cleanup = route.page.render(container, ctx) ?? null;
}

function hydrateStaticIcons() {
  document.querySelectorAll('[data-icon]').forEach((el) => el.replaceWith(icon(el.dataset.icon)));
}

async function checkHealth() {
  const dot = document.getElementById('health-dot');
  const text = document.getElementById('health-text');
  try {
    await api.listMenu({ availableOnly: true });
    dot.className = 'health-dot ok';
    text.textContent = 'API connected';
  } catch {
    dot.className = 'health-dot down';
    text.textContent = 'API unreachable';
  }
}

function start() {
  // The brand mark keeps its box; only its inner placeholder becomes an icon.
  const brand = document.querySelector('.brand-mark');
  brand.removeAttribute('data-icon');
  brand.append(icon('utensils-crossed'));
  hydrateStaticIcons();

  window.addEventListener('hashchange', render);
  if (!location.hash) location.replace('#/dashboard');
  render();
  checkHealth();
  setInterval(checkHealth, 30000);
}

// Lucide is a deferred classic script; module scripts run after it, but guard anyway.
if (window.lucide) start(); else window.addEventListener('load', start, { once: true });
