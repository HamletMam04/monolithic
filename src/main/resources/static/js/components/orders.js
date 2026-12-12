// Order-specific components: list table and lifecycle action buttons.
import { h } from '../lib/dom.js';
import { api } from '../api.js';
import { actionsFor, money, timeAgo, dateTime, CATEGORIES, PRICING } from '../domain.js';
import { button, statusBadge, withLoading } from './ui.js';

/**
 * Buttons for the actions valid in `order.status` (State pattern transition table).
 * `onDone(updatedOrder)` runs after a successful transition.
 */
export function actionButtons(order, onDone, { size, only } = {}) {
  let defs = actionsFor(order.status);
  if (only === 'primary') defs = defs.filter((d) => d.primary);
  const buttons = defs.map((def) => {
    const btn = button(def.label, {
      variant: def.danger ? 'danger' : def.primary ? 'primary' : undefined,
      size,
      iconName: def.icon,
      onClick: async (e) => {
        e.stopPropagation();
        // Spinner on the clicked button; its siblings are disabled until the call returns.
        const updated = await withLoading(btn, () => api.transition(order.id, def.action), {
          group: buttons.filter((b) => b !== btn),
          success: (o) => [`Order ${o.orderNumber} ${def.past}`, `Status is now ${o.status}`],
        });
        if (updated) onDone(updated);
      },
    });
    return btn;
  });
  return buttons;
}

export function ordersTable(orders, { onOpen, showActions = false, onChanged } = {}) {
  return h('div', { class: 'table-wrap' },
    h('table', { class: 'table' },
      h('thead', {}, h('tr', {},
        h('th', {}, 'Order'),
        h('th', {}, 'Table'),
        h('th', {}, 'Customer'),
        h('th', {}, 'Status'),
        h('th', {}, 'Pricing'),
        h('th', { class: 'right' }, 'Items'),
        h('th', { class: 'right' }, 'Total'),
        showActions ? h('th', { class: 'right' }, h('span', { class: 'sr-only' }, 'Actions')) : null)),
      h('tbody', {}, orders.map((o) => h('tr', {
        class: 'clickable',
        tabindex: '0',
        onClick: () => onOpen(o),
        onKeydown: (e) => { if (e.key === 'Enter') onOpen(o); },
      },
      h('td', {},
        h('div', { class: 'cell-title mono' }, o.orderNumber),
        h('div', { class: 'cell-sub', title: dateTime(o.createdAt) }, timeAgo(o.createdAt))),
      h('td', { class: 'num' }, o.tableNumber),
      h('td', {}, o.customerName || h('span', { class: 'faint' }, 'Walk-in')),
      h('td', {}, statusBadge(o.status)),
      h('td', { class: 'muted' }, PRICING[o.pricingType]?.label ?? o.pricingType),
      h('td', { class: 'right num' }, o.lines.reduce((n, l) => n + l.quantity, 0)),
      h('td', { class: 'right num cell-title' }, money(o.total)),
      showActions ? h('td', { class: 'right' },
        h('div', { class: 'row', style: { justifyContent: 'flex-end' } },
          actionButtons(o, onChanged, { size: 'sm', only: 'primary' }))) : null)))));
}

/** Order lines with the unit and line prices calculated by the server. */
export function linesTable(order) {
  return h('div', { class: 'table-wrap' }, h('table', { class: 'table' },
    h('thead', {}, h('tr', {},
      h('th', {}, 'Item'), h('th', { class: 'right' }, 'Qty'), h('th', { class: 'right' }, 'Unit price'), h('th', { class: 'right' }, 'Line total'))),
    h('tbody', {}, order.lines.map((l) => h('tr', {},
      h('td', {},
        h('div', { class: 'cell-title' }, l.description),
        h('div', { class: 'cell-sub' }, CATEGORIES[l.category]?.label ?? l.category)),
      h('td', { class: 'right num' }, l.quantity),
      h('td', { class: 'right num' }, money(l.unitPrice)),
      h('td', { class: 'right num cell-title' }, money(l.lineTotal)))))));
}

/** Subtotal / discount / total exactly as returned by the server. */
export function totals(order) {
  const discount = Number(order.discount);
  return h('div', { class: 'totals' },
    h('div', { class: 'row-between' }, h('span', {}, 'Subtotal'), h('span', { class: 'num' }, money(order.subtotal))),
    h('div', { class: 'row-between' },
      h('span', {}, `Discount · ${PRICING[order.pricingType]?.label ?? order.pricingType}`),
      h('span', { class: ['num', discount > 0 && 'discount'] }, discount > 0 ? `−${money(discount)}` : money(0))),
    h('div', { class: 'row-between total' }, h('span', {}, 'Total'), h('span', { class: 'num' }, money(order.total))));
}
