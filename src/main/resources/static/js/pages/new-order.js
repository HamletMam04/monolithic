// New order (UC-4): pick available items, set quantity and the add-ons each item allows,
// choose a pricing type, then POST /api/orders. Prices shown come from the server's response.
import { h, icon, mount } from '../lib/dom.js';
import { api } from '../api.js';
import { CATEGORIES, PRICING, addOnLabel, money } from '../domain.js';
import { linesTable, totals } from '../components/orders.js';
import {
  button, card, categoryBadge, emptyState, errorAlert, pageHeader, skeletonRows, statusBadge, withLoading,
} from '../components/ui.js';

let nextKey = 1;

export function render(container, ctx) {
  const state = {
    menu: [],
    tableNumber: '',
    customerName: '',
    pricingType: 'STANDARD',
    lines: [], // { key, item, quantity, addOns: Set }
  };

  const pickerHost = h('div', {}, skeletonRows(8));
  const orderHost = h('div');
  mount(container,
    pageHeader('New order', 'Build the order from available menu items. The server calculates prices and discounts.'),
    h('div', { class: 'grid grid-picker' },
      card({ title: 'Menu', iconName: 'utensils-crossed', flush: true, className: 'sticky', body: pickerHost }),
      orderHost));

  // ---- Menu picker -----------------------------------------------------------------------
  async function loadMenu() {
    mount(pickerHost, skeletonRows(8));
    try {
      const menu = await api.listMenu({ availableOnly: true });
      if (!ctx.alive()) return;
      state.menu = menu;
      renderPicker();
    } catch (err) {
      if (ctx.alive()) mount(pickerHost, h('div', { class: 'card-body' }, errorAlert(err, loadMenu)));
    }
  }

  function renderPicker() {
    if (!state.menu.length) {
      mount(pickerHost, emptyState({
        iconName: 'utensils-crossed', title: 'No available items', text: 'Make items available on the Menu page.',
        action: button('Go to menu', { iconName: 'arrow-right', onClick: () => ctx.navigate('#/menu') }),
      }));
      return;
    }
    mount(pickerHost, h('div', { class: 'picker' }, Object.entries(CATEGORIES).map(([cat, meta]) => {
      const items = state.menu.filter((m) => m.category === cat);
      if (!items.length) return null;
      return [
        h('div', { class: 'list-group-label' }, icon(meta.icon), meta.label),
        items.map((item) => h('div', { class: 'list-item picker-item' },
          h('div', { class: 'grow' },
            h('div', { class: 'cell-title' }, item.name),
            h('div', { class: 'cell-sub num' }, money(item.price))),
          button(`Add ${item.name}`, { size: 'sm', iconName: 'plus', iconOnly: true, onClick: () => addLine(item) }))),
      ];
    })));
  }

  // ---- Order form ------------------------------------------------------------------------
  function addLine(item) {
    const same = state.lines.find((l) => l.item.id === item.id && l.addOns.size === 0);
    if (same) same.quantity += 1;
    else state.lines.push({ key: nextKey++, item, quantity: 1, addOns: new Set() });
    renderLines();
  }

  const errorSlot = h('div');
  const linesHost = h('div');
  const submitBtn = button('Place order', { variant: 'primary', size: 'lg', iconName: 'check', type: 'submit' });
  const clearBtn = button('Clear', { variant: 'ghost', onClick: () => { state.lines = []; renderLines(); } });

  function renderForm() {
    const table = h('input', {
      class: 'input num', type: 'number', min: '1', max: '50', step: '1', placeholder: '1–50', value: state.tableNumber,
      onInput: (e) => { state.tableNumber = e.target.value; },
    });
    const customer = h('input', {
      class: 'input', maxLength: 100, placeholder: 'Optional', value: state.customerName, autocomplete: 'off',
      onInput: (e) => { state.customerName = e.target.value; },
    });
    const pricing = h('div', { class: 'pricing-options', role: 'radiogroup', 'aria-label': 'Pricing type' },
      Object.entries(PRICING).map(([value, meta]) => h('button', {
        type: 'button', role: 'radio', class: 'pricing-option', 'aria-checked': String(state.pricingType === value),
        onClick: (e) => {
          state.pricingType = value;
          pricing.querySelectorAll('.pricing-option').forEach((b) => b.setAttribute('aria-checked', String(b === e.currentTarget)));
        },
      }, h('strong', {}, meta.label), h('span', {}, meta.description))));

    const form = h('form', { novalidate: true, onSubmit: submit },
      h('div', { class: 'card' },
        h('div', { class: 'card-header' }, h('h2', { class: 'card-title' }, icon('receipt'), 'Order')),
        errorSlot,
        h('div', { class: 'form-section' },
          h('div', { class: 'form-grid' },
            h('label', { class: 'field' }, h('span', { class: 'field-label' }, 'Table number'), table),
            h('label', { class: 'field' }, h('span', { class: 'field-label' }, 'Customer name'), customer))),
        h('div', { class: 'form-section' },
          h('div', { class: 'section-title' }, 'Pricing'),
          pricing),
        h('div', { class: 'form-section', style: { padding: 0 } },
          h('div', { class: 'row-between', style: { padding: 'var(--sp-4) var(--sp-5) 0' } },
            h('div', { class: 'section-title', style: { margin: 0 } }, 'Items'), clearBtn),
          linesHost),
        h('div', { class: 'form-section row-between' },
          h('span', { class: 'field-hint' }, 'Subtotal, discount and total are calculated by the server.'),
          submitBtn)));
    mount(orderHost, form);
    renderLines();
  }

  function renderLines() {
    clearBtn.hidden = state.lines.length === 0;
    if (!state.lines.length) {
      mount(linesHost, emptyState({ iconName: 'shopping-bag', title: 'No items yet', text: 'Add items from the menu on the left.' }));
      return;
    }
    mount(linesHost, h('div', { style: { paddingTop: 'var(--sp-2)' } }, state.lines.map(lineView)));
  }

  function lineView(line) {
    const qtyInput = h('input', {
      type: 'number', min: '1', value: line.quantity, 'aria-label': `Quantity of ${line.item.name}`,
      onChange: (e) => {
        const n = Math.max(1, Math.floor(Number(e.target.value) || 1));
        line.quantity = n;
        renderLines();
      },
    });
    const minus = h('button', {
      type: 'button', 'aria-label': 'Decrease quantity', disabled: line.quantity <= 1,
      onClick: () => { line.quantity -= 1; renderLines(); },
    }, icon('minus'));
    const plus = h('button', { type: 'button', 'aria-label': 'Increase quantity', onClick: () => { line.quantity += 1; renderLines(); } }, icon('plus'));

    return h('div', { class: 'order-line' },
      h('div', {},
        h('div', { class: 'row' }, h('span', { class: 'cell-title' }, line.item.name), categoryBadge(line.item.category)),
        h('div', { class: 'cell-sub num' }, `${money(line.item.price)} base price`)),
      h('div', { class: 'qty' }, minus, qtyInput, plus),
      button(`Remove ${line.item.name}`, {
        variant: 'ghost', size: 'sm', iconName: 'trash-2', iconOnly: true,
        onClick: () => { state.lines = state.lines.filter((l) => l !== line); renderLines(); },
      }),
      line.item.allowedAddOns.length ? h('div', { class: 'chips' },
        h('span', { class: 'order-line-addons-label' }, 'Add-ons'),
        line.item.allowedAddOns.map((code) => h('button', {
          type: 'button', class: 'chip', 'aria-pressed': String(line.addOns.has(code)),
          onClick: () => {
            if (line.addOns.has(code)) line.addOns.delete(code); else line.addOns.add(code);
            renderLines();
          },
        }, line.addOns.has(code) ? icon('check') : icon('plus'), addOnLabel(code)))) : null);
  }

  async function submit(e) {
    e.preventDefault();
    errorSlot.replaceChildren();
    const body = {
      tableNumber: state.tableNumber === '' ? null : Number(state.tableNumber),
      customerName: state.customerName.trim() || null,
      pricingType: state.pricingType,
      lines: state.lines.map((l) => ({ menuItemId: l.item.id, quantity: l.quantity, addOns: [...l.addOns] })),
    };
    let failure;
    const order = await withLoading(submitBtn, async () => {
      try {
        return await api.placeOrder(body);
      } catch (err) {
        failure = err;
        throw err;
      }
    }, { success: (o) => [`Order ${o.orderNumber} placed`, `Total ${money(o.total)}`] });
    if (!ctx.alive()) return;
    if (failure) {
      errorSlot.replaceChildren(h('div', { style: { padding: 'var(--sp-4) var(--sp-5) 0' } }, errorAlert(failure)));
      // An item may have become unavailable in the meantime: refresh the picker.
      loadMenu();
      return;
    }
    if (order) renderResult(order);
  }

  // ---- Result (server's prices) ---------------------------------------------------------
  function renderResult(order) {
    const reset = () => {
      Object.assign(state, { tableNumber: '', customerName: '', pricingType: 'STANDARD', lines: [] });
      renderForm();
    };
    mount(orderHost, h('div', { class: 'card' },
      h('div', { class: 'result-banner' }, icon('circle-check'),
        h('div', { class: 'grow' },
          h('div', { class: 'cell-title' }, `Order ${order.orderNumber} placed`),
          h('div', { class: 'cell-sub' }, `Table ${order.tableNumber}${order.customerName ? ` · ${order.customerName}` : ''} · ${PRICING[order.pricingType].label} pricing`)),
        statusBadge(order.status)),
      linesTable(order),
      h('div', { class: 'form-section' }, totals(order)),
      h('div', { class: 'form-section row', style: { justifyContent: 'flex-end' } },
        button('New order', { iconName: 'plus', onClick: reset }),
        button('View order', { variant: 'primary', iconName: 'arrow-right', onClick: () => ctx.navigate(`#/orders/${order.id}`) }))));
  }

  renderForm();
  loadMenu();
}
