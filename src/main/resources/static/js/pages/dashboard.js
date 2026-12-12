// Dashboard: overview built only from GET /api/orders and GET /api/menu.
import { h, icon, mount } from '../lib/dom.js';
import { api } from '../api.js';
import { STATUSES, CATEGORIES, KITCHEN_STATUSES, ACTIVE_STATUSES, money } from '../domain.js';
import { button, card, emptyState, errorAlert, pageHeader, skeletonRows } from '../components/ui.js';
import { ordersTable, actionButtons } from '../components/orders.js';

export function render(container, ctx) {
  const refreshBtn = button('Refresh', { iconName: 'refresh-cw', onClick: () => load() });
  const newOrderBtn = button('New order', { variant: 'primary', iconName: 'plus', onClick: () => ctx.navigate('#/new-order') });
  const content = h('div', { class: 'stack' }, skeletonRows(8));
  mount(container, pageHeader('Dashboard', 'Live overview of orders and the menu.', [refreshBtn, newOrderBtn]), content);

  async function load() {
    refreshBtn.disabled = true;
    try {
      const [orders, menu] = await Promise.all([api.listOrders(), api.listMenu()]);
      if (ctx.alive()) mount(content, ...view(orders, menu));
    } catch (err) {
      if (ctx.alive()) mount(content, errorAlert(err, load));
    } finally {
      refreshBtn.disabled = false;
    }
  }

  function view(orders, menu) {
    const byStatus = Object.fromEntries(Object.keys(STATUSES).map((s) => [s, orders.filter((o) => o.status === s)]));
    const kitchen = orders.filter((o) => KITCHEN_STATUSES.includes(o.status));
    const active = orders.filter((o) => ACTIVE_STATUSES.includes(o.status)).length;
    const served = byStatus.SERVED;
    const revenue = served.reduce((sum, o) => sum + Number(o.total), 0);
    const available = menu.filter((m) => m.available).length;

    const kpis = h('div', { class: 'grid grid-4' },
      kpi('clipboard-list', 'Orders', orders.length, `${active} active`),
      kpi('chef-hat', 'In the kitchen', kitchen.length, `${byStatus.READY.length} ready to serve`),
      kpi('receipt', 'Served revenue', money(revenue), plural(served.length, 'served order')),
      kpi('utensils-crossed', 'Menu available', `${available}/${menu.length}`, `${menu.length - available} unavailable`));

    const statusCard = card({
      title: 'Orders by status',
      iconName: 'activity',
      body: orders.length ? barList(Object.entries(byStatus).map(([s, list]) => ({
        label: STATUSES[s].label, iconName: STATUSES[s].icon, value: list.length, href: `#/orders?status=${s}`,
      })), orders.length, 'order')
        : emptyState({ iconName: 'clipboard-list', title: 'No orders yet', text: 'Placed orders will be counted here.' }),
    });

    const menuCard = card({
      title: 'Menu by category',
      iconName: 'utensils-crossed',
      body: menu.length ? barList(Object.keys(CATEGORIES).map((c) => {
        const items = menu.filter((m) => m.category === c);
        return {
          label: CATEGORIES[c].label, iconName: CATEGORIES[c].icon, value: items.length, href: '#/menu',
          note: `${items.filter((m) => m.available).length} available`,
        };
      }), menu.length, 'item') : emptyState({ title: 'The menu is empty' }),
    });

    const queueCard = card({
      title: 'Kitchen queue',
      iconName: 'chef-hat',
      flush: true,
      actions: h('span', { class: 'badge tone-neutral num' }, kitchen.length),
      body: kitchen.length
        ? h('div', { class: 'list' }, [...kitchen].sort((a, b) => a.id - b.id).map((o) => h('div', { class: 'list-item' },
          h('div', { class: 'grow' },
            h('a', { href: `#/orders/${o.id}`, class: 'cell-title mono' }, o.orderNumber),
            h('div', { class: 'cell-sub' }, `Table ${o.tableNumber} · ${plural(o.lines.reduce((n, l) => n + l.quantity, 0), 'item')} · ${STATUSES[o.status].label}`)),
          actionButtons(o, () => load(), { size: 'sm', only: 'primary' }))))
        : emptyState({ iconName: 'cooking-pot', title: 'Nothing to cook', text: 'Placed and preparing orders appear here.' }),
    });

    const recent = orders.slice(0, 6);
    const recentCard = card({
      title: 'Recent orders',
      iconName: 'clock',
      flush: true,
      actions: h('a', { href: '#/orders', class: 'btn btn-ghost btn-sm' }, h('span', {}, 'View all'), icon('arrow-right')),
      body: recent.length
        ? ordersTable(recent, { onOpen: (o) => ctx.navigate(`#/orders/${o.id}`) })
        : emptyState({
          title: 'No orders yet', text: 'Create the first order to see it here.',
          action: button('New order', { variant: 'primary', iconName: 'plus', onClick: () => ctx.navigate('#/new-order') }),
        }),
    });

    return [kpis, h('div', { class: 'grid grid-2' }, statusCard, queueCard), recentCard, menuCard];
  }

  load();
}

function kpi(iconName, label, value, foot) {
  return h('div', { class: 'card kpi' },
    h('div', { class: 'kpi-label' }, icon(iconName), label),
    h('div', { class: 'kpi-value' }, value),
    h('div', { class: 'kpi-foot' }, foot));
}

/** Single-series horizontal bars; every bar carries its label and value as text. */
function barList(rows, total, unit) {
  const max = Math.max(1, ...rows.map((r) => r.value));
  return h('div', { class: 'bar-list' }, rows.map((r) => {
    const pct = total ? Math.round((r.value / total) * 100) : 0;
    const tip = `${r.label}: ${r.value} ${unit}${r.value === 1 ? '' : 's'} (${pct}%)${r.note ? ` · ${r.note}` : ''}`;
    return h('a', { class: 'bar-row', href: r.href, title: tip, 'aria-label': tip },
      h('span', { class: 'bar-label' }, icon(r.iconName), r.label),
      h('span', { class: 'bar-track' }, h('span', { class: 'bar-fill', style: { width: `${(r.value / max) * 100}%`, display: 'block' } })),
      h('span', { class: 'bar-value' }, r.value));
  }));
}

const plural = (n, word) => `${n} ${word}${n === 1 ? '' : 's'}`;
