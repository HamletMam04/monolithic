// Order detail: lines, server prices, lifecycle stepper, valid actions only (UC-5/6/7),
// and the customer notification log (GET /api/orders/{id}/notifications).
import { h, icon, mount } from '../lib/dom.js';
import { api } from '../api.js';
import { LIFECYCLE, PRICING, STATUSES, KITCHEN_STATUSES, dateTime, timeAgo } from '../domain.js';
import { button, card, emptyState, errorAlert, pageHeader, skeletonRows, statusBadge } from '../components/ui.js';
import { actionButtons, linesTable, totals } from '../components/orders.js';

export function render(container, ctx) {
  const id = Number(ctx.params.id);
  const back = h('a', { href: '#/orders', class: 'back-link' }, icon('arrow-left', { size: 14 }), 'All orders');
  const body = h('div', {}, skeletonRows(10));
  mount(container, back, body);

  async function load() {
    try {
      const [order, notes] = await Promise.all([api.getOrder(id), api.notifications(id)]);
      if (ctx.alive()) show(order, notes.messages);
    } catch (err) {
      if (!ctx.alive()) return;
      mount(body,
        pageHeader(`Order #${id}`),
        err.status === 404
          ? card({ body: emptyState({ iconName: 'search', title: 'Order not found', text: err.message, action: button('Back to orders', { iconName: 'arrow-left', onClick: () => ctx.navigate('#/orders') }) }) })
          : errorAlert(err, load));
    }
  }

  function show(order, messages) {
    const actions = actionButtons(order, () => load());
    const terminal = actions.length === 0;

    mount(body,
      pageHeader(order.orderNumber, `Table ${order.tableNumber} · ${order.customerName || 'Walk-in'} · placed ${timeAgo(order.createdAt)}`,
        terminal ? [h('span', { class: 'muted', style: { alignSelf: 'center', fontSize: 'var(--fs-sm)' } }, `No further actions: order is ${STATUSES[order.status].label.toLowerCase()}`)] : actions),
      h('div', { class: 'grid grid-main-side' },
        h('div', { class: 'stack' },
          card({ title: 'Progress', iconName: 'activity', body: stepper(order.status) }),
          card({ title: 'Items', iconName: 'shopping-bag', flush: true, body: [linesTable(order), h('div', { class: 'form-section', style: { borderTop: '1px solid var(--border)' } }, totals(order))] })),
        h('div', { class: 'stack' },
          card({
            title: 'Details', iconName: 'info',
            body: h('dl', { class: 'kv' },
              dtdd('Status', statusBadge(order.status)),
              dtdd('Order id', h('span', { class: 'num' }, order.id)),
              dtdd('Table', h('span', { class: 'num' }, order.tableNumber)),
              dtdd('Customer', order.customerName || 'Walk-in'),
              dtdd('Pricing', `${PRICING[order.pricingType]?.label} · ${PRICING[order.pricingType]?.description}`),
              dtdd('Kitchen display', KITCHEN_STATUSES.includes(order.status) ? 'On screen' : 'Off screen'),
              dtdd('Created', dateTime(order.createdAt)),
              dtdd('Updated', dateTime(order.updatedAt))),
          }),
          card({
            title: 'Customer notifications', iconName: 'bell', flush: true,
            actions: h('span', { class: 'badge tone-neutral num' }, messages.length),
            body: messages.length
              ? h('ol', { class: 'timeline' }, messages.map((m) => h('li', {},
                h('span', { class: 'timeline-icon' }, icon('bell-ring')),
                h('span', { class: 'timeline-text' }, m))))
              : emptyState({ iconName: 'bell', title: 'No notifications', text: 'Messages sent to the customer appear here.' }),
          }))));
  }

  load();
}

function dtdd(label, value) {
  return [h('dt', {}, label), h('dd', {}, value)];
}

/** PLACED → PREPARING → READY → SERVED; a cancelled order shows where it stopped. */
function stepper(status) {
  const cancelled = status === 'CANCELLED';
  const reached = cancelled ? -1 : LIFECYCLE.indexOf(status);
  const parts = [];
  LIFECYCLE.forEach((s, i) => {
    if (i > 0) parts.push(h('span', { class: ['step-sep', i <= reached && 'done'] }));
    const state = i < reached || (s === 'SERVED' && reached === i) ? 'done' : i === reached ? 'current' : '';
    parts.push(h('div', { class: ['step', state] },
      h('span', { class: 'step-dot' }, i < reached || state === 'done' ? icon('check') : icon(STATUSES[s].icon)),
      STATUSES[s].label));
  });
  if (cancelled) {
    parts.push(h('span', { class: 'step-sep' }),
      h('div', { class: 'step current cancelled' }, h('span', { class: 'step-dot' }, icon('x')), 'Cancelled'));
  }
  return h('div', { class: 'stepper' }, parts);
}
