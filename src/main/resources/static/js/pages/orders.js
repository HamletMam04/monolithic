// Orders (UC-8): list with a status filter (GET /api/orders?status=...), plus jump to an order by id.
import { h, icon, mount } from '../lib/dom.js';
import { api } from '../api.js';
import { STATUSES } from '../domain.js';
import { button, card, emptyState, errorAlert, pageHeader, segmented, skeletonRows } from '../components/ui.js';
import { ordersTable } from '../components/orders.js';

export function render(container, ctx) {
  const statusParam = ctx.query.get('status');
  const status = STATUSES[statusParam] ? statusParam : 'ALL';

  const refreshBtn = button('Refresh', { iconName: 'refresh-cw', onClick: () => load() });
  const newBtn = button('New order', { variant: 'primary', iconName: 'plus', onClick: () => ctx.navigate('#/new-order') });
  const toolbar = h('div', { class: 'toolbar' });
  const listHost = h('div', {}, skeletonRows(8));

  const jumpInput = h('input', { class: 'input num', type: 'number', min: '1', placeholder: 'Order id', 'aria-label': 'Order id' });
  const jumpForm = h('form', {
    class: 'row',
    onSubmit: (e) => {
      e.preventDefault();
      const id = Number(jumpInput.value);
      if (Number.isInteger(id) && id > 0) ctx.navigate(`#/orders/${id}`);
      else jumpInput.focus();
    },
  }, h('div', { class: 'input-with-icon', style: { width: '140px' } }, icon('hash'), jumpInput),
  button('Open', { type: 'submit' }));

  mount(container,
    pageHeader('Orders', 'Every order with its status. Open one to move it through the kitchen.', [refreshBtn, newBtn]),
    toolbar,
    card({ flush: true, body: listHost }));

  function renderToolbar(all) {
    const count = (s) => (all ? all.filter((o) => o.status === s).length : undefined);
    mount(toolbar,
      segmented([
        { value: 'ALL', label: 'All', count: all?.length },
        ...Object.entries(STATUSES).map(([value, meta]) => ({ value, label: meta.label, count: count(value) })),
      ], status, (v) => ctx.navigate(v === 'ALL' ? '#/orders' : `#/orders?status=${v}`), 'Status'),
      h('div', { class: 'spacer' }),
      jumpForm);
  }

  async function load() {
    refreshBtn.disabled = true;
    renderToolbar();
    mount(listHost, skeletonRows(8));
    try {
      // All orders for the filter counts; the server applies the status filter for the list.
      const [all, filtered] = await Promise.all([
        api.listOrders(),
        status === 'ALL' ? null : api.listOrders({ status }),
      ]);
      if (!ctx.alive()) return;
      renderToolbar(all);
      const orders = (filtered ?? all).slice().sort((a, b) => b.id - a.id);
      mount(listHost, orders.length
        ? ordersTable(orders, { onOpen: (o) => ctx.navigate(`#/orders/${o.id}`), showActions: true, onChanged: () => load() })
        : emptyState({
          iconName: 'clipboard-list',
          title: status === 'ALL' ? 'No orders yet' : `No ${STATUSES[status].label.toLowerCase()} orders`,
          text: status === 'ALL' ? 'Orders you place appear here.' : 'Try another status filter.',
          action: status === 'ALL' ? button('New order', { variant: 'primary', iconName: 'plus', onClick: () => ctx.navigate('#/new-order') }) : null,
        }));
    } catch (err) {
      if (ctx.alive()) mount(listHost, h('div', { class: 'card-body' }, errorAlert(err, load)));
    } finally {
      refreshBtn.disabled = false;
    }
  }

  load();
}
